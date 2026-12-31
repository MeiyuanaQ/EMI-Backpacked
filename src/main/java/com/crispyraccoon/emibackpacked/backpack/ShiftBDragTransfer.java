package com.crispyraccoon.emibackpacked.backpack;

import net.minecraft.world.inventory.Slot;

public final class ShiftBDragTransfer {
    private static boolean active;
    private static int lastSourceSlot = -1;

    private ShiftBDragTransfer() {
    }

    public static void start(Slot slot) {
        active = true;
        lastSourceSlot = -1;
        if (slot != null) {
            lastSourceSlot = slot.index;
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
        lastSourceSlot = -1;
    }

    public static boolean transfer(Slot slot) {
        if (!active || slot == null || !slot.hasItem() || slot.index == lastSourceSlot) {
            return false;
        }
        if (!BackpackClickHandler.handleShiftBDeposit(slot.getItem(), slot.index)) {
            return false;
        }
        lastSourceSlot = slot.index;
        return true;
    }
}
