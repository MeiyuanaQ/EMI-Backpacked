package com.crispyraccoon.emibackpacked.backpack;

import com.mrcrayfish.backpacked.common.backpack.UnlockableSlots;
import com.mrcrayfish.backpacked.inventory.BackpackInventory;
import com.mrcrayfish.backpacked.inventory.BackpackedInventoryAccess;
import com.mrcrayfish.backpacked.item.BackpackItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BackpackContents {
    private BackpackContents() {
    }

    /**
     * Collects every equipped backpack as a page. Locked slots are omitted entirely; unlocked slots
     * are kept with their original slot index so the sidebar can address them precisely.
     */
    public static List<BackpackPage> collectAll(Player player) {
        BackpackedInventoryAccess access = (BackpackedInventoryAccess) player;
        int count = access.backpacked$GetBackpackInventoryCount();
        List<BackpackPage> pages = new ArrayList<>(Math.max(0, count));
        for (int index = 0; index < count; index++) {
            BackpackInventory inventory = access.backpacked$GetBackpackInventory(index);
            if (inventory == null) {
                continue;
            }

            int columns;
            int rows;
            UnlockableSlots unlockableSlots = UnlockableSlots.ALL;
            ItemStack backpackStack = inventory.getBackpackStack();
            if (backpackStack.getItem() instanceof BackpackItem item) {
                columns = item.getColumnCount();
                rows = item.getRowCount();
                UnlockableSlots slots = item.getUnlockableSlots(backpackStack);
                if (slots != null) {
                    unlockableSlots = slots;
                }
            } else {
                columns = inventory.getContainerSize();
                rows = 1;
            }

            List<Integer> slotIndices = new ArrayList<>(inventory.getContainerSize());
            List<ItemStack> stacks = new ArrayList<>(inventory.getContainerSize());
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (unlockableSlots.isUnlocked(slot)) {
                    slotIndices.add(slot);
                    stacks.add(inventory.getItem(slot).copy());
                }
            }

            pages.add(new BackpackPage(index, columns, rows, slotIndices, stacks));
        }
        return pages;
    }
}
