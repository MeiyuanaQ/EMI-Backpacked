package com.crispyraccoon.emibackpacked.backpack;

import java.util.ArrayList;
import java.util.List;

public final class BackpackSidebarPagination {
    private BackpackSidebarPagination() {
    }

    public static List<PageSlice> paginate(List<BackpackSize> backpacks, int pageSize) {
        if (pageSize <= 0) {
            return List.of();
        }

        List<PageSlice> result = new ArrayList<>();
        for (BackpackSize backpack : backpacks) {
            for (int start = 0; start < backpack.maxSlots(); start += pageSize) {
                int slotCount = Math.min(pageSize, backpack.maxSlots() - start);
                result.add(new PageSlice(backpack.backpackIndex(), start, slotCount, result.size()));
            }
        }
        return List.copyOf(result);
    }

    public static int resolveBackpackIndex(List<BackpackSize> backpacks, int logicalPage, int pageSize) {
        if (logicalPage < 0) {
            return -1;
        }
        List<PageSlice> pages = paginate(backpacks, pageSize);
        return logicalPage < pages.size() ? pages.get(logicalPage).backpackIndex() : -1;
    }

    public static int pageCount(int stackCount, int pageSize) {
        if (stackCount <= 0 || pageSize <= 0) {
            return 0;
        }
        return (stackCount - 1) / pageSize + 1;
    }

    public static int wrapPage(int page, int totalPages) {
        if (totalPages <= 0) {
            return 0;
        }
        return Math.floorMod(page, totalPages);
    }

    public record BackpackSize(int backpackIndex, int maxSlots) {
    }

    public record PageSlice(int backpackIndex, int startSlot, int slotCount, int logicalPageIndex) {
    }
}
