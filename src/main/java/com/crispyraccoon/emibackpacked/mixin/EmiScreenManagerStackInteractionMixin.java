package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackEmiIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackPlaceholderIngredient;
import com.crispyraccoon.emibackpacked.integration.ScreenSpaceAccess;
import com.crispyraccoon.emibackpacked.integration.SidebarPanelAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.input.EmiBind;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import java.util.function.Function;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmiScreenManager.class)
public abstract class EmiScreenManagerStackInteractionMixin {
    /**
     * The backpack sidebar page owns left/right clicks. Returning false here prevents EMI's
     * "view recipes" / "view uses" binds (and other stack interactions) from firing on that page.
     */
    @Inject(method = "stackInteraction", at = @At("HEAD"), cancellable = true)
    private static void emibackpacked$disableBackpackRecipeInteractions(EmiStackInteraction stack,
                                                                        Function<EmiBind, Boolean> function,
                                                                        CallbackInfoReturnable<Boolean> cir) {
        if (stack.getStack() instanceof BackpackEmiIngredient
                || stack.getStack() instanceof BackpackPlaceholderIngredient) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;scroll(I)V"))
    private static void emibackpacked$routeSubpanelScroll(SidebarPanel panel, int delta, Operation<Void> original,
                                                          @Local(index = 9) int mouseX,
                                                          @Local(index = 10) int mouseY) {
        ScreenSpace hoveredSpace = null;
        for (ScreenSpace space : panel.getSpaces()) {
            if (space.contains(mouseX, mouseY)) {
                hoveredSpace = space;
                break;
            }
        }
        if (hoveredSpace != null && hoveredSpace != panel.space) {
            ((ScreenSpaceAccess) hoveredSpace).emibackpacked$scroll(delta);
        } else {
            original.call(panel, delta);
        }
    }

    @Redirect(method = "getHoveredStack(IIZZ)Ldev/emi/emi/api/stack/EmiStackInteraction;", at = @At(value = "FIELD", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;space:Ldev/emi/emi/screen/EmiScreenManager$ScreenSpace;"))
    private static ScreenSpace emibackpacked$applyPageToHoveredSpace(SidebarPanel panel,
                                                                     @Local(index = 8) ScreenSpace space) {
        return space;
    }

    @Redirect(method = "getHoveredStack(IIZZ)Ldev/emi/emi/api/stack/EmiStackInteraction;", at = @At(value = "FIELD", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;page:I"))
    private static int emibackpacked$getHoveredPage(SidebarPanel panel, @Local(index = 8) ScreenSpace space) {
        return ((SidebarPanelAccess) panel).emibackpacked$getPage(space);
    }
}
