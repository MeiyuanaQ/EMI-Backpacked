package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.EMIBackpacked;
import com.crispyraccoon.emibackpacked.backpack.BackpackClientCache;
import com.crispyraccoon.emibackpacked.backpack.BackpackContents;
import com.crispyraccoon.emibackpacked.backpack.BackpackPage;
import com.crispyraccoon.emibackpacked.backpack.BackpackRecipeFill;
import com.crispyraccoon.emibackpacked.backpack.BackpackTransfer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BackpackNetwork {
    private BackpackNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(EMIBackpacked.MODID).versioned("3.3.0").optional();

        registrar.playToServer(RequestBackpackContentsPacket.TYPE, RequestBackpackContentsPacket.STREAM_CODEC,
                BackpackNetwork::handleRequestContents);
        registrar.playToServer(BackpackTransferPacket.TYPE, BackpackTransferPacket.STREAM_CODEC,
                BackpackNetwork::handleTransfer);
        registrar.playToServer(BackpackDragPacket.TYPE, BackpackDragPacket.STREAM_CODEC,
                BackpackNetwork::handleDrag);
        registrar.playToServer(BackpackRecipeFillPacket.TYPE, BackpackRecipeFillPacket.STREAM_CODEC,
                BackpackNetwork::handleRecipeFill);
        registrar.playToClient(BackpackContentsPacket.TYPE, BackpackContentsPacket.STREAM_CODEC,
                BackpackNetwork::handleContents);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendAllBackpacks(ServerPlayer player) {
        sendAllBackpacks(player, BackpackContents.collectAll(player));
    }

    private static void sendAllBackpacks(ServerPlayer player, List<BackpackPage> pages) {
        List<BackpackPagePayload> payloads = new ArrayList<>();
        for (BackpackPage page : pages) {
            payloads.add(new BackpackPagePayload(page.backpackIndex(), page.columns(), page.rows(), page.slotIndices(), page.stacks()));
        }

        if (Config.DEBUG_LOG.get()) {
            EMIBackpacked.LOGGER.info("EMIBackpacked snapshot pages={} items={}",
                    payloads.size(), payloads.stream().mapToLong(p -> p.stacks().size()).sum());
        }
        PacketDistributor.sendToPlayer(player, new BackpackContentsPacket(hashPages(pages), List.copyOf(payloads)));
    }

    /**
     * Content fingerprint of the equipped backpacks. The client stores the last fingerprint it
     * received as its snapshot version and sends it back on every poll; the server only re-sends
     * when the fingerprint changed. Unlike a monotonic counter, this also catches external changes
     * (Backpacked GUI, hoppers, pickpocketing) that never go through this mod's transfer path.
     */
    private static long hashPages(List<BackpackPage> pages) {
        long hash = 1125899906842597L;
        for (BackpackPage page : pages) {
            hash = 31 * hash + page.backpackIndex();
            hash = 31 * hash + page.columns();
            hash = 31 * hash + page.rows();
            List<Integer> slotIndices = page.slotIndices();
            for (int i = 0; i < slotIndices.size(); i++) {
                hash = 31 * hash + slotIndices.get(i);
                ItemStack stack = page.stacks().get(i);
                if (!stack.isEmpty()) {
                    hash = 31 * hash + stack.getCount();
                    hash = 31 * hash + ItemStack.hashItemAndComponents(stack);
                }
            }
        }
        return hash & Long.MAX_VALUE;
    }

    private static void handleRequestContents(RequestBackpackContentsPacket packet, IPayloadContext context) {
        if (!context.flow().isServerbound()) {
            return;
        }
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> {
                List<BackpackPage> pages = BackpackContents.collectAll(player);
                if (hashPages(pages) != packet.version()) {
                    sendAllBackpacks(player, pages);
                }
            });
        }
    }

    private static void handleTransfer(BackpackTransferPacket packet, IPayloadContext context) {
        if (!context.flow().isServerbound()) {
            return;
        }
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> {
                BackpackTransfer.handle(player, packet);
                sendAllBackpacks(player);
            });
        }
    }

    private static void handleDrag(BackpackDragPacket packet, IPayloadContext context) {
        if (!context.flow().isServerbound()) {
            return;
        }
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> {
                BackpackTransfer.handleDrag(player, packet);
                sendAllBackpacks(player);
            });
        }
    }

    private static void handleRecipeFill(BackpackRecipeFillPacket packet, IPayloadContext context) {
        if (!context.flow().isServerbound()) {
            return;
        }
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> {
                BackpackRecipeFill.handle(player, packet);
                sendAllBackpacks(player);
            });
        }
    }

    private static void handleContents(BackpackContentsPacket packet, IPayloadContext context) {
        if (!context.flow().isClientbound()) {
            return;
        }
        context.enqueueWork(() -> BackpackClientCache.apply(packet));
    }
}
