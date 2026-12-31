package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.network.BackpackContentsPacket;
import com.crispyraccoon.emibackpacked.network.BackpackPagePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class BackpackClientCache {
    private static long version = -1L;
    private static List<BackpackPage> pages = List.of();
    private static List<ItemStack> allStacks = List.of();
    private static boolean valid = false;
    private static Runnable refreshHook = () -> {
    };

    private BackpackClientCache() {
    }

    public static void setRefreshHook(Runnable hook) {
        refreshHook = hook == null ? () -> {
        } : hook;
    }

    public static void apply(BackpackContentsPacket packet) {
        if (valid && packet.version() == version) {
            return;
        }

        List<BackpackPage> newPages = new ArrayList<>(packet.pages().size());
        List<ItemStack> newAllStacks = new ArrayList<>();
        for (BackpackPagePayload payload : packet.pages()) {
            BackpackPage page = new BackpackPage(payload.backpackIndex(), payload.columns(), payload.rows(), payload.slotIndices(), payload.stacks());
            newPages.add(page);
            for (ItemStack stack : page.stacks()) {
                if (!stack.isEmpty()) {
                    newAllStacks.add(stack.copy());
                }
            }
        }

        version = packet.version();
        pages = List.copyOf(newPages);
        allStacks = List.copyOf(newAllStacks);
        valid = true;
        refreshHook.run();
    }

    public static List<BackpackPage> getPages() {
        return valid ? pages : List.of();
    }

    public static List<ItemStack> getAllStacks() {
        return valid ? allStacks : List.of();
    }

    public static BackpackPage getPage(int backpackIndex) {
        if (!valid) {
            return null;
        }
        for (BackpackPage page : pages) {
            if (page.backpackIndex() == backpackIndex) {
                return page;
            }
        }
        return null;
    }

    public static ItemStack getStack(int backpackIndex, int slotIndex) {
        BackpackPage page = getPage(backpackIndex);
        return page == null ? ItemStack.EMPTY : page.getStack(slotIndex);
    }

    public static boolean hasContent() {
        return valid && !allStacks.isEmpty();
    }

    public static boolean isValid() {
        return valid;
    }

    public static long getVersion() {
        return valid ? version : -1L;
    }

    public static void invalidate() {
        valid = false;
        version = -1L;
        pages = List.of();
        allStacks = List.of();
    }
}
