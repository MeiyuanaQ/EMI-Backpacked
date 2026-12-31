package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackSidebar;
import dev.emi.emi.config.SidebarType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SidebarType.class)
public abstract class SidebarTypeMixin {
    @Inject(method = "getText", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$renameEmptySidebar(CallbackInfoReturnable<Component> cir) {
        if ((SidebarType) (Object) this == SidebarType.EMPTY) {
            cir.setReturnValue(Component.translatable("emibackpacked.sidebar.type.empty"));
        }
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$describeBackpackMode(CallbackInfoReturnable<Component> cir) {
        if ((SidebarType) (Object) this == SidebarType.EMPTY) {
            cir.setReturnValue(Component.translatable(BackpackSidebar.getModeTranslationKey())
                    .append(" · ")
                    .append(Component.translatable("emibackpacked.sidebar.scrollHint"))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
