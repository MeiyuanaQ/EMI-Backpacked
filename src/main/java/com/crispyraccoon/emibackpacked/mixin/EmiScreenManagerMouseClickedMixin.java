package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackEmiIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackPlaceholderIngredient;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import com.crispyraccoon.emibackpacked.integration.ScreenSpaceAccess;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmiScreenManager.class)
public abstract class EmiScreenManagerMouseClickedMixin {
    @Shadow
    private static List<SidebarPanel> panels;

    /**
     * Route fixed-info headers to their own controls first. Backpack cells still return false so
     * NeoForge's press event reaches BackpackSidebarInteraction instead of being consumed by EMI.
     */
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private static void emibackpacked$handleBackpackClick(double mouseX, double mouseY, int button,
                                                            CallbackInfoReturnable<Boolean> cir) {
        for (SidebarPanel panel : panels) {
            if (!panel.isVisible()) {
                continue;
            }
            for (ScreenSpace space : panel.getSpaces()) {
                if (space != panel.space && BackpackSidebar.isBackpackType(space.getType())
                        && ((ScreenSpaceAccess) space).emibackpacked$getControls().mouseClicked(mouseX, mouseY, button)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        EmiStackInteraction hovered = EmiScreenManager.getHoveredStack((int) mouseX, (int) mouseY, false);
        if (hovered.getStack() instanceof BackpackEmiIngredient
                || hovered.getStack() instanceof BackpackPlaceholderIngredient) {
            cir.setReturnValue(false);
        }
    }
}
