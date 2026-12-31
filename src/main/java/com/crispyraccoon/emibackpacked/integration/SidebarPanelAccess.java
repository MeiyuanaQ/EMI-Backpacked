package com.crispyraccoon.emibackpacked.integration;

import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;

public interface SidebarPanelAccess {
    int emibackpacked$getPage(ScreenSpace space);

    int emibackpacked$getPageStartIndex(ScreenSpace space);
}
