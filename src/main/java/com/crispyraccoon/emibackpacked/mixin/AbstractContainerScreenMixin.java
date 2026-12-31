package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.backpack.BackpackClickHandler;
import com.crispyraccoon.emibackpacked.backpack.ShiftBDragTransfer;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    private static int lastShiftBSlot = -1;
    private static long lastShiftBTime;
    private static ItemStack lastShiftBItem = ItemStack.EMPTY;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$handleShiftBDepositClick(double mouseX, double mouseY, int button,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (!Config.ENABLE_INTEGRATION.get() || button != 0 || !Screen.hasShiftDown() || !isBKeyDown()) {
            resetDoubleClick();
            return;
        }

        Slot slot = ((AbstractContainerScreen<?>) (Object) this).getSlotUnderMouse();
        if (slot == null) {
            resetDoubleClick();
            return;
        }

        long now = System.currentTimeMillis();
        boolean doubleClick = slot.index == lastShiftBSlot && now - lastShiftBTime < 250L && !lastShiftBItem.isEmpty();

        if (doubleClick) {
            // Shift+B double-click: batch-deposit every matching stack in the current container,
            // mirroring Shift+double-click's batch quick-move out of the backpack.
            ItemStack doubleItem = lastShiftBItem;
            resetDoubleClick();
            if (BackpackClickHandler.handleShiftBDoubleDeposit(doubleItem, slot.index)) {
                cir.setReturnValue(true);
            }
            return;
        }

        if (!slot.hasItem()) {
            resetDoubleClick();
            return;
        }

        ShiftBDragTransfer.start(slot);
        if (BackpackClickHandler.handleShiftBDeposit(slot.getItem(), slot.index)) {
            lastShiftBSlot = slot.index;
            lastShiftBTime = now;
            lastShiftBItem = slot.getItem().copy();
            cir.setReturnValue(true);
        }
    }

    private static void resetDoubleClick() {
        lastShiftBSlot = -1;
        lastShiftBTime = 0L;
        lastShiftBItem = ItemStack.EMPTY;
    }

    private static boolean isBKeyDown() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_B);
    }
}
