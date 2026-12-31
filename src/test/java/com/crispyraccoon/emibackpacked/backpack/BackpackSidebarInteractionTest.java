package com.crispyraccoon.emibackpacked.backpack;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BackpackSidebarInteractionTest {
    @Test
    void plainWheelLeavesNonEmptyCellToEmiPagination() {
        assertFalse(BackpackScrollInput.shouldMoveItem(false, true, false));
    }

    @Test
    void shiftWheelHandlesNonEmptyCell() {
        assertTrue(BackpackScrollInput.shouldMoveItem(true, true, false));
    }

    @Test
    void shiftWheelLeavesEmptyOrMissingCellToEmiPagination() {
        assertFalse(BackpackScrollInput.shouldMoveItem(true, true, true));
        assertFalse(BackpackScrollInput.shouldMoveItem(true, false, true));
    }
}
