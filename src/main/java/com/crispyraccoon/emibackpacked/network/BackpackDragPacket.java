package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.EMIBackpacked;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record BackpackDragPacket(int syncId, int backpackIndex, int mode, List<Integer> slotIndices,
                                 ItemStack requested) implements CustomPacketPayload {
    public static final int MODE_EVEN = 0;
    public static final int MODE_ONE = 1;

    public static final Type<BackpackDragPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EMIBackpacked.MODID, "backpack_drag"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackDragPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.syncId);
                buf.writeVarInt(packet.backpackIndex);
                buf.writeVarInt(packet.mode);
                writeIntList(buf, packet.slotIndices);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, packet.requested);
            },
            buf -> new BackpackDragPacket(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    readIntList(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf))
    );

    private static void writeIntList(RegistryFriendlyByteBuf buf, List<Integer> values) {
        buf.writeVarInt(values.size());
        for (Integer value : values) {
            buf.writeVarInt(value);
        }
    }

    private static List<Integer> readIntList(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > 256) {
            throw new IllegalArgumentException("Invalid backpack drag slot count: " + size);
        }
        List<Integer> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(buf.readVarInt());
        }
        return List.copyOf(values);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
