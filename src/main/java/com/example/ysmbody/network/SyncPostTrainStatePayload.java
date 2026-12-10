package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncPostTrainStatePayload(
        int postTrainWeakTicks,
        int postTrainAfterglowTicks,
        int lewdArousal,
        int holyWaterUnlockTicks
) implements CustomPacketPayload {
    public static final Type<SyncPostTrainStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "sync_post_train_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPostTrainStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncPostTrainStatePayload::postTrainWeakTicks,
            ByteBufCodecs.VAR_INT, SyncPostTrainStatePayload::postTrainAfterglowTicks,
            ByteBufCodecs.VAR_INT, SyncPostTrainStatePayload::lewdArousal,
            ByteBufCodecs.VAR_INT, SyncPostTrainStatePayload::holyWaterUnlockTicks,
            SyncPostTrainStatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
