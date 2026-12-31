package com.crispyraccoon.emibackpacked.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BackpackSubpanelLayoutTest {
    @Test
    void onlyBackpackSubpanelsReserveHeader() {
        assertEquals(18, BackpackSubpanelLayout.headerHeight(true));
        assertEquals(0, BackpackSubpanelLayout.headerHeight(false));
        assertEquals(82, BackpackSubpanelLayout.headerY(100));
    }

    @Test
    void threeColumnsAreRequiredForFullControls() {
        assertFalse(BackpackSubpanelLayout.hasFullControls(0));
        assertFalse(BackpackSubpanelLayout.hasFullControls(1));
        assertFalse(BackpackSubpanelLayout.hasFullControls(2));
        assertTrue(BackpackSubpanelLayout.hasFullControls(3));
        assertTrue(BackpackSubpanelLayout.hasFullControls(9));
    }

    @Test
    void narrowModeButtonStaysInsidePanel() {
        assertEquals(41, BackpackSubpanelLayout.centeredButtonX(40, 1, 16));
        assertEquals(50, BackpackSubpanelLayout.centeredButtonX(40, 2, 16));
    }
}
