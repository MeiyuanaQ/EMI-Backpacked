package com.crispyraccoon.emibackpacked.integration;

import com.crispyraccoon.emibackpacked.backpack.BackpackSubpanelControls;

public interface ScreenSpaceAccess {
    int emibackpacked$getPage();

    void emibackpacked$setPage(int page);

    void emibackpacked$wrapPage();

    void emibackpacked$scroll(int delta);

    void emibackpacked$trackCurrentBackpack();

    BackpackSubpanelControls emibackpacked$getControls();
}
