package com.crispyraccoon.emibackpacked;

import com.crispyraccoon.emibackpacked.backpack.BackpackClientCache;
import com.crispyraccoon.emibackpacked.backpack.BackpackEmiIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackPlaceholderIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarInteraction;
import com.crispyraccoon.emibackpacked.backpack.BackpackScrollInput;
import com.crispyraccoon.emibackpacked.backpack.ShiftBDragTransfer;
import com.crispyraccoon.emibackpacked.network.BackpackNetwork;
import com.crispyraccoon.emibackpacked.network.BackpackTransferPacket;
import com.crispyraccoon.emibackpacked.network.RequestBackpackContentsPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mrcrayfish.backpacked.client.gui.screen.inventory.BackpackScreen;
import com.mrcrayfish.backpacked.client.gui.screen.widget.popup.PopupMenuHandler;
import com.mrcrayfish.backpacked.common.Pagination;
import com.mrcrayfish.backpacked.platform.ClientServices;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.screen.EmiScreenBase;
import dev.emi.emi.screen.EmiScreenManager;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    private static int tickCounter;
    private static boolean sidebarPressConsumed;
    private static long lastNavigationTime = Long.MIN_VALUE;
    private static boolean pendingMouseRestore;
    private static double pendingMouseX;
    private static double pendingMouseY;

    static {
        BackpackClientCache.setRefreshHook(EmiScreenManager::forceRecalculate);
    }

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        BackpackClientCache.invalidate();
        requestSnapshot();
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() != null) {
            requestSnapshot();
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        // Refresh after closing any screen (e.g. the Backpacked backpack GUI after unlocking slots)
        // so the sidebar boundary reflects the latest unlock state without waiting for the tick poll.
        requestSnapshot();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        // Keep the sidebar live while the player is inside a screen (e.g. backpack GUI sorting).
        if (Minecraft.getInstance().screen != null && Config.ENABLE_INTEGRATION.get() && ++tickCounter % 20 == 0) {
            requestSnapshot();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButtonPressedPre(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            sidebarPressConsumed = false;
            return;
        }

        int button = event.getButton();
        boolean shift = Screen.hasShiftDown();

        // Shift+B is a dedicated deposit gesture and must not be swallowed by the sidebar state machine.
        if (button == 0 && shift && isBKeyDown()) {
            sidebarPressConsumed = false;
            return;
        }

        int mouseX = (int) event.getMouseX();
        int mouseY = (int) event.getMouseY();
        EmiIngredient hovered = getHoveredSidebarIngredient(mouseX, mouseY);
        if (hovered == null) {
            if (BackpackSidebarInteraction.tryReturnCarried(mouseX, mouseY, button, shift)) {
                sidebarPressConsumed = true;
                event.setCanceled(true);
            } else {
                sidebarPressConsumed = false;
            }
            return;
        }

        if (hovered instanceof BackpackPlaceholderIngredient) {
            sidebarPressConsumed = true;
            event.setCanceled(true);
            return;
        }

        if (hovered instanceof BackpackEmiIngredient backpackIngredient) {
            if (button == 0 || button == 1) {
                BackpackSidebar.selectBackpack(backpackIngredient.getBackpackIndex());
                BackpackSidebarInteraction.onPress(backpackIngredient, button, shift);
                sidebarPressConsumed = true;
                event.setCanceled(true);
            } else if (handleMouseSideButton(backpackIngredient, button)) {
                sidebarPressConsumed = true;
                event.setCanceled(true);
            } else {
                sidebarPressConsumed = false;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseDraggedPre(ScreenEvent.MouseDragged.Pre event) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        if (event.getMouseButton() == 0 && Screen.hasShiftDown() && isBKeyDown() && ShiftBDragTransfer.isActive()) {
            ShiftBDragTransfer.transfer(getHoveredSlot());
            event.setCanceled(true);
            return;
        }

        if (BackpackSidebarInteraction.hasPressed()) {
            BackpackEmiIngredient ingredient = getHoveredBackpackIngredient((int) event.getMouseX(), (int) event.getMouseY());
            if (ingredient != null) {
                BackpackSidebarInteraction.onDrag(ingredient, event.getMouseButton(), Screen.hasShiftDown());
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMouseButtonReleasedPre(ScreenEvent.MouseButtonReleased.Pre event) {
        if (Config.ENABLE_INTEGRATION.get()) {
            boolean handledBackpackPress = BackpackSidebarInteraction.hasPressed() || sidebarPressConsumed;
            BackpackEmiIngredient ingredient = getHoveredBackpackIngredient((int) event.getMouseX(), (int) event.getMouseY());
            BackpackSidebarInteraction.onRelease(ingredient, event.getButton(), Screen.hasShiftDown());
            if (handledBackpackPress) {
                // The press was consumed by the sidebar (item cell, placeholder, or bound side
                // button), so the release must be too. Otherwise AbstractContainerScreen.mouseReleased
                // sees the now-non-empty cursor over the sidebar (no real Slot) and emits a PICKUP on
                // slot -999, throwing the item.
                event.setCanceled(true);
            }
        }
        sidebarPressConsumed = false;
        ShiftBDragTransfer.reset();
    }

    @SubscribeEvent
    public static void onKeyPressedPre(ScreenEvent.KeyPressed.Pre event) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || EmiScreenManager.search.isFocused()) {
            return;
        }

        BackpackEmiIngredient ingredient = getHoveredBackpackIngredientAtMouse();
        if (ingredient == null) {
            return;
        }

        InputConstants.Key key = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
        if (minecraft.options.keyDrop.isActiveAndMatches(key)) {
            sendThrow(ingredient, Screen.hasControlDown() ? 1 : 0);
            event.setCanceled(true);
            return;
        }

        if (minecraft.options.keySwapOffhand.isActiveAndMatches(key)) {
            sendSwap(ingredient, BackpackTransferPacket.BUTTON_OFFHAND);
            event.setCanceled(true);
            return;
        }

        for (int i = 0; i < 9; i++) {
            if (minecraft.options.keyHotbarSlots[i].isActiveAndMatches(key)) {
                sendSwap(ingredient, i);
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onMouseScrolledPre(ScreenEvent.MouseScrolled.Pre event) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        if (handleBackpackScreenScroll(event)) {
            return;
        }

        BackpackEmiIngredient ingredient = getHoveredBackpackIngredient((int) event.getMouseX(), (int) event.getMouseY());
        if (BackpackScrollInput.shouldMoveItem(Screen.hasShiftDown(), ingredient != null,
                ingredient == null || ingredient.isEmpty())
                && BackpackSidebarInteraction.onScroll(ingredient, event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenInitPost(ScreenEvent.Init.Post event) {
        if (pendingMouseRestore && event.getScreen() instanceof BackpackScreen) {
            ClientServices.CLIENT.setMousePos(pendingMouseX, pendingMouseY);
            pendingMouseRestore = false;
        }
    }

    private static boolean handleBackpackScreenScroll(ScreenEvent.MouseScrolled.Pre event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof BackpackScreen backpackScreen)) {
            return false;
        }
        if (!(screen instanceof PopupMenuHandler popup) || popup.hasPopupMenu()) {
            return false;
        }

        Pagination pagination = backpackScreen.getMenu().getPagination();
        if (pagination.totalPages() <= 1 || !isMouseInsideInventoryUi(backpackScreen, event.getMouseX(), event.getMouseY())) {
            return false;
        }

        Slot hoveredSlot = backpackScreen.getSlotUnderMouse();
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            return false;
        }

        double scrollDelta = event.getScrollDeltaY();
        if (scrollDelta > 0 && pagination.currentPage() > 1 && canNavigate()) {
            lastNavigationTime = Util.getMillis();
            captureMouse();
            pagination.previousPage();
            event.setCanceled(true);
            return true;
        }
        if (scrollDelta < 0 && pagination.currentPage() < pagination.totalPages() && canNavigate()) {
            lastNavigationTime = Util.getMillis();
            captureMouse();
            pagination.nextPage();
            event.setCanceled(true);
            return true;
        }
        return false;
    }

    private static boolean isMouseInsideInventoryUi(BackpackScreen screen, double mouseX, double mouseY) {
        int guiLeft = screen.getGuiLeft();
        int guiTop = screen.getGuiTop();
        return mouseX >= guiLeft && mouseX < guiLeft + screen.getXSize()
                && mouseY >= guiTop && mouseY < guiTop + screen.getYSize();
    }

    private static boolean canNavigate() {
        long now = Util.getMillis();
        return lastNavigationTime == Long.MIN_VALUE
                || now - lastNavigationTime >= Config.NAVIGATION_COOLDOWN_MS.getAsInt();
    }

    private static void captureMouse() {
        MouseHandler handler = Minecraft.getInstance().mouseHandler;
        pendingMouseX = handler.xpos();
        pendingMouseY = handler.ypos();
        pendingMouseRestore = true;
    }

    private static boolean handleMouseSideButton(BackpackEmiIngredient ingredient, int button) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        }

        if (minecraft.options.keySwapOffhand.matchesMouse(button)) {
            sendSwap(ingredient, BackpackTransferPacket.BUTTON_OFFHAND);
            return true;
        }

        for (int i = 0; i < 9; i++) {
            if (minecraft.options.keyHotbarSlots[i].matchesMouse(button)) {
                sendSwap(ingredient, i);
                return true;
            }
        }
        return false;
    }

    private static void sendThrow(BackpackEmiIngredient ingredient, int button) {
        ItemStack cached = getCachedStack(ingredient);
        int action = ingredient.isAggregate()
                ? BackpackTransferPacket.ACTION_AGGREGATE_THROW
                : BackpackTransferPacket.ACTION_THROW;
        send(ingredient, cached, cached.isEmpty() ? 0 : cached.getCount(), action, button);
    }

    private static void sendSwap(BackpackEmiIngredient ingredient, int button) {
        ItemStack cached = getCachedStack(ingredient);
        int action = ingredient.isAggregate()
                ? BackpackTransferPacket.ACTION_AGGREGATE_SWAP
                : BackpackTransferPacket.ACTION_SWAP;
        send(ingredient, cached, cached.isEmpty() ? 0 : cached.getCount(), action, button);
    }

    private static void send(BackpackEmiIngredient ingredient, ItemStack requested, int amount, int action, int button) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            return;
        }
        BackpackNetwork.sendToServer(new BackpackTransferPacket(
                minecraft.player.containerMenu.containerId,
                ingredient.getBackpackIndex(),
                ingredient.getSlotIndex(),
                -1,
                requested,
                amount,
                action,
                button));
    }

    private static ItemStack getCachedStack(BackpackEmiIngredient ingredient) {
        EmiStack stack = ingredient.getStack();
        return stack.isEmpty() ? ItemStack.EMPTY : stack.getItemStack().copy();
    }

    private static EmiIngredient getHoveredSidebarIngredient(int mouseX, int mouseY) {
        if (EmiScreenBase.getCurrent().isEmpty()) {
            return null;
        }
        EmiStackInteraction hovered = EmiApi.getHoveredStack(mouseX, mouseY, false);
        EmiIngredient stack = hovered.getStack();
        return stack instanceof BackpackEmiIngredient || stack instanceof BackpackPlaceholderIngredient ? stack : null;
    }

    private static BackpackEmiIngredient getHoveredBackpackIngredient(int mouseX, int mouseY) {
        EmiIngredient ingredient = getHoveredSidebarIngredient(mouseX, mouseY);
        return ingredient instanceof BackpackEmiIngredient backpackIngredient ? backpackIngredient : null;
    }

    private static BackpackEmiIngredient getHoveredBackpackIngredientAtMouse() {
        // EMI keeps lastMouseX/lastMouseY in GUI-scaled coordinates every render and uses them for
        // its own key interactions; reuse them so keyboard hover hit-testing matches EMI exactly.
        return getHoveredBackpackIngredient(EmiScreenManager.lastMouseX, EmiScreenManager.lastMouseY);
    }

    private static Slot getHoveredSlot() {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> containerScreen) {
            return containerScreen.getSlotUnderMouse();
        }
        return null;
    }

    private static boolean isBKeyDown() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_B);
    }

    private static void requestSnapshot() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() != null && Config.ENABLE_INTEGRATION.get()) {
            BackpackNetwork.sendToServer(new RequestBackpackContentsPacket(BackpackClientCache.getVersion()));
        }
    }
}
