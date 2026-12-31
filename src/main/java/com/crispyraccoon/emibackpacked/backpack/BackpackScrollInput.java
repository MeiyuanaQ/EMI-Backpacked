package com.crispyraccoon.emibackpacked.backpack;

public final class BackpackScrollInput {
    private BackpackScrollInput() {
    }

    public static boolean shouldMoveItem(boolean shift, boolean ingredientPresent, boolean ingredientEmpty) {
        return shift && ingredientPresent && !ingredientEmpty;
    }
}
