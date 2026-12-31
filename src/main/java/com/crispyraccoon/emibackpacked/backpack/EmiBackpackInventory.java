package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

public final class EmiBackpackInventory {
    private static long cachedVersion = -1L;
    private static List<EmiStack> cachedMerged = List.of();

    private EmiBackpackInventory() {
    }

    public static void appendTo(EmiPlayerInventory target, List<ItemStack> backpackStacks) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }
        for (EmiStack stack : mergedStacks(backpackStacks)) {
            target.inventory.merge(stack, stack, (a, b) -> {
                a.setAmount(a.getAmount() + b.getAmount());
                return a;
            });
        }
    }

    /**
     * Merges backpack stacks into a distinct, count-summed list once per snapshot version. The
     * result is cached because {@link #appendTo} runs inside EmiPlayerInventory's constructor,
     * which EMI rebuilds on the render thread roughly every 400ms; re-doing EmiStack.of plus the
     * comparison merge there would be needless allocation.
     */
    private static List<EmiStack> mergedStacks(List<ItemStack> backpackStacks) {
        long version = BackpackClientCache.getVersion();
        if (version == cachedVersion) {
            return cachedMerged;
        }

        Map<EmiStack, EmiStack> merged = new LinkedHashMap<>();
        for (ItemStack itemStack : backpackStacks) {
            if (itemStack.isEmpty()) {
                continue;
            }
            EmiStack stack = EmiStack.of(itemStack).comparison(Comparison.DEFAULT_COMPARISON);
            EmiStack existing = merged.get(stack);
            if (existing == null) {
                merged.put(stack, stack);
            } else {
                existing.setAmount(existing.getAmount() + stack.getAmount());
            }
        }

        cachedVersion = version;
        cachedMerged = List.copyOf(new ArrayList<>(merged.values()));
        return cachedMerged;
    }
}
