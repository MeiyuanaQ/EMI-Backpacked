package com.crispyraccoon.emibackpacked.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarPagination.BackpackSize;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarPagination.PageSlice;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BackpackSidebarPaginationTest {
    @Test
    void backpackSmallerThanPageOccupiesOnePaddedPage() {
        List<PageSlice> pages = BackpackSidebarPagination.paginate(List.of(new BackpackSize(2, 45)), 60);

        assertEquals(List.of(new PageSlice(2, 0, 45, 0)), pages);
        assertEquals(15, 60 - pages.get(0).slotCount());
    }

    @Test
    void largeAndFollowingBackpacksStartAtIndependentPageBoundaries() {
        List<BackpackSize> backpacks = List.of(new BackpackSize(3, 90), new BackpackSize(7, 45));

        List<PageSlice> pages = BackpackSidebarPagination.paginate(backpacks, 60);

        assertEquals(List.of(
                new PageSlice(3, 0, 60, 0),
                new PageSlice(3, 60, 30, 1),
                new PageSlice(7, 0, 45, 2)), pages);
        assertEquals(30, 60 - pages.get(1).slotCount());
        assertEquals(3, BackpackSidebarPagination.resolveBackpackIndex(backpacks, 0, 60));
        assertEquals(3, BackpackSidebarPagination.resolveBackpackIndex(backpacks, 1, 60));
        assertEquals(7, BackpackSidebarPagination.resolveBackpackIndex(backpacks, 2, 60));
    }

    @Test
    void smallBackpacksNeverShareAPage() {
        List<PageSlice> pages = BackpackSidebarPagination.paginate(
                List.of(new BackpackSize(0, 18), new BackpackSize(1, 18)), 60);

        assertEquals(List.of(
                new PageSlice(0, 0, 18, 0),
                new PageSlice(1, 0, 18, 1)), pages);
        assertEquals(42, 60 - pages.get(0).slotCount());
        assertEquals(42, 60 - pages.get(1).slotCount());
    }

    @Test
    void exactPageDoesNotCreateAnEmptyFollowingPage() {
        assertEquals(List.of(new PageSlice(4, 0, 60, 0)),
                BackpackSidebarPagination.paginate(List.of(new BackpackSize(4, 60)), 60));
    }

    @Test
    void changingPageSizePreservesEverySlotExactlyOnce() {
        List<BackpackSize> backpacks = List.of(new BackpackSize(4, 90));
        assertCompleteCoverage(backpacks, 60);
        assertCompleteCoverage(backpacks, 24);
    }

    @Test
    void arbitrarySizesPreserveBackpackAndSlotOrder() {
        List<BackpackSize> backpacks = List.of(
                new BackpackSize(2, 1),
                new BackpackSize(5, 17),
                new BackpackSize(8, 121));
        for (int pageSize : new int[]{1, 7, 24, 60, 128}) {
            assertCompleteCoverage(backpacks, pageSize);
        }
    }

    @Test
    void emptyAndInvalidInputsReturnNoPages() {
        assertEquals(List.of(), BackpackSidebarPagination.paginate(List.of(), 60));
        assertEquals(List.of(), BackpackSidebarPagination.paginate(List.of(new BackpackSize(0, 45)), 0));
        assertEquals(List.of(), BackpackSidebarPagination.paginate(List.of(new BackpackSize(0, 45)), -1));
        assertEquals(List.of(), BackpackSidebarPagination.paginate(
                List.of(new BackpackSize(0, 0), new BackpackSize(1, -4)), 60));
        assertEquals(-1, BackpackSidebarPagination.resolveBackpackIndex(List.of(new BackpackSize(0, 45)), -1, 60));
        assertEquals(-1, BackpackSidebarPagination.resolveBackpackIndex(List.of(new BackpackSize(0, 45)), 1, 60));
        assertEquals(-1, BackpackSidebarPagination.resolveBackpackIndex(List.of(new BackpackSize(0, 45)), 0, 0));
    }

    @Test
    void pageCountHandlesEmptyAndPartialPages() {
        assertEquals(0, BackpackSidebarPagination.pageCount(0, 60));
        assertEquals(0, BackpackSidebarPagination.pageCount(60, 0));
        assertEquals(0, BackpackSidebarPagination.pageCount(60, -1));
        assertEquals(1, BackpackSidebarPagination.pageCount(1, 60));
        assertEquals(1, BackpackSidebarPagination.pageCount(60, 60));
        assertEquals(2, BackpackSidebarPagination.pageCount(61, 60));
    }

    @Test
    void pagesWrapInBothDirectionsAndEmptyViewsUsePageZero() {
        assertEquals(0, BackpackSidebarPagination.wrapPage(3, 3));
        assertEquals(2, BackpackSidebarPagination.wrapPage(-1, 3));
        assertEquals(1, BackpackSidebarPagination.wrapPage(4, 3));
        assertEquals(0, BackpackSidebarPagination.wrapPage(4, 0));
        assertEquals(0, BackpackSidebarPagination.wrapPage(-1, 0));
    }

    private static void assertCompleteCoverage(List<BackpackSize> backpacks, int pageSize) {
        List<String> expected = new ArrayList<>();
        for (BackpackSize backpack : backpacks) {
            for (int slot = 0; slot < backpack.maxSlots(); slot++) {
                expected.add(backpack.backpackIndex() + ":" + slot);
            }
        }

        List<String> actual = new ArrayList<>();
        List<PageSlice> pages = BackpackSidebarPagination.paginate(backpacks, pageSize);
        for (int page = 0; page < pages.size(); page++) {
            PageSlice slice = pages.get(page);
            assertEquals(page, slice.logicalPageIndex());
            assertEquals(slice.backpackIndex(),
                    BackpackSidebarPagination.resolveBackpackIndex(backpacks, page, pageSize));
            for (int slot = slice.startSlot(); slot < slice.startSlot() + slice.slotCount(); slot++) {
                actual.add(slice.backpackIndex() + ":" + slot);
            }
        }
        assertEquals(expected, actual);
    }
}
