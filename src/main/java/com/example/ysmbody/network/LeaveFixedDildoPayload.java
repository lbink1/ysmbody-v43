package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record LeaveFixedDildoPayload() implements CustomPacketPayload {
    public static final Type<LeaveFixedDildoPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "leave_fixed_dildo"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LeaveFixedDildoPayload> STREAM_CODEC =
            StreamCodec.unit(new LeaveFixedDildoPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
