package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackClientCache;
import com.crispyraccoon.emibackpacked.backpack.EmiBackpackInventory;
import java.util.List;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EmiPlayerInventory.class)
public abstract class EmiPlayerInventoryMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/entity/player/Player;)V", at = @At("RETURN"))
    private void emibackpacked$appendBackpackToPlayerInventory(Player player, CallbackInfo ci) {
        EmiBackpackInventory.appendTo((EmiPlayerInventory) (Object) this, BackpackClientCache.getAllStacks());
    }

    @Inject(method = "<init>(Ljava/util/List;)V", at = @At("RETURN"))
    private void emibackpacked$appendBackpackToStackInventory(List<EmiStack> stacks, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            EmiBackpackInventory.appendTo((EmiPlayerInventory) (Object) this, BackpackClientCache.getAllStacks());
        }
    }
}
