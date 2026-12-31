package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import dev.emi.emi.screen.widget.SidebarButtonWidget;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SidebarButtonWidget.class)
public abstract class SidebarButtonWidgetMixin {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$toggleBackpackMode(CallbackInfo ci) {
        SidebarPanel panel = ((SidebarButtonWidgetAccessor) this).getPanel();
        if (panel.getType() == SidebarType.EMPTY && !Screen.hasShiftDown()) {
            BackpackSidebar.toggleModeAndRepopulate();
            if (panel.space != null) {
                BackpackSidebar.setCurrentBackpackIndex(panel.page, panel.space.pageSize);
            }
            ci.cancel();
        }
    }
}
