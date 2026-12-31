package com.crispyraccoon.emibackpacked.backpack;

/**
 * Pure integer math for server-side backpack transfer amounts. Keeping these calculations free of
 * Minecraft registries makes them unit-testable without booting the game.
 */
public final class BackpackTransferAmounts {
    private BackpackTransferAmounts() {
    }

    public static int pickupAmount(int count, int maxStackSize, boolean rightClick) {
        if (count <= 0) {
            return 0;
        }
        int capped = Math.min(count, maxStackSize);
        int amount = rightClick ? capped / 2 + capped % 2 : capped;
        return Math.max(1, amount);
    }

    public static int quickMoveAmount(int count, int maxStackSize) {
        if (count <= 0) {
            return 0;
        }
        return Math.max(1, Math.min(count, maxStackSize));
    }

    public static int throwAmount(int count, int maxStackSize, boolean ctrl) {
        if (count <= 0) {
            return 0;
        }
        return ctrl ? Math.min(count, maxStackSize) : 1;
    }

    public static int pickupAllSpace(int count, int carriedCount, int maxStackSize) {
        if (count <= 0 || carriedCount >= maxStackSize) {
            return 0;
        }
        return Math.min(count, maxStackSize - carriedCount);
    }

    public static int swapToHotbarAmount(int count, int maxStackSize) {
        if (count <= 0) {
            return 0;
        }
        return Math.max(1, Math.min(count, maxStackSize));
    }
}
