package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.backpack.BackpackClientCache;
import com.crispyraccoon.emibackpacked.integration.BackpackAwareRecipeHandler;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmiRecipeFiller.class)
public abstract class EmiRecipeFillerMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "getFirstValidHandler", at = @At("HEAD"), cancellable = true)
    private static void emibackpacked$preferBackpackAwareHandler(EmiRecipe recipe, AbstractContainerScreen<?> screen,
                                                                 CallbackInfoReturnable<EmiRecipeHandler<?>> cir) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !BackpackClientCache.isValid()) {
            return;
        }

        List<EmiRecipeHandler> handlers = (List) EmiRecipeFiller.getAllHandlers(screen);
        EmiRecipeHandler<?> delegate = null;
        for (EmiRecipeHandler<?> handler : handlers) {
            if (handler.supportsRecipe(recipe)) {
                delegate = handler;
                break;
            }
        }

        if (delegate instanceof StandardRecipeHandler<?> standard) {
            cir.setReturnValue(new BackpackAwareRecipeHandler(standard));
        }
    }
}
