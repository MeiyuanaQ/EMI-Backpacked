package com.crispyraccoon.emibackpacked.mixin;

import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import dev.emi.emi.screen.widget.SidebarButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SidebarButtonWidget.class)
public interface SidebarButtonWidgetAccessor {
    @Accessor("panel")
    SidebarPanel getPanel();
}
