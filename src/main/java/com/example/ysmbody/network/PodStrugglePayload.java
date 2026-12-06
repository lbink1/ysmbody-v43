package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PodStrugglePayload() implements CustomPacketPayload {
    public static final Type<PodStrugglePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "pod_struggle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PodStrugglePayload> STREAM_CODEC =
            StreamCodec.unit(new PodStrugglePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
