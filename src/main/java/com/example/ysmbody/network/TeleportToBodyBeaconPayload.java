package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TeleportToBodyBeaconPayload(boolean mainHand, String targetKey) implements CustomPacketPayload {
    public static final Type<TeleportToBodyBeaconPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "teleport_to_body_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TeleportToBodyBeaconPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TeleportToBodyBeaconPayload::mainHand,
            ByteBufCodecs.STRING_UTF8, TeleportToBodyBeaconPayload::targetKey,
            TeleportToBodyBeaconPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
