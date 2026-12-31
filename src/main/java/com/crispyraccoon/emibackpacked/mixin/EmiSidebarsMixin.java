package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiSidebars;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmiSidebars.class)
public abstract class EmiSidebarsMixin {
    @Inject(method = "getStacks", at = @At("HEAD"), cancellable = true)
    private static void emibackpacked$redirectEmptySidebarToBackpack(SidebarType type,
                                                                     CallbackInfoReturnable<List<? extends EmiIngredient>> cir) {
        if (type == SidebarType.EMPTY) {
            cir.setReturnValue(BackpackSidebar.getStacks());
        }
    }
}
