package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.EMIBackpacked;
import com.crispyraccoon.emibackpacked.network.BackpackDragPacket;
import com.crispyraccoon.emibackpacked.network.BackpackTransferPacket;
import com.mrcrayfish.backpacked.common.backpack.UnlockableSlots;
import com.mrcrayfish.backpacked.inventory.BackpackInventory;
import com.mrcrayfish.backpacked.inventory.BackpackedInventoryAccess;
import com.mrcrayfish.backpacked.item.BackpackItem;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BackpackTransfer {
    private BackpackTransfer() {
    }

    public static void handle(ServerPlayer player, BackpackTransferPacket packet) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != packet.syncId()) {
            return;
        }

        if (Config.DEBUG_LOG.get()) {
            EMIBackpacked.LOGGER.info("EMIBackpacked transfer action={} backpack={} slot={} amount={} button={}",
                    packet.action(), packet.backpackIndex(), packet.slotIndex(), packet.amount(), packet.button());
        }

        if (isAllBackpackAction(packet.action())) {
            List<BackpackInventory> backpacks = resolveBackpacks(player);
            if (backpacks.isEmpty()) {
                return;
            }
            handleAllBackpackAction(player, backpacks, packet);
            for (BackpackInventory backpack : backpacks) {
                backpack.saveItemsToStack();
            }
        } else {
            BackpackInventory backpack = resolveBackpack(player, packet.backpackIndex());
            if (backpack == null) {
                return;
            }
            handleSingleBackpackAction(player, backpack, packet);
            backpack.saveItemsToStack();
        }
        menu.broadcastChanges();
    }

    private static void handleSingleBackpackAction(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        switch (packet.action()) {
            case BackpackTransferPacket.ACTION_PICKUP -> handleSidebarClick(player, backpack, packet);
            case BackpackTransferPacket.ACTION_QUICK_MOVE -> handleQuickMove(player, backpack, packet);
            case BackpackTransferPacket.ACTION_DEPOSIT -> handleDeposit(player, backpack, packet);
            case BackpackTransferPacket.ACTION_DEPOSIT_ALL -> handleDepositAll(player, backpack, packet);
            case BackpackTransferPacket.ACTION_PICKUP_ALL -> handlePickupAll(player, backpack);
            case BackpackTransferPacket.ACTION_QUICK_MOVE_ALL -> handleQuickMoveAll(player, backpack, packet);
            case BackpackTransferPacket.ACTION_THROW -> handleThrow(player, backpack, packet);
            case BackpackTransferPacket.ACTION_SWAP -> handleSwap(player, backpack, packet);
            case BackpackTransferPacket.ACTION_WHEEL_PUSH -> handleWheelPush(player, backpack, packet);
            case BackpackTransferPacket.ACTION_WHEEL_PULL -> handleWheelPull(player, backpack, packet);
            default -> {
            }
        }
    }

    private static void handleAllBackpackAction(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        switch (packet.action()) {
            case BackpackTransferPacket.ACTION_AGGREGATE_PICKUP -> handleAggregatePickup(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_AGGREGATE_QUICK_MOVE -> handleAggregateQuickMove(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_AGGREGATE_THROW -> handleAggregateThrow(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_AGGREGATE_SWAP -> handleAggregateSwap(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PUSH -> handleAggregateWheelPush(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PULL -> handleAggregateWheelPull(player, backpacks, packet);
            case BackpackTransferPacket.ACTION_RETURN_CARRIED -> handleReturnCarried(player, backpacks, packet);
            default -> {
            }
        }
    }

    private static boolean isAllBackpackAction(int action) {
        return action == BackpackTransferPacket.ACTION_AGGREGATE_PICKUP
                || action == BackpackTransferPacket.ACTION_AGGREGATE_QUICK_MOVE
                || action == BackpackTransferPacket.ACTION_AGGREGATE_THROW
                || action == BackpackTransferPacket.ACTION_AGGREGATE_SWAP
                || action == BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PUSH
                || action == BackpackTransferPacket.ACTION_AGGREGATE_WHEEL_PULL
                || action == BackpackTransferPacket.ACTION_RETURN_CARRIED;
    }

    public static void handleDrag(ServerPlayer player, BackpackDragPacket packet) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != packet.syncId()) {
            return;
        }

        BackpackInventory backpack = resolveBackpack(player, packet.backpackIndex());
        if (backpack == null) {
            return;
        }

        if (packet.mode() != BackpackDragPacket.MODE_EVEN && packet.mode() != BackpackDragPacket.MODE_ONE) {
            return;
        }

        ItemStack carried = menu.getCarried();
        if (carried.isEmpty() || !ItemStack.isSameItemSameComponents(carried, packet.requested())) {
            return;
        }

        Set<Integer> slots = new LinkedHashSet<>();
        for (int slot : packet.slotIndices()) {
            if (isValidBackpackSlot(backpack, slot)) {
                slots.add(slot);
            }
        }
        if (slots.isEmpty()) {
            return;
        }

        if (packet.mode() == BackpackDragPacket.MODE_EVEN) {
            distributeEven(player, backpack, new ArrayList<>(slots));
        } else {
            for (int slot : slots) {
                if (menu.getCarried().isEmpty()) {
                    break;
                }
                insertFromCursorIntoSlot(player, backpack, slot, 1);
            }
        }
        backpack.saveItemsToStack();
        menu.broadcastChanges();
    }

    private static void handleSidebarClick(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        ItemStack actual = backpack.getItem(slot);

        if (actual.isEmpty()) {
            if (carried.isEmpty()) {
                return;
            }
            int amount = packet.button() == 0 ? carried.getCount() : 1;
            insertFromCursorIntoSlot(player, backpack, slot, amount);
        } else if (carried.isEmpty()) {
            int amount = BackpackTransferAmounts.pickupAmount(actual.getCount(), actual.getMaxStackSize(), packet.button() == 1);
            withdrawIntoCarried(player, backpack, slot, amount);
        } else if (ItemStack.isSameItemSameComponents(actual, carried)) {
            int amount = packet.button() == 0 ? carried.getCount() : 1;
            insertFromCursorIntoSlot(player, backpack, slot, amount);
        } else if (backpack.canPlaceItem(slot, carried)) {
            int slotLimit = backpack.getMaxStackSize(carried);
            if (carried.getCount() <= slotLimit && actual.getCount() <= actual.getMaxStackSize()) {
                menu.setCarried(actual.copy());
                backpack.setItem(slot, carried.copy());
            }
        }
    }

    private static void handleQuickMove(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }

        ItemStack actual = backpack.getItem(slot);
        if (actual.isEmpty()) {
            return;
        }
        if (!packet.requested().isEmpty() && !ItemStack.isSameItemSameComponents(actual, packet.requested())) {
            return;
        }

        int requestedAmount = packet.amount() > 0 ? packet.amount() : actual.getCount();
        int amount = BackpackTransferAmounts.quickMoveAmount(Math.min(requestedAmount, actual.getCount()), actual.getMaxStackSize());

        ItemStack removed = backpack.removeItem(slot, amount);
        if (removed.isEmpty()) {
            return;
        }
        ItemStack leftover = insertIntoMainInventory(player, removed);
        putLeftoverBack(player, backpack, leftover);
    }

    private static void handleDeposit(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        AbstractContainerMenu menu = player.containerMenu;

        if (packet.slotIndex() >= 0) {
            // Exact-slot deposit, kept for compatibility with older paths; normal sidebar clicks now
            // use ACTION_PICKUP. The carried stack is restored when the slot is locked or invalid.
            int slot = packet.slotIndex();
            if (!isValidBackpackSlot(backpack, slot)) {
                return;
            }
            ItemStack carried = menu.getCarried();
            if (carried.isEmpty() || !ItemStack.isSameItemSameComponents(carried, packet.requested())) {
                return;
            }
            int amount = Math.min(packet.amount(), carried.getCount());
            if (amount <= 0) {
                return;
            }
            insertFromCursorIntoSlot(player, backpack, slot, amount);
            return;
        }

        // Shift+B deposit from a real container slot: take from that exact slot and insert into the
        // first available unlocked backpack slot.
        ItemStack deposited = packet.sourceSlotIndex() >= 0
                ? removeFromSlot(player, packet.sourceSlotIndex(), packet.requested(), packet.amount())
                : removeFromPlayerInventory(player, packet.requested(), packet.amount());
        if (deposited.isEmpty()) {
            return;
        }
        ItemStack leftover = backpack.addItem(deposited);
        if (!leftover.isEmpty()) {
            player.getInventory().placeItemBackInInventory(leftover);
        }
    }

    private static void handleDepositAll(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        for (Slot slot : menu.slots) {
            if (slot == null || !slot.mayPickup(player)) {
                continue;
            }
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                continue;
            }

            ItemStack taken = slot.safeTake(stack.getCount(), stack.getCount(), player);
            if (taken.isEmpty()) {
                continue;
            }
            ItemStack leftover = backpack.addItem(taken);
            if (!leftover.isEmpty()) {
                player.getInventory().placeItemBackInInventory(leftover);
                break;
            }
        }
    }

    private static void handlePickupAll(ServerPlayer player, BackpackInventory backpack) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return;
        }

        int max = carried.getMaxStackSize();
        for (int slot = 0; slot < backpack.getContainerSize() && carried.getCount() < max; slot++) {
            if (!isValidBackpackSlot(backpack, slot)) {
                continue;
            }
            ItemStack stack = backpack.getItem(slot);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, carried)) {
                continue;
            }
            int space = BackpackTransferAmounts.pickupAllSpace(stack.getCount(), carried.getCount(), max);
            if (space <= 0) {
                break;
            }
            ItemStack removed = backpack.removeItem(slot, space);
            if (!removed.isEmpty()) {
                carried.grow(removed.getCount());
            }
        }
        menu.setCarried(carried);
    }

    private static void handleQuickMoveAll(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            if (!isValidBackpackSlot(backpack, slot)) {
                continue;
            }
            ItemStack stack = backpack.getItem(slot);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, packet.requested())) {
                continue;
            }
            int amount = BackpackTransferAmounts.quickMoveAmount(stack.getCount(), stack.getMaxStackSize());
            ItemStack removed = backpack.removeItem(slot, amount);
            if (removed.isEmpty()) {
                continue;
            }
            ItemStack leftover = insertIntoMainInventory(player, removed);
            putLeftoverBack(player, backpack, leftover);
        }
    }

    private static void handleThrow(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }

        ItemStack actual = backpack.getItem(slot);
        if (actual.isEmpty()) {
            return;
        }

        int amount = BackpackTransferAmounts.throwAmount(actual.getCount(), actual.getMaxStackSize(), packet.button() != 0);
        ItemStack removed = backpack.removeItem(slot, amount);
        if (!removed.isEmpty()) {
            player.drop(removed, true);
        }
    }

    private static void handleSwap(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }
        swapSlot(player, backpack, slot, packet.button());
    }

    private static void swapSlot(ServerPlayer player, BackpackInventory backpack, int slot, int button) {
        Inventory inventory = player.getInventory();
        ItemStack other;
        if (button == BackpackTransferPacket.BUTTON_OFFHAND) {
            other = inventory.offhand.get(0);
        } else if (button >= 0 && button < 9) {
            other = inventory.items.get(button);
        } else {
            return;
        }

        ItemStack backpackStack = backpack.getItem(slot);
        if (other.isEmpty() && backpackStack.isEmpty()) {
            return;
        }

        if (other.isEmpty()) {
            int amount = BackpackTransferAmounts.swapToHotbarAmount(backpackStack.getCount(), backpackStack.getMaxStackSize());
            ItemStack removed = backpack.removeItem(slot, amount);
            if (!removed.isEmpty()) {
                setInventoryItem(inventory, button, removed);
            }
        } else if (backpackStack.isEmpty()) {
            if (backpack.canPlaceItem(slot, other)) {
                ItemStack moved = other.copy();
                setInventoryItem(inventory, button, ItemStack.EMPTY);
                ItemStack leftover = insertIntoSlot(backpack, slot, moved);
                if (!leftover.isEmpty()) {
                    setInventoryItem(inventory, button, leftover);
                }
            }
        } else if (backpackStack.getCount() <= backpackStack.getMaxStackSize()
                && backpack.canPlaceItem(slot, other)) {
            int slotLimit = backpack.getMaxStackSize(other);
            if (other.getCount() <= slotLimit) {
                setInventoryItem(inventory, button, backpackStack.copy());
                backpack.setItem(slot, other.copy());
            } else {
                ItemStack split = other.split(slotLimit);
                setInventoryItem(inventory, button, other);
                backpack.setItem(slot, split);
                if (!backpackStack.isEmpty() && !inventory.add(backpackStack.copy())) {
                    player.drop(backpackStack.copy(), true);
                }
            }
        }
    }

    private static void handleWheelPush(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }

        ItemStack actual = backpack.getItem(slot);
        if (actual.isEmpty()) {
            return;
        }

        int requestedAmount = packet.amount() > 0 ? packet.amount() : 1;
        int amount = BackpackTransferAmounts.quickMoveAmount(Math.min(requestedAmount, actual.getCount()), actual.getMaxStackSize());

        ItemStack removed = backpack.removeItem(slot, amount);
        if (removed.isEmpty()) {
            return;
        }
        ItemStack leftover = insertIntoMainInventory(player, removed);
        putLeftoverBack(player, backpack, leftover);
    }

    private static void handleWheelPull(ServerPlayer player, BackpackInventory backpack, BackpackTransferPacket packet) {
        int slot = packet.slotIndex();
        if (!isValidBackpackSlot(backpack, slot)) {
            return;
        }

        ItemStack target = packet.requested();
        if (target.isEmpty()) {
            return;
        }

        ItemStack current = backpack.getItem(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, target)) {
            return;
        }
        if (!backpack.canPlaceItem(slot, target)) {
            return;
        }

        int wanted = packet.amount() > 0 ? packet.amount() : 1;
        int moved = 0;
        Inventory inventory = player.getInventory();
        // Search main inventory (9-35) first, matching the quick-move preference, by iterating
        // from last to first.
        for (int i = inventory.items.size() - 1; i >= 0 && moved < wanted; i--) {
            ItemStack stack = inventory.items.get(i);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, target)) {
                continue;
            }
            int take = Math.min(stack.getCount(), wanted - moved);
            ItemStack taken = inventory.removeItem(i, take);
            if (taken.isEmpty()) {
                continue;
            }
            ItemStack leftover = insertIntoSlot(backpack, slot, taken);
            moved += taken.getCount() - leftover.getCount();
            if (!leftover.isEmpty()) {
                inventory.placeItemBackInInventory(leftover);
                break;
            }
        }
    }

    private static void handleAggregatePickup(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            int max = requested.getMaxStackSize();
            int total = packet.amount() > 0 ? packet.amount() : max;
            int wanted = BackpackTransferAmounts.pickupAmount(total, max, packet.button() == 1);
            ItemStack collected = ItemStack.EMPTY;
            for (BackpackInventory backpack : backpacks) {
                for (int slot = 0; slot < backpack.getContainerSize() && collected.getCount() < wanted; slot++) {
                    if (!isValidBackpackSlot(backpack, slot)) {
                        continue;
                    }
                    ItemStack stack = backpack.getItem(slot);
                    if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                        continue;
                    }
                    int take = Math.min(stack.getCount(), wanted - collected.getCount());
                    ItemStack removed = backpack.removeItem(slot, take);
                    if (removed.isEmpty()) {
                        continue;
                    }
                    if (collected.isEmpty()) {
                        collected = removed;
                    } else {
                        collected.grow(removed.getCount());
                    }
                }
            }
            if (!collected.isEmpty()) {
                ItemStack leftover = insertIntoCarried(player, collected);
                putLeftoverBack(player, backpacks, leftover);
            }
            return;
        }

        if (ItemStack.isSameItemSameComponents(carried, requested)) {
            ItemStack remaining = carried;
            for (BackpackInventory backpack : backpacks) {
                for (int slot = 0; slot < backpack.getContainerSize() && !remaining.isEmpty(); slot++) {
                    if (!isValidBackpackSlot(backpack, slot)) {
                        continue;
                    }
                    ItemStack stack = backpack.getItem(slot);
                    if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(stack, requested)) {
                        continue;
                    }
                    if (!backpack.canPlaceItem(slot, remaining)) {
                        continue;
                    }
                    remaining = insertIntoSlot(backpack, slot, remaining);
                }
            }
            menu.setCarried(remaining);
            return;
        }

        // Carried a different item: put it into the first accessible slot that accepts it.
        for (BackpackInventory backpack : backpacks) {
            int depositSlot = findFirstValidSlot(backpack, carried);
            if (depositSlot >= 0) {
                insertFromCursorIntoSlot(player, backpack, depositSlot, carried.getCount());
                return;
            }
        }
    }

    private static void handleAggregateQuickMove(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }

        int maxStackSize = requested.getMaxStackSize();
        int total = packet.amount() > 0 ? packet.amount() : maxStackSize;
        int wanted = BackpackTransferAmounts.quickMoveAmount(total, maxStackSize);
        ItemStack collected = ItemStack.EMPTY;
        for (BackpackInventory backpack : backpacks) {
            for (int slot = 0; slot < backpack.getContainerSize() && collected.getCount() < wanted; slot++) {
                if (!isValidBackpackSlot(backpack, slot)) {
                    continue;
                }
                ItemStack stack = backpack.getItem(slot);
                if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                    continue;
                }
                int take = Math.min(stack.getCount(), wanted - collected.getCount());
                ItemStack removed = backpack.removeItem(slot, take);
                if (removed.isEmpty()) {
                    continue;
                }
                if (collected.isEmpty()) {
                    collected = removed;
                } else {
                    collected.grow(removed.getCount());
                }
            }
        }
        if (!collected.isEmpty()) {
            ItemStack leftover = insertIntoMainInventory(player, collected);
            putLeftoverBack(player, backpacks, leftover);
        }
    }

    private static void handleAggregateThrow(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }

        int maxStackSize = requested.getMaxStackSize();
        if (packet.button() == 0) {
            for (BackpackInventory backpack : backpacks) {
                for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
                    if (!isValidBackpackSlot(backpack, slot)) {
                        continue;
                    }
                    ItemStack stack = backpack.getItem(slot);
                    if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                        continue;
                    }
                    ItemStack removed = backpack.removeItem(slot, 1);
                    if (!removed.isEmpty()) {
                        player.drop(removed, true);
                        return;
                    }
                }
            }
            return;
        }

        ItemStack collected = ItemStack.EMPTY;
        for (BackpackInventory backpack : backpacks) {
            for (int slot = 0; slot < backpack.getContainerSize() && collected.getCount() < maxStackSize; slot++) {
                if (!isValidBackpackSlot(backpack, slot)) {
                    continue;
                }
                ItemStack stack = backpack.getItem(slot);
                if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                    continue;
                }
                int take = Math.min(stack.getCount(), maxStackSize - collected.getCount());
                ItemStack removed = backpack.removeItem(slot, take);
                if (removed.isEmpty()) {
                    continue;
                }
                if (collected.isEmpty()) {
                    collected = removed;
                } else {
                    collected.grow(removed.getCount());
                }
            }
        }
        if (!collected.isEmpty()) {
            player.drop(collected, true);
        }
    }

    private static void handleAggregateSwap(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }
        for (BackpackInventory backpack : backpacks) {
            int slot = findFirstMatchingSlot(backpack, requested);
            if (slot >= 0) {
                swapSlot(player, backpack, slot, packet.button());
                return;
            }
        }
    }

    private static void handleAggregateWheelPush(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }
        int wanted = packet.amount() > 0 ? packet.amount() : 1;
        for (BackpackInventory backpack : backpacks) {
            for (int slot = 0; slot < backpack.getContainerSize() && wanted > 0; slot++) {
                if (!isValidBackpackSlot(backpack, slot)) {
                    continue;
                }
                ItemStack stack = backpack.getItem(slot);
                if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                    continue;
                }
                int take = Math.min(wanted, Math.min(stack.getCount(), stack.getMaxStackSize()));
                ItemStack removed = backpack.removeItem(slot, take);
                if (removed.isEmpty()) {
                    continue;
                }
                wanted -= removed.getCount();
                ItemStack leftover = insertIntoMainInventory(player, removed);
                putLeftoverBack(player, backpack, leftover);
            }
        }
    }

    private static void handleAggregateWheelPull(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        ItemStack requested = packet.requested();
        if (requested.isEmpty()) {
            return;
        }
        int wanted = packet.amount() > 0 ? packet.amount() : 1;
        Inventory inventory = player.getInventory();
        int moved = 0;
        for (int i = inventory.items.size() - 1; i >= 0 && moved < wanted; i--) {
            ItemStack stack = inventory.items.get(i);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, requested)) {
                continue;
            }
            int take = Math.min(stack.getCount(), wanted - moved);
            ItemStack taken = inventory.removeItem(i, take);
            if (taken.isEmpty()) {
                continue;
            }
            ItemStack remaining = taken;
            for (BackpackInventory backpack : backpacks) {
                for (int slot = 0; slot < backpack.getContainerSize() && !remaining.isEmpty(); slot++) {
                    if (!isValidBackpackSlot(backpack, slot)) {
                        continue;
                    }
                    ItemStack current = backpack.getItem(slot);
                    if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, requested)) {
                        continue;
                    }
                    if (!backpack.canPlaceItem(slot, remaining)) {
                        continue;
                    }
                    remaining = insertIntoSlot(backpack, slot, remaining);
                }
            }
            moved += taken.getCount() - remaining.getCount();
            if (!remaining.isEmpty()) {
                inventory.placeItemBackInInventory(remaining);
                break;
            }
        }
    }

    private static int findFirstMatchingSlot(BackpackInventory backpack, ItemStack requested) {
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            if (isValidBackpackSlot(backpack, slot)
                    && ItemStack.isSameItemSameComponents(backpack.getItem(slot), requested)) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Search-mode return gesture: takes up to {@code amount} from the cursor and puts it back into
     * the backpacks, merging into existing equal stacks first and then filling the first valid slot
     * across every equipped backpack. Any part that could not be placed is returned to the cursor.
     */
    private static void handleReturnCarried(ServerPlayer player, List<BackpackInventory> backpacks, BackpackTransferPacket packet) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return;
        }

        ItemStack requested = packet.requested();
        if (!requested.isEmpty() && !ItemStack.isSameItemSameComponents(carried, requested)) {
            return;
        }

        int amount = packet.amount();
        if (amount <= 0) {
            amount = packet.button() == 0 ? carried.getCount() : 1;
        }
        amount = Math.min(amount, carried.getCount());
        if (amount <= 0) {
            return;
        }

        ItemStack deposit = carried.split(amount);
        if (deposit.isEmpty()) {
            return;
        }

        ItemStack remaining = deposit;
        for (BackpackInventory backpack : backpacks) {
            for (int slot = 0; slot < backpack.getContainerSize() && !remaining.isEmpty(); slot++) {
                if (!isValidBackpackSlot(backpack, slot)) {
                    continue;
                }
                ItemStack current = backpack.getItem(slot);
                if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, deposit)) {
                    continue;
                }
                if (!backpack.canPlaceItem(slot, remaining)) {
                    continue;
                }
                remaining = insertIntoSlot(backpack, slot, remaining);
            }
        }

        if (!remaining.isEmpty()) {
            carried.grow(remaining.getCount());
        }
        menu.setCarried(carried);
    }

    private static int findFirstValidSlot(BackpackInventory backpack, ItemStack stack) {
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            if (isValidBackpackSlot(backpack, slot) && backpack.canPlaceItem(slot, stack)) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Inserts up to {@code amount} items from the cursor into the exact backpack slot. Any part that
     * could not be placed (locked slot, banned item, different content) is returned to the cursor.
     */
    private static void insertFromCursorIntoSlot(ServerPlayer player, BackpackInventory backpack, int slot, int amount) {
        if (amount <= 0) {
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return;
        }

        amount = Math.min(amount, carried.getCount());
        ItemStack deposit = carried.split(amount);
        if (deposit.isEmpty()) {
            return;
        }

        if (!backpack.canPlaceItem(slot, deposit)) {
            carried.grow(deposit.getCount());
            return;
        }

        ItemStack leftover = insertIntoSlot(backpack, slot, deposit);
        if (!leftover.isEmpty()) {
            carried.grow(leftover.getCount());
        }
    }

    /**
     * Inserts a stack into one exact backpack slot (merging into an equal stack when present) and
     * returns the leftover that could not be placed. Does not mutate the input stack.
     */
    private static ItemStack insertIntoSlot(BackpackInventory backpack, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!backpack.canPlaceItem(slot, stack)) {
            return stack;
        }

        ItemStack existing = backpack.getItem(slot);
        int max = backpack.getMaxStackSize(stack);
        int count = stack.getCount();

        if (existing.isEmpty()) {
            if (count <= max) {
                backpack.setItem(slot, stack.copy());
                return ItemStack.EMPTY;
            }
            backpack.setItem(slot, stack.copyWithCount(max));
            return stack.copyWithCount(count - max);
        }

        if (ItemStack.isSameItemSameComponents(existing, stack)) {
            int move = Math.min(count, max - existing.getCount());
            if (move > 0) {
                existing.grow(move);
                backpack.setItem(slot, existing);
                return move >= count ? ItemStack.EMPTY : stack.copyWithCount(count - move);
            }
        }
        return stack;
    }

    private static void withdrawIntoCarried(ServerPlayer player, BackpackInventory backpack, int slot, int amount) {
        ItemStack actual = backpack.getItem(slot);
        if (actual.isEmpty()) {
            return;
        }

        amount = Math.max(1, Math.min(amount, actual.getCount()));
        amount = Math.min(amount, actual.getMaxStackSize());
        ItemStack removed = backpack.removeItem(slot, amount);
        if (removed.isEmpty()) {
            return;
        }

        ItemStack leftover = insertIntoCarried(player, removed);
        putLeftoverBack(player, backpack, leftover);
    }

    private static void distributeEven(ServerPlayer player, BackpackInventory backpack, List<Integer> slots) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        int slotCount = slots.size();
        if (slotCount == 0 || carried.isEmpty()) {
            return;
        }

        int base = Math.floorDiv(carried.getCount(), slotCount);
        for (int slot : slots) {
            if (carried.isEmpty()) {
                break;
            }
            ItemStack existing = backpack.getItem(slot);
            int existingCount;
            if (existing.isEmpty()) {
                if (!backpack.canPlaceItem(slot, carried)) {
                    continue;
                }
                existingCount = 0;
            } else {
                if (!ItemStack.isSameItemSameComponents(existing, carried)) {
                    continue;
                }
                existingCount = existing.getCount();
            }

            int slotLimit = backpack.getMaxStackSize(carried);
            int targetCount = Math.min(base + existingCount, slotLimit);
            int add = targetCount - existingCount;
            if (add <= 0) {
                continue;
            }
            add = Math.min(add, carried.getCount());
            if (add <= 0) {
                continue;
            }

            ItemStack toInsert = carried.split(add);
            ItemStack leftover = insertIntoSlot(backpack, slot, toInsert);
            if (!leftover.isEmpty()) {
                carried.grow(leftover.getCount());
            }
        }
        menu.setCarried(carried);
    }

    private static ItemStack removeFromSlot(ServerPlayer player, int sourceSlotIndex, ItemStack requested, int amount) {
        AbstractContainerMenu menu = player.containerMenu;
        if (sourceSlotIndex < 0 || sourceSlotIndex >= menu.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot sourceSlot = menu.slots.get(sourceSlotIndex);
        if (sourceSlot == null || !sourceSlot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack sourceStack = sourceSlot.getItem();
        if (sourceStack.isEmpty() || !ItemStack.isSameItemSameComponents(sourceStack, requested)) {
            return ItemStack.EMPTY;
        }
        int take = Math.min(Math.min(amount, requested.getCount()), sourceStack.getCount());
        ItemStack taken = sourceSlot.safeTake(take, take, player);
        if (!taken.isEmpty()) {
            sourceSlot.setChanged();
            menu.broadcastChanges();
        }
        return taken;
    }

    private static ItemStack removeFromPlayerInventory(ServerPlayer player, ItemStack requested, int amount) {
        if (requested.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        Inventory inventory = player.getInventory();
        int wanted = Math.min(amount, requested.getCount());
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, requested)) {
                int take = Math.min(wanted, stack.getCount());
                ItemStack taken = inventory.removeItem(i, take);
                if (result.isEmpty()) {
                    result = taken.copy();
                } else {
                    result.grow(taken.getCount());
                }
                wanted -= taken.getCount();
                if (wanted <= 0) {
                    break;
                }
            }
        }
        return result;
    }

    private static ItemStack insertIntoMainInventory(ServerPlayer player, ItemStack stack) {
        AbstractContainerMenu menu = player.containerMenu;
        Inventory playerInventory = player.getInventory();

        // Shift+left quick move prioritizes main inventory slots 9-35, then hotbar.
        for (Slot slot : menu.slots) {
            if (slot.container == playerInventory && slot.getSlotIndex() >= 9 && slot.getSlotIndex() < 36) {
                stack = slot.safeInsert(stack);
                if (stack.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }
        // Hotbar fallback only (slots 0-8); never the offhand (index 40) or armor (36-39).
        for (Slot slot : menu.slots) {
            if (slot.container == playerInventory && slot.getSlotIndex() < 9) {
                stack = slot.safeInsert(stack);
                if (stack.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }
        return stack;
    }

    private static ItemStack insertIntoCarried(ServerPlayer player, ItemStack stack) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            menu.setCarried(stack.copy());
            return ItemStack.EMPTY;
        }

        if (ItemStack.isSameItemSameComponents(carried, stack)) {
            int maxStackSize = Math.min(carried.getMaxStackSize(), stack.getMaxStackSize());
            int movable = Math.min(stack.getCount(), Math.max(0, maxStackSize - carried.getCount()));
            if (movable > 0) {
                carried.grow(movable);
                stack.shrink(movable);
                menu.setCarried(carried);
            }
        }

        return stack;
    }

    private static void putLeftoverBack(ServerPlayer player, BackpackInventory backpack, ItemStack leftover) {
        if (leftover.isEmpty()) {
            return;
        }
        ItemStack stillLeftover = backpack.addItem(leftover);
        if (!stillLeftover.isEmpty()) {
            player.drop(stillLeftover, false);
        }
    }

    private static void putLeftoverBack(ServerPlayer player, List<BackpackInventory> backpacks, ItemStack leftover) {
        if (leftover.isEmpty()) {
            return;
        }
        for (BackpackInventory backpack : backpacks) {
            leftover = backpack.addItem(leftover);
            if (leftover.isEmpty()) {
                return;
            }
        }
        player.drop(leftover, false);
    }

    private static boolean isValidBackpackSlot(BackpackInventory backpack, int slot) {
        if (slot < 0 || slot >= backpack.getContainerSize()) {
            return false;
        }
        ItemStack backpackStack = backpack.getBackpackStack();
        if (backpackStack.getItem() instanceof BackpackItem item) {
            UnlockableSlots slots = item.getUnlockableSlots(backpackStack);
            if (slots != null) {
                return slots.isUnlocked(slot);
            }
        }
        return true;
    }

    private static void setInventoryItem(Inventory inventory, int button, ItemStack stack) {
        if (button == BackpackTransferPacket.BUTTON_OFFHAND) {
            inventory.offhand.set(0, stack);
        } else if (button >= 0 && button < 9) {
            inventory.items.set(button, stack);
        }
    }

    private static BackpackInventory resolveBackpack(ServerPlayer player, int backpackIndex) {
        BackpackedInventoryAccess access = (BackpackedInventoryAccess) player;
        if (backpackIndex < 0 || backpackIndex >= access.backpacked$GetBackpackInventoryCount()) {
            return null;
        }
        return access.backpacked$GetBackpackInventory(backpackIndex);
    }

    private static List<BackpackInventory> resolveBackpacks(ServerPlayer player) {
        BackpackedInventoryAccess access = (BackpackedInventoryAccess) player;
        int count = access.backpacked$GetBackpackInventoryCount();
        List<BackpackInventory> result = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            BackpackInventory backpack = access.backpacked$GetBackpackInventory(i);
            if (backpack != null) {
                result.add(backpack);
            }
        }
        return result;
    }
}
