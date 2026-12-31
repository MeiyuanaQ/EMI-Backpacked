package com.crispyraccoon.emibackpacked.backpack;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A non-interactive sidebar cell that marks the boundary of a backpack page. Locked slots and
 * cells beyond the backpack capacity render visually distinct from real slots and consume every
 * click, so a carried stack can never be dropped by clicking outside the valid slot range.
 */
public final class BackpackPlaceholderIngredient implements EmiIngredient {
    public enum Kind {
        LOCKED,
        OUT_OF_RANGE
    }

    private static final ResourceLocation LOCK_SPRITE =
            ResourceLocation.fromNamespaceAndPath("backpacked", "backpack/lock");
    private static final int LOCK_SIZE = 12;
    private static final int CELL = 18;

    private final Kind kind;
    private final int unlocked;
    private final int total;

    public BackpackPlaceholderIngredient(Kind kind, int unlocked, int total) {
        this.kind = kind;
        this.unlocked = unlocked;
        this.total = total;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public List<EmiStack> getEmiStacks() {
        return List.of();
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public EmiIngredient copy() {
        return this;
    }

    @Override
    public long getAmount() {
        return 0;
    }

    @Override
    public EmiIngredient setAmount(long amount) {
        return this;
    }

    @Override
    public float getChance() {
        return 1.0F;
    }

    @Override
    public EmiIngredient setChance(float chance) {
        return this;
    }

    @Override
    public void render(GuiGraphics draw, int x, int y, float delta, int flags) {
        if (kind == Kind.LOCKED) {
            int ix = x + (CELL - 2 - LOCK_SIZE) / 2;
            int iy = y + (CELL - 2 - LOCK_SIZE) / 2;
            draw.blitSprite(LOCK_SPRITE, ix, iy, LOCK_SIZE, LOCK_SIZE);
        }
        // OUT_OF_RANGE renders nothing: it is an invisible, click-inert filler used only to complete
        // each backpack's final logical page without drawing blank slots.
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        if (kind != Kind.LOCKED) {
            return List.of();
        }
        Component text = Component.translatable("emibackpacked.sidebar.slot.locked", unlocked, total);
        return List.of(ClientTooltipComponent.create(text.getVisualOrderText()));
    }
}
