package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record UpdateBrainwashRemotePayload(
        long podPosLong,
        int action // 0=toggleLock, 1=toggleAutoStart, 2=toggleTraining, 3=toggleDoor
) implements CustomPacketPayload {
    public static final Type<UpdateBrainwashRemotePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "update_brainwash_remote"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateBrainwashRemotePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, UpdateBrainwashRemotePayload::podPosLong,
            ByteBufCodecs.VAR_INT, UpdateBrainwashRemotePayload::action,
            UpdateBrainwashRemotePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
