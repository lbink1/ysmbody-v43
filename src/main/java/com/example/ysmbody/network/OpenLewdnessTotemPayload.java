package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenLewdnessTotemPayload(boolean mainHand, int currentLevel, boolean hasTarget) implements CustomPacketPayload {
    public static final Type<OpenLewdnessTotemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "open_lewdness_totem"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenLewdnessTotemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenLewdnessTotemPayload::mainHand,
            ByteBufCodecs.VAR_INT, OpenLewdnessTotemPayload::currentLevel,
            ByteBufCodecs.BOOL, OpenLewdnessTotemPayload::hasTarget,
            OpenLewdnessTotemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
