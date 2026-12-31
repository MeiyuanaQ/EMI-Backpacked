package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarPagination.BackpackSize;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarPagination.PageSlice;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.registry.EmiStackList;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.search.EmiSearch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

public final class BackpackSidebar {
    public enum Mode {
        SLOT,
        AGGREGATE
    }

    private static final int EMI_ENTRY_SIZE = 18;

    private static Mode mode = Mode.SLOT;
    private static int currentBackpackIndex = -1;

    private static int sidebarAreaX;
    private static int sidebarAreaY;
    private static int sidebarAreaWidth;
    private static int sidebarAreaHeight;
    private static boolean sidebarAreaValid;

    private static long cachedAggregatedVersion = -1L;
    private static List<EmiIngredient> cachedAggregatedStacks = List.of();
    private static long cachedFilteredVersion = -1L;
    private static String cachedFilteredQuery = "";
    private static List<EmiIngredient> cachedFilteredStacks = List.of();

    private BackpackSidebar() {
    }

    public static boolean isBackpackType(SidebarType type) {
        return type == SidebarType.EMPTY;
    }

    public static Mode getMode() {
        return mode;
    }

    public static void toggleMode() {
        mode = mode == Mode.SLOT ? Mode.AGGREGATE : Mode.SLOT;
    }

    public static void toggleModeAndRepopulate() {
        toggleMode();
        EmiScreenManager.repopulatePanels(SidebarType.EMPTY);
    }

    public static String getModeTranslationKey() {
        return mode == Mode.SLOT
                ? "emibackpacked.sidebar.mode.slot"
                : "emibackpacked.sidebar.mode.aggregate";
    }

    public static boolean hasContent() {
        return BackpackClientCache.hasContent();
    }

    public static void setSidebarArea(int tx, int ty, int tw, int th) {
        sidebarAreaX = tx;
        sidebarAreaY = ty;
        sidebarAreaWidth = tw;
        sidebarAreaHeight = th;
        sidebarAreaValid = tw > 0 && th > 0;
    }

    public static void clearSidebarArea() {
        sidebarAreaValid = false;
    }

    public static boolean isInSidebarArea(int mouseX, int mouseY) {
        return sidebarAreaValid
                && mouseX >= sidebarAreaX
                && mouseX < sidebarAreaX + sidebarAreaWidth * EMI_ENTRY_SIZE
                && mouseY >= sidebarAreaY
                && mouseY < sidebarAreaY + sidebarAreaHeight * EMI_ENTRY_SIZE;
    }

    public static boolean isSearchActive() {
        try {
            return !EmiScreenManager.isDisabled() && !EmiApi.getSearchText().isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Whether the sidebar currently shows the aggregated single-slot view: either aggregate mode is
     * selected, or an EMI search query is active (which overrides both modes). Gates aggregate-only
     * gestures such as the carried-return on empty grid space.
     */
    public static boolean isAggregateView() {
        return mode == Mode.AGGREGATE || isSearchActive();
    }

    public static void setCurrentBackpackIndex(int page, int pageSize) {
        if (mode != Mode.SLOT || isSearchActive()) {
            return;
        }
        List<BackpackPage> pages = BackpackClientCache.getPages();
        currentBackpackIndex = BackpackSidebarPagination.resolveBackpackIndex(backpackSizes(pages), page, pageSize);
    }

    public static void selectBackpack(int backpackIndex) {
        if (mode != Mode.SLOT || isSearchActive()) {
            return;
        }
        for (BackpackPage page : BackpackClientCache.getPages()) {
            if (page.backpackIndex() == backpackIndex) {
                currentBackpackIndex = backpackIndex;
                return;
            }
        }
    }

    public static int getCurrentBackpackIndex() {
        List<BackpackPage> pages = BackpackClientCache.getPages();
        for (BackpackPage page : pages) {
            if (page.backpackIndex() == currentBackpackIndex) {
                return currentBackpackIndex;
            }
        }
        return pages.isEmpty() ? -1 : pages.get(0).backpackIndex();
    }

    public static BackpackPage getPage(int pageIndex) {
        List<BackpackPage> pages = BackpackClientCache.getPages();
        return pageIndex >= 0 && pageIndex < pages.size() ? pages.get(pageIndex) : null;
    }

    public static List<EmiIngredient> getStacks() {
        return getStacks(-1);
    }

    public static List<EmiIngredient> getStacks(int pageSize) {
        return mode == Mode.SLOT ? getSlotStacks(pageSize) : getAggregatedStacks();
    }

    /**
     * Aggregated view shared by aggregate mode and search mode: distinct stacks across every
     * equipped backpack are merged by {@code ItemStack.isSameItemSameComponents} (matching the
     * server-side aggregate scan), ordered by EMI's item-index position, and represented by
     * aggregate cells that carry the combined count. Results are cached per snapshot version.
     */
    public static List<EmiIngredient> getAggregatedStacks() {
        long version = BackpackClientCache.getVersion();
        if (version == cachedAggregatedVersion) {
            return cachedAggregatedStacks;
        }

        List<BackpackPage> pages = BackpackClientCache.getPages();
        Map<BackpackStackKey, AggregateGroup> groups = new LinkedHashMap<>();

        for (BackpackPage page : pages) {
            List<Integer> slotIndices = page.slotIndices();
            for (int i = 0; i < slotIndices.size(); i++) {
                int slot = slotIndices.get(i);
                ItemStack stack = page.stacks().get(i);
                if (stack.isEmpty()) {
                    continue;
                }

                BackpackStackKey key = new BackpackStackKey(stack);
                AggregateGroup group = groups.get(key);
                if (group == null) {
                    group = new AggregateGroup(stack.copyWithCount(1), page.backpackIndex(), slot);
                    groups.put(key, group);
                }
                group.amount += stack.getCount();
            }
        }

        List<EmiIngredient> result = new ArrayList<>(groups.size());
        for (AggregateGroup group : groups.values()) {
            result.add(new BackpackAggregateIngredient(
                    EmiStack.of(group.representative, group.amount),
                    group.backpackIndex,
                    group.slotIndex));
        }
        result.sort(Comparator.comparingInt(BackpackSidebar::indexPosition));

        cachedAggregatedVersion = version;
        cachedAggregatedStacks = List.copyOf(result);
        return cachedAggregatedStacks;
    }

    /**
     * Applies the current EMI search query to {@link #getAggregatedStacks()}. The source is already
     * sorted by EMI item-index and merged across slots/backpacks, so filtering preserves the
     * requested index order and combined counts. Results are cached per cache-version + query.
     */
    public static List<EmiIngredient> getFilteredSearchStacks(String query) {
        if (query.isEmpty() || EmiSearch.compiledQuery == null || EmiSearch.compiledQuery.isEmpty()) {
            return List.of();
        }

        long version = BackpackClientCache.getVersion();
        if (version == cachedFilteredVersion && query.equals(cachedFilteredQuery)) {
            return cachedFilteredStacks;
        }

        List<EmiIngredient> source = getAggregatedStacks();
        List<EmiIngredient> result = new ArrayList<>();
        for (EmiIngredient ingredient : source) {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            if (stacks.size() == 1) {
                try {
                    if (EmiSearch.compiledQuery.test(stacks.get(0))) {
                        result.add(ingredient);
                    }
                } catch (Throwable ignored) {
                    // Keep behavior consistent with EmiSearch.SearchWorker, which skips ingredients
                    // that throw while being tested.
                }
            }
        }

        cachedFilteredVersion = version;
        cachedFilteredQuery = query;
        cachedFilteredStacks = List.copyOf(result);
        return cachedFilteredStacks;
    }

    private static List<EmiIngredient> getSlotStacks(int pageSize) {
        List<BackpackPage> pages = BackpackClientCache.getPages();
        if (pages.isEmpty()) {
            return List.of();
        }

        List<EmiIngredient> result = new ArrayList<>();
        if (pageSize <= 0) {
            for (BackpackPage page : pages) {
                for (int slot = 0; slot < page.maxSlots(); slot++) {
                    result.add(cell(page, slot, page.slotIndices().size(), page.maxSlots()));
                }
            }
            return List.copyOf(result);
        }

        Map<Integer, BackpackPage> pagesByIndex = new LinkedHashMap<>();
        for (BackpackPage page : pages) {
            pagesByIndex.put(page.backpackIndex(), page);
        }
        for (PageSlice slice : BackpackSidebarPagination.paginate(backpackSizes(pages), pageSize)) {
            BackpackPage page = pagesByIndex.get(slice.backpackIndex());
            int unlocked = page.slotIndices().size();
            int maxSlots = page.maxSlots();
            for (int slot = slice.startSlot(); slot < slice.startSlot() + slice.slotCount(); slot++) {
                result.add(cell(page, slot, unlocked, maxSlots));
            }
            for (int filler = slice.slotCount(); filler < pageSize; filler++) {
                result.add(outOfRange(unlocked, maxSlots));
            }
        }
        return List.copyOf(result);
    }

    private static List<BackpackSize> backpackSizes(List<BackpackPage> pages) {
        List<BackpackSize> sizes = new ArrayList<>(pages.size());
        for (BackpackPage page : pages) {
            sizes.add(new BackpackSize(page.backpackIndex(), page.maxSlots()));
        }
        return sizes;
    }

    private static EmiIngredient cell(BackpackPage page, int slot, int unlocked, int maxSlots) {
        if (page.isUnlocked(slot)) {
            ItemStack stack = page.getStack(slot);
            EmiStack emiStack = stack.isEmpty() ? EmiStack.EMPTY : EmiStack.of(stack);
            return new BackpackEmiIngredient(emiStack, page.backpackIndex(), slot);
        }
        return new BackpackPlaceholderIngredient(BackpackPlaceholderIngredient.Kind.LOCKED, unlocked, maxSlots);
    }

    private static EmiIngredient outOfRange(int unlocked, int maxSlots) {
        return new BackpackPlaceholderIngredient(BackpackPlaceholderIngredient.Kind.OUT_OF_RANGE, unlocked, maxSlots);
    }

    private static int indexPosition(EmiIngredient ingredient) {
        try {
            return EmiStackList.getIndex(ingredient);
        } catch (Throwable t) {
            return Integer.MAX_VALUE;
        }
    }

    private static final class BackpackStackKey {
        private final ItemStack stack;

        private BackpackStackKey(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof BackpackStackKey other)) {
                return false;
            }
            return ItemStack.isSameItemSameComponents(stack, other.stack);
        }

        @Override
        public int hashCode() {
            int result = stack.getItem().hashCode();
            result = 31 * result + stack.getComponentsPatch().hashCode();
            return result;
        }
    }

    private static final class AggregateGroup {
        private final ItemStack representative;
        private final int backpackIndex;
        private final int slotIndex;
        private long amount;

        private AggregateGroup(ItemStack representative, int backpackIndex, int slotIndex) {
            this.representative = representative;
            this.backpackIndex = backpackIndex;
            this.slotIndex = slotIndex;
        }
    }
}
