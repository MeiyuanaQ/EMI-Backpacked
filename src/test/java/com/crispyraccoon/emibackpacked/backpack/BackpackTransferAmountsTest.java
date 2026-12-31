package com.crispyraccoon.emibackpacked.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BackpackTransferAmountsTest {
    @Test
    void pickupAmountLeftUsesWholeStack() {
        assertEquals(64, BackpackTransferAmounts.pickupAmount(64, 64, false));
    }

    @Test
    void pickupAmountRightUsesHalf() {
        assertEquals(32, BackpackTransferAmounts.pickupAmount(64, 64, true));
    }

    @Test
    void pickupAmountClampsToMaxStackSize() {
        assertEquals(64, BackpackTransferAmounts.pickupAmount(100, 64, false));
        assertEquals(32, BackpackTransferAmounts.pickupAmount(100, 64, true));
    }

    @Test
    void pickupAmountZeroIsEmpty() {
        assertEquals(0, BackpackTransferAmounts.pickupAmount(0, 64, false));
        assertEquals(0, BackpackTransferAmounts.pickupAmount(0, 64, true));
    }

    @Test
    void quickMoveAmountClampsToMaxStackSize() {
        assertEquals(64, BackpackTransferAmounts.quickMoveAmount(100, 64));
        assertEquals(5, BackpackTransferAmounts.quickMoveAmount(5, 64));
        assertEquals(0, BackpackTransferAmounts.quickMoveAmount(0, 64));
    }

    @Test
    void throwAmountDropsOneOrOneMaxStack() {
        assertEquals(1, BackpackTransferAmounts.throwAmount(100, 64, false));
        assertEquals(64, BackpackTransferAmounts.throwAmount(100, 64, true));
        assertEquals(0, BackpackTransferAmounts.throwAmount(0, 64, true));
    }

    @Test
    void pickupAllSpaceRespectsCursorCapacity() {
        assertEquals(64, BackpackTransferAmounts.pickupAllSpace(100, 0, 64));
        assertEquals(32, BackpackTransferAmounts.pickupAllSpace(100, 32, 64));
        assertEquals(0, BackpackTransferAmounts.pickupAllSpace(100, 64, 64));
        assertEquals(0, BackpackTransferAmounts.pickupAllSpace(0, 0, 64));
    }

    @Test
    void swapToHotbarClampsOversizedStack() {
        assertEquals(64, BackpackTransferAmounts.swapToHotbarAmount(100, 64));
        assertEquals(16, BackpackTransferAmounts.swapToHotbarAmount(16, 64));
        assertEquals(1, BackpackTransferAmounts.swapToHotbarAmount(1, 64));
        assertEquals(0, BackpackTransferAmounts.swapToHotbarAmount(0, 64));
    }
}
