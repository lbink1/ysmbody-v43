package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncPostTrainStatePayload(
        int postTrainWeakTicks,
        int postTrainAfterglowTicks,
        int lewdArousal,
        int holyWaterUnlockTicks,
        int liveLewdnessPoints,
        int storedClimaxTicks,
        long fixedDildoPosLong,
        int goblinControlState
) implements CustomPacketPayload {
    public static final Type<SyncPostTrainStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "sync_post_train_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPostTrainStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                buf.writeVarInt(val.postTrainWeakTicks());
                buf.writeVarInt(val.postTrainAfterglowTicks());
                buf.writeVarInt(val.lewdArousal());
                buf.writeVarInt(val.holyWaterUnlockTicks());
                buf.writeVarInt(val.liveLewdnessPoints());
                buf.writeVarInt(val.storedClimaxTicks());
                buf.writeLong(val.fixedDildoPosLong());
                buf.writeVarInt(val.goblinControlState());
            },
            buf -> new SyncPostTrainStatePayload(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readLong(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
