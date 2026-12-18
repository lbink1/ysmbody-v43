package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record OpenBodyBeaconPayload(boolean mainHand, List<String> targetKeys, List<String> labels) implements CustomPacketPayload {
    public static final Type<OpenBodyBeaconPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "open_body_beacon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBodyBeaconPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenBodyBeaconPayload::mainHand,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenBodyBeaconPayload::targetKeys,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenBodyBeaconPayload::labels,
            (mh, keys, lbls) -> new OpenBodyBeaconPayload(mh, new ArrayList<>(keys), new ArrayList<>(lbls))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
