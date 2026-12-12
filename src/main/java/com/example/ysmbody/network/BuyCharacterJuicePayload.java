package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Deprecated / unused payload kept empty for clean patch overwrites.
 */
public record BuyCharacterJuicePayload(int unused) implements CustomPacketPayload {
    public static final Type<BuyCharacterJuicePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "buy_character_juice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuyCharacterJuicePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BuyCharacterJuicePayload::unused,
            BuyCharacterJuicePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
