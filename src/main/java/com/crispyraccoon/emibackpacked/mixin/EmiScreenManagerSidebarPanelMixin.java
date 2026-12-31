package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import com.crispyraccoon.emibackpacked.integration.ScreenSpaceAccess;
import com.crispyraccoon.emibackpacked.integration.SidebarPanelAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.EmiScreenManager.SidebarPanel;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager$SidebarPanel")
public abstract class EmiScreenManagerSidebarPanelMixin implements SidebarPanelAccess {
    @Shadow
    public ScreenSpace space;

    @Shadow
    public int page;

    @Shadow
    public List<ScreenSpace> spaces;

    @Unique
    private List<ScreenSpace> emibackpacked$oldSpaces;

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$hideEmptyBackpackSidebar(CallbackInfoReturnable<Boolean> cir) {
        if (((SidebarPanel) (Object) this).getType() == SidebarType.EMPTY && !BackpackSidebar.hasContent()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void emibackpacked$updateSidebarArea(EmiDrawContext context, int mouseX, int mouseY, float delta,
                                                    CallbackInfo ci) {
        SidebarPanel panel = (SidebarPanel) (Object) this;
        if (panel.getType() == SidebarType.EMPTY) {
            if (panel.space != null && panel.isVisible()) {
                BackpackSidebar.setSidebarArea(panel.space.tx, panel.space.ty, panel.space.tw, panel.space.th);
            } else {
                BackpackSidebar.clearSidebarArea();
            }
        }
    }

    @Inject(method = "scroll", at = @At("RETURN"))
    private void emibackpacked$trackMainPanelScroll(int delta, CallbackInfo ci) {
        SidebarPanel panel = (SidebarPanel) (Object) this;
        if (panel.getType() == SidebarType.EMPTY && panel.space != null) {
            BackpackSidebar.setCurrentBackpackIndex(panel.page, panel.space.pageSize);
        }
    }

    @Inject(method = "setSpaces", at = @At("HEAD"))
    private void emibackpacked$captureOldSpaces(ScreenSpace main, List<ScreenSpace> subpanels, CallbackInfo ci) {
        this.emibackpacked$oldSpaces = this.spaces;
    }

    @Inject(method = "setSpaces", at = @At("RETURN"))
    private void emibackpacked$restoreSubpanelPages(ScreenSpace main, List<ScreenSpace> subpanels, CallbackInfo ci) {
        for (int i = 0; i < subpanels.size(); i++) {
            ScreenSpaceAccess access = (ScreenSpaceAccess) subpanels.get(i);
            if (this.emibackpacked$oldSpaces != null && i + 1 < this.emibackpacked$oldSpaces.size()) {
                access.emibackpacked$setPage(((ScreenSpaceAccess) this.emibackpacked$oldSpaces.get(i + 1)).emibackpacked$getPage());
            }
            access.emibackpacked$wrapPage();
        }
        this.emibackpacked$oldSpaces = null;
    }

    @Override
    public int emibackpacked$getPage(ScreenSpace space) {
        return space == this.space ? this.page : ((ScreenSpaceAccess) space).emibackpacked$getPage();
    }

    @Override
    public int emibackpacked$getPageStartIndex(ScreenSpace space) {
        return space.pageSize * this.emibackpacked$getPage(space);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ldev/emi/emi/screen/EmiScreenManager$ScreenSpace;render(Ldev/emi/emi/runtime/EmiDrawContext;IIFI)V"))
    private void emibackpacked$renderSubspace(ScreenSpace targetSpace, EmiDrawContext context, int mouseX, int mouseY,
                                              float delta, int startIndex, Operation<Void> original) {
        if (targetSpace == this.space) {
            original.call(targetSpace, context, mouseX, mouseY, delta, startIndex);
        } else {
            ((ScreenSpaceAccess) targetSpace).emibackpacked$wrapPage();
            original.call(targetSpace, context, mouseX, mouseY, delta, this.emibackpacked$getPageStartIndex(targetSpace));
            if (BackpackSidebar.isBackpackType(targetSpace.getType())) {
                ((ScreenSpaceAccess) targetSpace).emibackpacked$getControls().render(context, mouseX, mouseY, delta);
            }
        }
    }
}
