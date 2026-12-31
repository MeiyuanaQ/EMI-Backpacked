package com.crispyraccoon.emibackpacked.mixin;

import com.crispyraccoon.emibackpacked.backpack.BackpackModeButtonWidget;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.screen.widget.SidebarButtonWidget;
import dev.emi.emi.screen.widget.SizedButtonWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SizedButtonWidget.class)
public abstract class SizedButtonWidgetMixin {
    private static final ResourceLocation BACKPACK_PREVIOUS =
            ResourceLocation.fromNamespaceAndPath("backpacked", "backpack/previous");
    private static final ResourceLocation BACKPACK_NEXT =
            ResourceLocation.fromNamespaceAndPath("backpacked", "backpack/next");
    private static final ResourceLocation BACKPACK_MANAGEMENT =
            ResourceLocation.fromNamespaceAndPath("backpacked", "backpack/management");

    @Shadow
    protected int u;

    @Shadow
    protected int v;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void emibackpacked$restyleBackpackSidebarButtons(GuiGraphics graphics, int mouseX, int mouseY, float delta,
                                                             CallbackInfo ci) {
        AbstractWidget widget = (AbstractWidget) (Object) this;

        // EMI's pageLeft/pageRight are the only 16x16 SizedButtonWidgets with these u/v values.
        if (widget.getWidth() == 16 && this.u == 224 && this.v == 0) {
            drawBackpackedIcon(graphics, widget, BACKPACK_PREVIOUS, 12);
            ci.cancel();
            return;
        }
        if (widget.getWidth() == 16 && this.u == 240 && this.v == 0) {
            drawBackpackedIcon(graphics, widget, BACKPACK_NEXT, 12);
            ci.cancel();
            return;
        }

        if ((Object) this instanceof BackpackModeButtonWidget) {
            drawBackpackedIcon(graphics, widget, BACKPACK_MANAGEMENT, 10);
            ci.cancel();
            return;
        }

        if ((Object) this instanceof SidebarButtonWidget
                && ((SidebarButtonWidgetAccessor) this).getPanel().getType() == SidebarType.EMPTY) {
            drawBackpackedIcon(graphics, widget, BACKPACK_MANAGEMENT, 10);
            ci.cancel();
        }
    }

    private static void drawBackpackedIcon(GuiGraphics graphics, AbstractWidget widget, ResourceLocation sprite,
                                           int iconSize) {
        int x = widget.getX() + (widget.getWidth() - iconSize) / 2;
        int y = widget.getY() + (widget.getHeight() - iconSize) / 2;
        graphics.blitSprite(sprite, x, y, iconSize, iconSize);
        if (widget.isHovered() && widget.active) {
            graphics.fillGradient(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(),
                    widget.getY() + widget.getHeight(), -2130706433, -2130706433);
        }
    }
}
