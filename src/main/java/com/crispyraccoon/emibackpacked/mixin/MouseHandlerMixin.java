package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.backpack.ShiftBDragTransfer;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    private int activeButton;

    /**
     * Runs before MouseTweaks / Screen.mouseDragged so Shift+B+left slide can take priority over
     * the normal Shift+left drag-transfer behavior.
     */
    @Inject(method = "lambda$handleAccumulatedMovement$11", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$handleShiftBDrag(Screen screen, double x, double y, double dx, double dy,
                                                CallbackInfo ci) {
        if (!Config.ENABLE_INTEGRATION.get() || activeButton != 0 || !Screen.hasShiftDown() || !isBKeyDown()
                || !ShiftBDragTransfer.isActive()) {
            return;
        }

        Slot slot = null;
        if (screen instanceof AbstractContainerScreen<?> containerScreen) {
            slot = containerScreen.getSlotUnderMouse();
        }

        // Consume every drag event for the whole Shift+B slide. getSlotUnderMouse() is the
        // render-time hoveredSlot, which lags one frame behind the current position; while the
        // cursor crosses the gap between the hotbar and the main inventory (or between a
        // container's slots and the player inventory) it can report null even though the position
        // already sits over the first slot of the next region. Letting that event through lets
        // vanilla/MouseTweaks run its Shift+left quick-move on that slot. Always cancelling keeps
        // the Shift+B deposit state authoritative across every slot-region boundary.
        ShiftBDragTransfer.transfer(slot);
        ci.cancel();
    }

    private static boolean isBKeyDown() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_B);
    }
}
