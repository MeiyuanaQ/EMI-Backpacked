package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.EMIBackpacked;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record BackpackRecipeFillPacket(int syncId, int action, List<Integer> slots, List<Integer> crafting, int output,
                                       List<ItemStack> stacks) implements CustomPacketPayload {
    public static final Type<BackpackRecipeFillPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EMIBackpacked.MODID, "backpack_recipe_fill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackRecipeFillPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.syncId);
                buf.writeVarInt(packet.action);
                writeIntList(buf, packet.slots);
                writeIntList(buf, packet.crafting);
                buf.writeVarInt(packet.output);
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, packet.stacks);
            },
            buf -> new BackpackRecipeFillPacket(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    readIntList(buf),
                    readIntList(buf),
                    buf.readVarInt(),
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf))
    );

    private static void writeIntList(RegistryFriendlyByteBuf buf, List<Integer> values) {
        buf.writeVarInt(values.size());
        for (Integer value : values) {
            buf.writeVarInt(value);
        }
    }

    private static List<Integer> readIntList(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > 4096) {
            throw new IllegalArgumentException("Invalid recipe fill slot count: " + size);
        }
        List<Integer> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(buf.readVarInt());
        }
        return values;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
