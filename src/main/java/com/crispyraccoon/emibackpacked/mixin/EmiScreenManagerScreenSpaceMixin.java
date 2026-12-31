package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import com.crispyraccoon.emibackpacked.backpack.BackpackSidebarPagination;
import com.crispyraccoon.emibackpacked.backpack.BackpackSubpanelControls;
import com.crispyraccoon.emibackpacked.integration.ScreenSpaceAccess;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.StackBatcher;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager$ScreenSpace")
public abstract class EmiScreenManagerScreenSpaceMixin implements ScreenSpaceAccess {
    @Shadow
    @Final
    public int pageSize;

    @Shadow
    @Final
    public StackBatcher batcher;

    @Shadow
    public abstract List<? extends EmiIngredient> getStacks();

    @Unique
    private int emibackpacked$page;

    @Unique
    private BackpackSubpanelControls emibackpacked$controls;

    @Inject(method = "getStacks", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$paginateBackpacks(CallbackInfoReturnable<List<? extends EmiIngredient>> cir) {
        ScreenSpace space = (ScreenSpace) (Object) this;
        if (space.getType() == SidebarType.EMPTY) {
            if (!EmiScreenManager.search.getValue().isEmpty()) {
                cir.setReturnValue(BackpackSidebar.getFilteredSearchStacks(EmiScreenManager.search.getValue()));
            } else {
                cir.setReturnValue(BackpackSidebar.getStacks(space.pageSize));
            }
        }
    }

    @Override
    public int emibackpacked$getPage() {
        return this.emibackpacked$page;
    }

    @Override
    public void emibackpacked$setPage(int page) {
        this.emibackpacked$page = page;
    }

    @Override
    public void emibackpacked$wrapPage() {
        int wrappedPage = BackpackSidebarPagination.wrapPage(this.emibackpacked$page,
                BackpackSidebarPagination.pageCount(this.getStacks().size(), this.pageSize));
        if (wrappedPage != this.emibackpacked$page) {
            this.emibackpacked$page = wrappedPage;
            this.batcher.repopulate();
        }
    }

    @Override
    public void emibackpacked$scroll(int delta) {
        if (this.pageSize <= 0) {
            return;
        }
        int previousPage = this.emibackpacked$page;
        this.emibackpacked$page = BackpackSidebarPagination.wrapPage(previousPage + delta,
                BackpackSidebarPagination.pageCount(this.getStacks().size(), this.pageSize));
        if (this.emibackpacked$page != previousPage) {
            this.batcher.repopulate();
        }
        emibackpacked$trackCurrentBackpack();
    }

    @Override
    public void emibackpacked$trackCurrentBackpack() {
        ScreenSpace space = (ScreenSpace) (Object) this;
        if (space.getType() == SidebarType.EMPTY) {
            BackpackSidebar.setCurrentBackpackIndex(this.emibackpacked$page, this.pageSize);
        }
    }

    @Override
    public BackpackSubpanelControls emibackpacked$getControls() {
        if (this.emibackpacked$controls == null) {
            this.emibackpacked$controls = new BackpackSubpanelControls((ScreenSpace) (Object) this);
        }
        return this.emibackpacked$controls;
    }
}
