package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TeleportWildBodyPayload(boolean mainHand, String targetKey) implements CustomPacketPayload {
    public static final Type<TeleportWildBodyPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "teleport_wild_body"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TeleportWildBodyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TeleportWildBodyPayload::mainHand,
            ByteBufCodecs.STRING_UTF8, TeleportWildBodyPayload::targetKey,
            TeleportWildBodyPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
