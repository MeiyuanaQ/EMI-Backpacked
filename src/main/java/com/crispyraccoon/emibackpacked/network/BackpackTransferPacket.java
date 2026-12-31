package com.crispyraccoon.emibackpacked.network;

import com.crispyraccoon.emibackpacked.EMIBackpacked;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record BackpackTransferPacket(int syncId, int backpackIndex, int slotIndex, int sourceSlotIndex,
                                     ItemStack requested, int amount, int action, int button) implements CustomPacketPayload {
    public static final int ACTION_PICKUP = 0;
    public static final int ACTION_QUICK_MOVE = 1;
    public static final int ACTION_DEPOSIT = 2;
    public static final int ACTION_PICKUP_ALL = 3;
    public static final int ACTION_QUICK_MOVE_ALL = 4;
    public static final int ACTION_THROW = 5;
    public static final int ACTION_SWAP = 6;
    public static final int ACTION_WHEEL_PUSH = 7;
    public static final int ACTION_WHEEL_PULL = 8;

    public static final int ACTION_AGGREGATE_PICKUP = 9;
    public static final int ACTION_AGGREGATE_QUICK_MOVE = 10;
    public static final int ACTION_AGGREGATE_THROW = 11;
    public static final int ACTION_AGGREGATE_SWAP = 12;
    public static final int ACTION_AGGREGATE_WHEEL_PUSH = 13;
    public static final int ACTION_AGGREGATE_WHEEL_PULL = 14;
    public static final int ACTION_RETURN_CARRIED = 15;
    public static final int ACTION_DEPOSIT_ALL = 16;

    public static final int BUTTON_OFFHAND = 40;

    public static final Type<BackpackTransferPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EMIBackpacked.MODID, "backpack_transfer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackTransferPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.syncId);
                buf.writeVarInt(packet.backpackIndex);
                buf.writeVarInt(packet.slotIndex);
                buf.writeVarInt(packet.sourceSlotIndex);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, packet.requested);
                buf.writeVarInt(packet.amount);
                buf.writeVarInt(packet.action);
                buf.writeVarInt(packet.button);
            },
            buf -> new BackpackTransferPacket(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
