package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record UpdateLewdnessTotemPayload(boolean mainHand, int targetLevel) implements CustomPacketPayload {
    public static final Type<UpdateLewdnessTotemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "update_lewdness_totem"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateLewdnessTotemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, UpdateLewdnessTotemPayload::mainHand,
            ByteBufCodecs.VAR_INT, UpdateLewdnessTotemPayload::targetLevel,
            UpdateLewdnessTotemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
