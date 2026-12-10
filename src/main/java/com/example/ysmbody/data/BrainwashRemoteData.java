package com.example.ysmbody.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record BrainwashRemoteData(
        boolean bound,
        long podPosLong,
        String dimension
) {
    public static final Codec<BrainwashRemoteData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("bound", false).forGetter(BrainwashRemoteData::bound),
            Codec.LONG.optionalFieldOf("pod_pos", 0L).forGetter(BrainwashRemoteData::podPosLong),
            Codec.STRING.optionalFieldOf("dimension", "minecraft:overworld").forGetter(BrainwashRemoteData::dimension)
    ).apply(instance, BrainwashRemoteData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BrainwashRemoteData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BrainwashRemoteData::bound,
            ByteBufCodecs.VAR_LONG, BrainwashRemoteData::podPosLong,
            ByteBufCodecs.STRING_UTF8, BrainwashRemoteData::dimension,
            BrainwashRemoteData::new
    );

    public BlockPos getBlockPos() {
        return BlockPos.of(podPosLong);
    }
}
