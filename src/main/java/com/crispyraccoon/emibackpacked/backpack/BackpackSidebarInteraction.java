package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.EMIBackpacked;
import com.crispyraccoon.emibackpacked.network.BackpackDragPacket;
import com.crispyraccoon.emibackpacked.network.BackpackNetwork;
import com.crispyraccoon.emibackpacked.network.BackpackTransferPacket;
import dev.emi.emi.api.stack.EmiStack;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Client-side input state machine for the backpack sidebar page. It owns the vanilla-like
 * click/drag/keyboard semantics and the MouseTweaks-like right-drag and wheel interactions, while
 * leaving Shift+B deposit handling to the dedicated ShiftBDragTransfer / AbstractContainerScreenMixin path.
 */
public final class BackpackSidebarInteraction {
    private static BackpackEmiIngredient pressed;
    private static int pressedButton;
    private static boolean pressedShift;
    private static long pressedAt;
    private static boolean doubleCandidate;

    private static BackpackEmiIngredient lastClickSlot;
    private static long lastClickTime;
    private static int lastClickButton;

    private static boolean rightDragActive;
    private static boolean leftDragActive;
    private static long lastRightSlot = -1L;
    private static long lastQuickMoveSlot = -1L;
    private static final Set<Long> leftDragSlots = new LinkedHashSet<>();

    private static double scrollAcc;

    private BackpackSidebarInteraction() {
    }

    public static void onPress(BackpackEmiIngredient ingredient, int button, boolean shift) {
        pressed = ingredient;
        pressedButton = button;
        pressedShift = shift;
        pressedAt = System.currentTimeMillis();

        doubleCandidate = button == 0
                && !ingredient.isAggregate()
                && sameKey(ingredient, lastClickSlot)
                && pressedAt - lastClickTime < 250L
                && lastClickButton == 0;

        rightDragActive = false;
        leftDragActive = false;
        lastRightSlot = -1L;
        lastQuickMoveSlot = -1L;
        leftDragSlots.clear();
    }

    public static boolean hasPressed() {
        return pressed != null;
    }

    public static void onDrag(BackpackEmiIngredient ingredient, int button, boolean shift) {
        if (ingredient == null) {
            return;
        }

        if (button == 0 && shift && !ingredient.isAggregate()) {
            // Slide batch quick-move is a slot-mode gesture; aggregate/search cells follow
            // single-slot semantics, so only the release-driven quick move fires there.
            quickMoveDrag(ingredient);
        } else if (button == 1 && !shift && !ingredient.isAggregate() && !getCarried().isEmpty()) {
            rightDrag(ingredient);
        } else if (button == 0 && !shift && !ingredient.isAggregate() && !getCarried().isEmpty()) {
            leftDrag(ingredient);
        }
    }

    public static void onRelease(BackpackEmiIngredient ingredient, int button, boolean shift) {
        if (pressed == null) {
            reset();
            return;
        }

        // Double-click must be resolved before the Shift quick-move branch: a Shift + double-click
        // should batch-move all matching stacks, not degrade into a single-slot quick move. Use
        // lastClickSlot (the first click's cell) so the item identity survives the snapshot refresh
        // that empties the clicked slot after the first quick-move/pickup.
        if (doubleCandidate && button == 0 && !leftDragActive && !rightDragActive) {
            if (shift) {
                sendQuickMoveAll(lastClickSlot);
            } else {
                sendPickupAll(lastClickSlot);
            }
            lastClickSlot = null;
            lastClickTime = 0L;
            reset();
            return;
        }

        if (button == 0 && shift) {
            if (lastQuickMoveSlot < 0) {
                sendQuickMove(pressed);
            }
            rememberClick();
            reset();
            return;
        }

        if (leftDragActive && !leftDragSlots.isEmpty()) {
            sendEvenDrag();
            rememberClick();
            reset();
            return;
        }

        if (rightDragActive) {
            rememberClick();
            reset();
            return;
        }

        if ((button == 0 || button == 1) && pressed != null) {
            sendPickup(pressed, button);
        }

        rememberClick();
        reset();
    }

    /**
     * Handles Shift + mouse wheel over a non-empty backpack cell. Returns true when the event was
     * consumed; empty/placeholder cells should be left alone so EMI can still page the sidebar.
     */
    public static boolean onScroll(BackpackEmiIngredient ingredient, double delta) {
        if (ingredient == null || ingredient.isEmpty()) {
            return false;
        }

        ItemStack cached = cached(ingredient);
        if (cached.isEmpty()) {
            return false;
        }

        ItemStack carried = getCarried();
        if (!carried.isEmpty() && ItemStack.isSameItemSameComponents(carried, cached)) {
            return true;
        }

        if (scrollAcc != 0 && Math.signum(delta) != Math.signum(scrollAcc)) {
            scrollAcc = 0;
        }
        scrollAcc += delta;
        int amount = (int) scrollAcc;
        scrollAcc -= amount;
        if (amount == 0) {
            return true;
        }

        boolean push = amount < 0;
        int count = Math.abs(amount);
        int action = push ? BackpackTransferPacket.ACTION_WHEEL_PUSH : BackpackTransferPacket.ACTION_WHEEL_PULL;
        if (ingredient.isAggregate()) {
            action = push ? BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PUSH : BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PULL;
        }
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached, count, action, 0);
        return true;
    }

    /**
     * Return gesture for the aggregated view (aggregate mode and search mode): with an item on the
     * cursor and the mouse over empty sidebar grid space, put the carried stack back into the
     * backpacks. Left click returns the whole carried stack, right click returns one item, matching
     * vanilla slot semantics. The server merges into existing equal stacks first and then fills the
     * first valid slot across every equipped backpack.
     */
    public static boolean tryReturnCarried(int mouseX, int mouseY, int button, boolean shift) {
        if (shift || (button != 0 && button != 1)) {
            return false;
        }
        if (!BackpackSidebar.isAggregateView() || !BackpackSidebar.isInSidebarArea(mouseX, mouseY)) {
            return false;
        }

        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }

        int amount = button == 0 ? carried.getCount() : 1;
        if (amount <= 0) {
            return false;
        }

        if (!sendReturnCarried(amount, button)) {
            return false;
        }
        reset();
        return true;
    }

    /**
     * Sends the carried-return packet shared by the blank-space gesture and aggregate-cell clicks
     * with an item on the cursor. The server ignores backpackIndex/slotIndex for this action and
     * deposits across every equipped backpack.
     */
    private static boolean sendReturnCarried(int amount, int button) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Config.ENABLE_INTEGRATION.get() || minecraft.player == null || minecraft.getConnection() == null) {
            return false;
        }

        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }

        int backpackIndex = BackpackSidebar.getCurrentBackpackIndex();
        if (backpackIndex < 0) {
            return false;
        }

        if (Config.DEBUG_LOG.get()) {
            EMIBackpacked.LOGGER.info("EMIBackpacked return carried backpack={} amount={} button={}",
                    backpackIndex, amount, button);
        }
        BackpackNetwork.sendToServer(new BackpackTransferPacket(
                minecraft.player.containerMenu.containerId, backpackIndex, -1, -1,
                carried.copy(), amount, BackpackTransferPacket.ACTION_RETURN_CARRIED, button));
        return true;
    }

    public static void reset() {
        pressed = null;
        pressedButton = 0;
        pressedShift = false;
        pressedAt = 0L;
        doubleCandidate = false;
        rightDragActive = false;
        leftDragActive = false;
        lastRightSlot = -1L;
        lastQuickMoveSlot = -1L;
        leftDragSlots.clear();
        scrollAcc = 0;
    }

    private static void quickMoveDrag(BackpackEmiIngredient ingredient) {
        long key = key(ingredient);
        if (key == lastQuickMoveSlot) {
            return;
        }
        lastQuickMoveSlot = key;
        sendQuickMove(ingredient);
    }

    private static void rightDrag(BackpackEmiIngredient ingredient) {
        long key = key(ingredient);
        if (key == lastRightSlot) {
            return;
        }

        if (!rightDragActive) {
            rightDragActive = true;
            if (pressed != null && !sameKey(pressed, ingredient)) {
                sendPickupPrimary(pressed, 1);
            }
        }

        lastRightSlot = key;
        sendPickupPrimary(ingredient, 1);
    }

    private static void leftDrag(BackpackEmiIngredient ingredient) {
        if (!leftDragActive) {
            if (sameKey(ingredient, pressed)) {
                return;
            }
            leftDragActive = true;
        }
        leftDragSlots.add(key(ingredient));
    }

    private static void sendQuickMove(BackpackEmiIngredient ingredient) {
        ItemStack cached = cached(ingredient);
        int action = ingredient.isAggregate()
                ? BackpackTransferPacket.ACTION_AGGREGATE_QUICK_MOVE
                : BackpackTransferPacket.ACTION_QUICK_MOVE;
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached,
                cached.isEmpty() ? 0 : cached.getCount(), action, 0);
    }

    private static void sendPickup(BackpackEmiIngredient ingredient, int button) {
        ItemStack carried = getCarried();
        if (ingredient.isAggregate() && !carried.isEmpty()) {
            // Aggregate/search cells: a click with an item on the cursor always deposits the carried
            // stack (merge into equal stacks first, then the first empty slot), regardless of the
            // clicked cell's content. Shared with the blank-space return gesture.
            sendReturnCarried(button == 0 ? carried.getCount() : 1, button);
            return;
        }
        ItemStack cached = cached(ingredient);
        int action = ingredient.isAggregate()
                ? BackpackTransferPacket.ACTION_AGGREGATE_PICKUP
                : BackpackTransferPacket.ACTION_PICKUP;
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached,
                cached.getCount(), action, button);
    }

    private static void sendPickupPrimary(BackpackEmiIngredient ingredient, int button) {
        ItemStack cached = cached(ingredient);
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached,
                cached.getCount(), BackpackTransferPacket.ACTION_PICKUP, button);
    }

    private static void sendPickupAll(BackpackEmiIngredient ingredient) {
        ItemStack cached = cached(ingredient);
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached,
                cached.getCount(), BackpackTransferPacket.ACTION_PICKUP_ALL, 0);
    }

    private static void sendQuickMoveAll(BackpackEmiIngredient ingredient) {
        ItemStack cached = cached(ingredient);
        send(ingredient.getBackpackIndex(), ingredient.getSlotIndex(), -1, cached,
                cached.getCount(), BackpackTransferPacket.ACTION_QUICK_MOVE_ALL, 0);
    }

    private static void sendEvenDrag() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null || pressed == null) {
            return;
        }

        ItemStack carried = minecraft.player.containerMenu.getCarried();
        if (carried.isEmpty()) {
            return;
        }

        List<Integer> slots = new ArrayList<>(leftDragSlots.size());
        for (long key : leftDragSlots) {
            slots.add((int) key);
        }
        BackpackNetwork.sendToServer(new BackpackDragPacket(
                minecraft.player.containerMenu.containerId,
                pressed.getBackpackIndex(),
                BackpackDragPacket.MODE_EVEN,
                List.copyOf(slots),
                carried.copy()));
    }

    private static void send(int backpackIndex, int slotIndex, int sourceSlotIndex, ItemStack requested,
                             int amount, int action, int button) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Config.ENABLE_INTEGRATION.get() || minecraft.player == null || minecraft.getConnection() == null) {
            return;
        }
        if (Config.DEBUG_LOG.get()) {
            EMIBackpacked.LOGGER.info("EMIBackpacked sidebar action={} backpack={} slot={} amount={} button={}",
                    action, backpackIndex, slotIndex, amount, button);
        }
        BackpackNetwork.sendToServer(new BackpackTransferPacket(
                minecraft.player.containerMenu.containerId, backpackIndex, slotIndex, sourceSlotIndex,
                requested, amount, action, button));
    }

    private static ItemStack cached(BackpackEmiIngredient ingredient) {
        EmiStack stack = ingredient.getStack();
        return stack.isEmpty() ? ItemStack.EMPTY : stack.getItemStack().copy();
    }

    private static ItemStack getCarried() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? ItemStack.EMPTY : minecraft.player.containerMenu.getCarried();
    }

    private static long key(BackpackEmiIngredient ingredient) {
        return ((long) ingredient.getBackpackIndex() << 32) ^ ingredient.getSlotIndex();
    }

    private static boolean sameKey(BackpackEmiIngredient a, BackpackEmiIngredient b) {
        return a != null && b != null && a.getBackpackIndex() == b.getBackpackIndex()
                && a.getSlotIndex() == b.getSlotIndex();
    }

    private static void rememberClick() {
        lastClickSlot = pressed;
        lastClickTime = pressedAt;
        lastClickButton = pressedButton;
    }
}
