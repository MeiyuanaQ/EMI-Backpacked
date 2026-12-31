package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.EMIBackpacked;
import com.crispyraccoon.emibackpacked.network.BackpackNetwork;
import com.crispyraccoon.emibackpacked.network.BackpackTransferPacket;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public final class BackpackClickHandler {
    private BackpackClickHandler() {
    }

    /**
     * Shift+B deposit from an EMI ingredient. Used only by the dedicated Shift+B path; normal
     * sidebar clicks are handled by {@link BackpackSidebarInteraction}.
     */
    public static boolean handleShiftBDeposit(EmiIngredient ingredient, int sourceSlotIndex) {
        if (ingredient == null || ingredient.isEmpty() || ingredient instanceof BackpackEmiIngredient
                || ingredient.getEmiStacks().isEmpty()) {
            return false;
        }
        EmiStack stack = ingredient.getEmiStacks().get(0);
        return handleShiftBDeposit(stack.getItemStack(), sourceSlotIndex);
    }

    public static boolean handleShiftBDeposit(ItemStack stack, int sourceSlotIndex) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Config.ENABLE_INTEGRATION.get() || minecraft.player == null || minecraft.getConnection() == null) {
            return false;
        }
        ItemStack requested = stack.copy();
        if (requested.isEmpty()) {
            return false;
        }

        int backpackIndex = BackpackSidebar.getCurrentBackpackIndex();
        if (backpackIndex < 0) {
            return false;
        }

        send(minecraft, new BackpackTransferPacket(minecraft.player.containerMenu.containerId, backpackIndex,
                -1, sourceSlotIndex, requested, requested.getCount(), BackpackTransferPacket.ACTION_DEPOSIT, 0));
        return true;
    }

    /**
     * Shift+B double-click: batch-deposit every stack in the current container that matches the
     * recorded item, mirroring Shift+double-click's batch quick-move out of the backpack.
     */
    public static boolean handleShiftBDoubleDeposit(ItemStack stack, int sourceSlotIndex) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Config.ENABLE_INTEGRATION.get() || minecraft.player == null || minecraft.getConnection() == null) {
            return false;
        }
        ItemStack requested = stack.copy();
        if (requested.isEmpty()) {
            return false;
        }

        int backpackIndex = BackpackSidebar.getCurrentBackpackIndex();
        if (backpackIndex < 0) {
            return false;
        }

        send(minecraft, new BackpackTransferPacket(minecraft.player.containerMenu.containerId, backpackIndex,
                -1, sourceSlotIndex, requested, 0, BackpackTransferPacket.ACTION_DEPOSIT_ALL, 0));
        return true;
    }

    private static void send(Minecraft minecraft, BackpackTransferPacket packet) {
        if (Config.DEBUG_LOG.get()) {
            EMIBackpacked.LOGGER.info("EMIBackpacked Shift+B send action={} backpack={} sourceSlot={} amount={}",
                    packet.action(), packet.backpackIndex(), packet.sourceSlotIndex(), packet.amount());
        }
        BackpackNetwork.sendToServer(packet);
    }
}
