package com.crispyraccoon.emibackpacked.backpack;

import java.util.Collections;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public record BackpackPage(int backpackIndex, int columns, int rows, List<Integer> slotIndices, List<ItemStack> stacks) {
    public BackpackPage {
        slotIndices = List.copyOf(slotIndices);
        stacks = List.copyOf(stacks);
    }

    public int maxSlots() {
        return columns * rows;
    }

    public boolean isUnlocked(int slotIndex) {
        return slotIndexOf(slotIndex) >= 0;
    }

    public ItemStack getStack(int slotIndex) {
        int index = slotIndexOf(slotIndex);
        return index < 0 ? ItemStack.EMPTY : stacks.get(index);
    }

    /**
     * {@code slotIndices} is always produced in ascending slot order (BackpackContents.collectAll
     * walks slots 0..containerSize and only appends unlocked ones), so a binary search replaces the
     * previous linear scan that ran for every cell on the render hot path.
     */
    private int slotIndexOf(int slotIndex) {
        return Collections.binarySearch(slotIndices, slotIndex);
    }
}
