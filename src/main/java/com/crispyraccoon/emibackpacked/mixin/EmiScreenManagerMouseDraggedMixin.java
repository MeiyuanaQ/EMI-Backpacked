package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackEmiIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackPlaceholderIngredient;
import com.crispyraccoon.emibackpacked.integration.SidebarPanelAccess;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmiScreenManager.class)
public abstract class EmiScreenManagerMouseDraggedMixin {
    /**
     * Never let EMI start its own drag/scroll-distribution logic on backpack-page stacks. The
     * backpack sidebar handles left/right drag itself through BackpackSidebarInteraction and
     * ScreenEvent.MouseDragged.Pre, so EMI must not set draggedStack from a backpack cell.
     */
    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private static void emibackpacked$disableBackpackEmiDrag(double mouseX, double mouseY, int button,
                                                             double deltaX, double deltaY,
                                                             CallbackInfoReturnable<Boolean> cir) {
        EmiStackInteraction hovered = EmiScreenManager.getHoveredStack((int) mouseX, (int) mouseY, false);
        if (hovered.getStack() instanceof BackpackEmiIngredient
                || hovered.getStack() instanceof BackpackPlaceholderIngredient) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "renderDraggedStack", at = @At(value = "FIELD", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;page:I"))
    private static int emibackpacked$getDraggedRenderPage(SidebarPanel panel, @Local(index = 6) ScreenSpace space) {
        return ((SidebarPanelAccess) panel).emibackpacked$getPage(space);
    }

    @Redirect(method = "mouseReleased", at = @At(value = "FIELD", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;page:I"))
    private static int emibackpacked$getReleasedPage(SidebarPanel panel, @Local(index = 9) ScreenSpace space) {
        return ((SidebarPanelAccess) panel).emibackpacked$getPage(space);
    }
}
