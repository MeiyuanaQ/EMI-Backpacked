package com.crispyraccoon.emibackpacked.backpack;

import dev.emi.emi.EmiRenderHelper;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.runtime.EmiDrawContext;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

public class BackpackEmiIngredient implements EmiIngredient {
    private final EmiStack delegate;
    private final int backpackIndex;
    private final int slotIndex;

    public BackpackEmiIngredient(EmiStack delegate, int backpackIndex, int slotIndex) {
        this.delegate = delegate;
        this.backpackIndex = backpackIndex;
        this.slotIndex = slotIndex;
    }

    public int getBackpackIndex() {
        return backpackIndex;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public EmiStack getStack() {
        return delegate;
    }

    /**
     * Aggregate (aggregate-mode) cells merge several slots into one; they follow single-slot input
     * semantics but let the server collect from every matching slot. Default is false.
     */
    public boolean isAggregate() {
        return false;
    }

    @Override
    public List<EmiStack> getEmiStacks() {
        return delegate.getEmiStacks();
    }

    @Override
    public boolean isEmpty() {
        return delegate.isEmpty();
    }

    @Override
    public EmiIngredient copy() {
        return new BackpackEmiIngredient(delegate.copy(), backpackIndex, slotIndex);
    }

    @Override
    public long getAmount() {
        return delegate.getAmount();
    }

    @Override
    public EmiIngredient setAmount(long amount) {
        delegate.setAmount(amount);
        return this;
    }

    @Override
    public float getChance() {
        return delegate.getChance();
    }

    @Override
    public EmiIngredient setChance(float chance) {
        delegate.setChance(chance);
        return this;
    }

    @Override
    public void render(GuiGraphics draw, int x, int y, float delta, int flags) {
        // The sidebar batcher clears RENDER_AMOUNT for non-batchable ingredients; the backpack
        // page should still show stack counts, so draw the item icon (and any remainder) without
        // the delegate's raw count and render our own compact count below.
        delegate.render(draw, x, y, delta, flags & ~EmiIngredient.RENDER_AMOUNT);

        long amount = delegate.getAmount();
        if (!delegate.isEmpty() && amount > 1) {
            EmiRenderHelper.renderAmount(EmiDrawContext.wrap(draw), x, y, Component.literal(compactAmount(amount)));
        }
    }

    /**
     * Renders counts of at least 1000 as a compact "k" abbreviation (1000 -> "1k", 1500 -> "1.5k",
     * 12000 -> "12k") so long numbers never spill past the cell border or overlap neighbours.
     */
    private static String compactAmount(long amount) {
        if (amount < 1000) {
            return Long.toString(amount);
        }
        long thousands = amount / 1000;
        long tenths = amount % 1000 / 100;
        if (tenths == 0) {
            return thousands + "k";
        }
        return thousands + "." + tenths + "k";
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        return delegate.getTooltip();
    }
}
