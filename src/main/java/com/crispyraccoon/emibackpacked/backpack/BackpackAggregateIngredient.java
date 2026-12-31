package com.crispyraccoon.emibackpacked.backpack;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

/**
 * An aggregate-mode backpack cell that merges identical stacks from several slots. The delegate
 * carries the combined amount so the inherited renderer shows the total count, while the primary
 * slot is used for deposit gestures and the server scans every matching slot for aggregate actions.
 */
public final class BackpackAggregateIngredient extends BackpackEmiIngredient {
    public BackpackAggregateIngredient(EmiStack delegate, int backpackIndex, int slotIndex) {
        super(delegate, backpackIndex, slotIndex);
    }

    @Override
    public boolean isAggregate() {
        return true;
    }

    @Override
    public EmiIngredient copy() {
        return new BackpackAggregateIngredient(getStack().copy(), getBackpackIndex(), getSlotIndex());
    }
}
