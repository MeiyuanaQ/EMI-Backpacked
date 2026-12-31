package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.EMIBackpacked;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RequestBackpackContentsPacket(long version) implements CustomPacketPayload {
    public static final Type<RequestBackpackContentsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EMIBackpacked.MODID, "request_backpack_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestBackpackContentsPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> buf.writeVarLong(packet.version),
            buf -> new RequestBackpackContentsPacket(buf.readVarLong())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
