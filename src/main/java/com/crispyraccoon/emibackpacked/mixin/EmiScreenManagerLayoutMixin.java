package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import com.crispyraccoon.emibackpacked.backpack.BackpackSubpanelLayout;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.config.SidebarSubpanels;
import dev.emi.emi.screen.EmiScreenManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EmiScreenManager.class)
public abstract class EmiScreenManagerLayoutMixin {
    @ModifyVariable(method = "createScreenSpace", at = @At(value = "INVOKE",
            target = "Ldev/emi/emi/config/SidebarSubpanels$Subpanel;rows()I", ordinal = 0), index = 13)
    private static int emibackpacked$reserveSubpanelHeaderHeight(int height,
                                                                 @Local SidebarSubpanels.Subpanel subpanel) {
        return height + BackpackSubpanelLayout.headerHeight(BackpackSidebar.isBackpackType(subpanel.type));
    }

    @ModifyVariable(method = "createScreenSpace", at = @At(value = "INVOKE",
            target = "Ldev/emi/emi/config/SidebarSubpanels$Subpanel;rows()I", ordinal = 2), index = 35)
    private static int emibackpacked$offsetSubpanelGrid(int gridY,
                                                        @Local SidebarSubpanels.Subpanel subpanel) {
        return gridY + BackpackSubpanelLayout.headerHeight(BackpackSidebar.isBackpackType(subpanel.type));
    }
}
