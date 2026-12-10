package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record UpdateLoveJuiceCollectorPayload(
        long posLong,
        int action // 0 = toggleCollect, 1 = emptyFluid
) implements CustomPacketPayload {
    public static final Type<UpdateLoveJuiceCollectorPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "update_love_juice_collector"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateLoveJuiceCollectorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, UpdateLoveJuiceCollectorPayload::posLong,
            ByteBufCodecs.VAR_INT, UpdateLoveJuiceCollectorPayload::action,
            UpdateLoveJuiceCollectorPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
