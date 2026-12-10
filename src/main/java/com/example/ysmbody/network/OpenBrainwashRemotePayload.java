package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenBrainwashRemotePayload(
        boolean mainHand,
        long podPosLong,
        boolean locked,
        boolean autoStart,
        boolean trainingActive,
        boolean doorOpen,
        int durationMinutes
) implements CustomPacketPayload {
    public static final Type<OpenBrainwashRemotePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "open_brainwash_remote"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBrainwashRemotePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.mainHand());
                buf.writeVarLong(p.podPosLong());
                buf.writeBoolean(p.locked());
                buf.writeBoolean(p.autoStart());
                buf.writeBoolean(p.trainingActive());
                buf.writeBoolean(p.doorOpen());
                buf.writeVarInt(p.durationMinutes());
            },
            buf -> new OpenBrainwashRemotePayload(
                    buf.readBoolean(),
                    buf.readVarLong(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
