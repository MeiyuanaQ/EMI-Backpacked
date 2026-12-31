package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.EMIBackpacked;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BackpackContentsPacket(long version, List<BackpackPagePayload> pages) implements CustomPacketPayload {
    public static final Type<BackpackContentsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EMIBackpacked.MODID, "backpack_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackContentsPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarLong(packet.version);
                buf.writeVarInt(packet.pages.size());
                for (BackpackPagePayload page : packet.pages) {
                    BackpackPagePayload.STREAM_CODEC.encode(buf, page);
                }
            },
            buf -> {
                long version = buf.readVarLong();
                int pageCount = buf.readVarInt();
                if (pageCount < 0 || pageCount > 4096) {
                    throw new IllegalArgumentException("Invalid backpack page count: " + pageCount);
                }
                List<BackpackPagePayload> pages = new ArrayList<>(pageCount);
                for (int i = 0; i < pageCount; i++) {
                    pages.add(BackpackPagePayload.STREAM_CODEC.decode(buf));
                }
                return new BackpackContentsPacket(version, List.copyOf(pages));
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
