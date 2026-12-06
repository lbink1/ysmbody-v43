package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record UpdateBlackHoleTotemPayload(boolean mainHand, int mode) implements CustomPacketPayload {
    public static final Type<UpdateBlackHoleTotemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "update_black_hole_totem"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateBlackHoleTotemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, UpdateBlackHoleTotemPayload::mainHand,
            ByteBufCodecs.VAR_INT, UpdateBlackHoleTotemPayload::mode,
            UpdateBlackHoleTotemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
