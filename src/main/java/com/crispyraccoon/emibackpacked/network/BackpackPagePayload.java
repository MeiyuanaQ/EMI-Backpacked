package com.crispyraccoon.emibackpacked.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record BackpackPagePayload(int backpackIndex, int columns, int rows, List<Integer> slotIndices,
                                  List<ItemStack> stacks) {
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackPagePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.backpackIndex);
                buf.writeVarInt(payload.columns);
                buf.writeVarInt(payload.rows);
                writeIntList(buf, payload.slotIndices);
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, payload.stacks);
            },
            buf -> new BackpackPagePayload(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    readIntList(buf),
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
            throw new IllegalArgumentException("Invalid slot index list size: " + size);
        }
        List<Integer> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(buf.readVarInt());
        }
        return List.copyOf(values);
    }
}
