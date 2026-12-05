package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenBlackHoleTotemPayload(boolean mainHand, int mode) implements CustomPacketPayload {
    public static final Type<OpenBlackHoleTotemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "open_black_hole_totem"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBlackHoleTotemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenBlackHoleTotemPayload::mainHand,
            ByteBufCodecs.VAR_INT, OpenBlackHoleTotemPayload::mode,
            OpenBlackHoleTotemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
