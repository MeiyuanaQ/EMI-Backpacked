package com.crispyraccoon.emibackpacked.integration;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public class EmiBackpackedPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        // Backpack inventory is merged through EmiPlayerInventoryMixin. Recipe filling is
        // prioritized through EmiRecipeFillerMixin, so no registry-side handler is required.
    }
}
