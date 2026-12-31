package com.crispyraccoon.emibackpacked.backpack;

public final class BackpackSubpanelLayout {
    public static final int HEADER_HEIGHT = 18;
    private static final int ENTRY_SIZE = 18;
    private static final int FULL_CONTROLS_COLUMNS = 3;

    private BackpackSubpanelLayout() {
    }

    public static int headerHeight(boolean backpackSubpanel) {
        return backpackSubpanel ? HEADER_HEIGHT : 0;
    }

    public static int headerY(int gridY) {
        return gridY - HEADER_HEIGHT;
    }

    public static boolean hasFullControls(int columns) {
        return columns >= FULL_CONTROLS_COLUMNS;
    }

    public static int centeredButtonX(int gridX, int columns, int buttonWidth) {
        return gridX + (columns * ENTRY_SIZE - buttonWidth) / 2;
    }
}
