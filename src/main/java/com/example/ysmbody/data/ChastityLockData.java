package com.example.ysmbody.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ChastityLockData(
        int storedClimaxTicks,
        String keyId,
        boolean locked
) {
    public static final int MAX_STORED_TICKS = 6000; // 5 minutes = 6000 ticks
    public static final int MAX_STORED_TICKS_ENHANCED = 12000; // 10 minutes = 12000 ticks (Lv.23)

    public static final Codec<ChastityLockData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("stored_climax_ticks", 0).forGetter(ChastityLockData::storedClimaxTicks),
            Codec.STRING.optionalFieldOf("key_id", "").forGetter(ChastityLockData::keyId),
            Codec.BOOL.optionalFieldOf("locked", false).forGetter(ChastityLockData::locked)
    ).apply(instance, ChastityLockData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChastityLockData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChastityLockData::storedClimaxTicks,
            ByteBufCodecs.STRING_UTF8, ChastityLockData::keyId,
            ByteBufCodecs.BOOL, ChastityLockData::locked,
            ChastityLockData::new
    );

    public static ChastityLockData empty() {
        return new ChastityLockData(0, "", false);
    }

    public ChastityLockData withStoredTicks(int ticks) {
        return new ChastityLockData(Math.max(0, ticks), this.keyId == null ? "" : this.keyId, this.locked);
    }

    public ChastityLockData withKeyId(String newKeyId) {
        return new ChastityLockData(this.storedClimaxTicks, newKeyId == null ? "" : newKeyId, this.locked);
    }

    public ChastityLockData withLocked(boolean newLocked) {
        return new ChastityLockData(this.storedClimaxTicks, this.keyId == null ? "" : this.keyId, newLocked);
    }
}
