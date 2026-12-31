package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.integration.ScreenSpaceAccess;
import dev.emi.emi.EmiRenderHelper;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.EmiScreenManager.ScreenSpace;
import dev.emi.emi.screen.widget.SizedButtonWidget;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class BackpackSubpanelControls {
    private final ScreenSpace space;
    private final SizedButtonWidget previous;
    private final BackpackModeButtonWidget mode;
    private final SizedButtonWidget next;

    public BackpackSubpanelControls(ScreenSpace space) {
        this.space = space;
        ScreenSpaceAccess access = (ScreenSpaceAccess) space;
        this.previous = new SizedButtonWidget(0, 0, 16, 16, 224, 0,
                () -> canInteract() && totalPages() > 1,
                button -> access.emibackpacked$scroll(-1),
                List.of(Component.translatable("emibackpacked.sidebar.page.previous")));
        this.mode = new BackpackModeButtonWidget(this::canInteract,
                button -> {
                    BackpackSidebar.toggleModeAndRepopulate();
                    access.emibackpacked$wrapPage();
                    access.emibackpacked$trackCurrentBackpack();
                }, BackpackSubpanelControls::modeTooltip);
        this.next = new SizedButtonWidget(0, 0, 16, 16, 240, 0,
                () -> canInteract() && totalPages() > 1,
                button -> access.emibackpacked$scroll(1),
                List.of(Component.translatable("emibackpacked.sidebar.page.next")));
    }

    public void render(EmiDrawContext context, int mouseX, int mouseY, float delta) {
        update();
        if (!canInteract()) {
            return;
        }
        previous.render(context.raw(), mouseX, mouseY, delta);
        mode.render(context.raw(), mouseX, mouseY, delta);
        next.render(context.raw(), mouseX, mouseY, delta);
        renderPageText(context);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        update();
        if (!canInteract()) {
            return false;
        }
        if (previous.mouseClicked(mouseX, mouseY, button)
                || mode.mouseClicked(mouseX, mouseY, button)
                || next.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return containsHeader(mouseX, mouseY);
    }

    private void update() {
        boolean visible = canInteract();
        boolean full = BackpackSubpanelLayout.hasFullControls(space.tw);
        boolean multiplePages = totalPages() > 1;
        int headerY = BackpackSubpanelLayout.headerY(space.ty);
        int left = space.tx;
        int right = space.tx + space.tw * 18 - 16;

        previous.setX(space.rtl ? right : left);
        previous.setY(headerY);
        previous.visible = visible && full;
        previous.active = visible && full && multiplePages;

        mode.setX(full
                ? (space.rtl ? right - 18 : left + 18)
                : BackpackSubpanelLayout.centeredButtonX(left, space.tw, 16));
        mode.setY(headerY);
        mode.visible = visible;
        mode.active = visible;

        next.setX(space.rtl ? left : right);
        next.setY(headerY);
        next.visible = visible && full;
        next.active = visible && full && multiplePages;
    }

    private void renderPageText(EmiDrawContext context) {
        if (!BackpackSubpanelLayout.hasFullControls(space.tw)) {
            return;
        }
        int totalPages = totalPages();
        if (totalPages <= 0) {
            return;
        }
        int availableWidth = Math.max(0, space.tw * 18 - 58);
        Component pageText = EmiRenderHelper.getPageText(
                ((ScreenSpaceAccess) space).emibackpacked$getPage() + 1, totalPages, availableWidth);
        if (Minecraft.getInstance().font.width(pageText) <= availableWidth) {
            context.drawCenteredText(pageText, space.tx + space.tw * 9,
                    BackpackSubpanelLayout.headerY(space.ty) + 4);
        }
    }

    private boolean canInteract() {
        return Config.ENABLE_INTEGRATION.get()
                && !EmiScreenManager.isDisabled()
                && space.getType() == SidebarType.EMPTY
                && space.pageSize > 0
                && BackpackSidebar.hasContent();
    }

    private int totalPages() {
        return BackpackSidebarPagination.pageCount(space.getStacks().size(), space.pageSize);
    }

    private boolean containsHeader(double mouseX, double mouseY) {
        return mouseX >= space.tx
                && mouseX < space.tx + space.tw * 18
                && mouseY >= BackpackSubpanelLayout.headerY(space.ty)
                && mouseY < space.ty;
    }

    private static List<Component> modeTooltip() {
        Component mode = Component.translatable(BackpackSidebar.getModeTranslationKey());
        Component hint = Component.translatable(BackpackSidebar.isSearchActive()
                ? "emibackpacked.sidebar.mode.searchHint"
                : "emibackpacked.sidebar.mode.toggleHint").withStyle(ChatFormatting.GRAY);
        return List.of(mode, hint);
    }
}
