package com.example.ysmbody.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record BodyContents(
        String bodyUuid,
        String modelId,
        String textureId,
        String modelDisplayName,
        String buyerName,
        String customName,
        boolean bindingCursed,
        int blackHoleMode,
        boolean lewdSpeechActive,
        boolean hollowBody,
        List<ItemStack> storedSlots,
        ItemStack specialSlot,
        ItemStack charmSlot,
        ItemStack chastitySlot,
        ItemStack nippleSlot,
        long postTrainWeakUntil,
        long postTrainAfterglowUntil,
        long climaxUntil,
        int climaxAmp,
        long slowUntil,
        int slowAmp,
        int lewdnessPoints,
        int lewdnessTickProgress
) {
    public static final int STORED_SIZE = 32;
    public static final int MAX_LEWDNESS_LEVEL = 25;
    public static final int POINTS_PER_LEWDNESS_LEVEL = 20;
    public static final int MAX_LEWDNESS_POINTS = MAX_LEWDNESS_LEVEL * POINTS_PER_LEWDNESS_LEVEL;

    private record CorePart(
            String bodyUuid,
            String modelId,
            String textureId,
            String modelDisplayName,
            String buyerName,
            String customName,
            boolean bindingCursed,
            int blackHoleMode,
            boolean lewdSpeechActive,
            boolean hollowBody,
            List<ItemStack> storedSlots,
            ItemStack specialSlot,
            ItemStack charmSlot,
            ItemStack chastitySlot,
            ItemStack nippleSlot
    ) {}

    private record StatePart(
            long postTrainWeakUntil,
            long postTrainAfterglowUntil,
            long climaxUntil,
            int climaxAmp,
            long slowUntil,
            int slowAmp,
            int lewdnessPoints,
            int lewdnessTickProgress
    ) {}

    private static final com.mojang.serialization.MapCodec<CorePart> CORE_MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("body_uuid", "").forGetter(CorePart::bodyUuid),
            Codec.STRING.fieldOf("model_id").forGetter(CorePart::modelId),
            Codec.STRING.optionalFieldOf("texture_id", "-").forGetter(CorePart::textureId),
            Codec.STRING.fieldOf("model_display_name").forGetter(CorePart::modelDisplayName),
            Codec.STRING.fieldOf("buyer_name").forGetter(CorePart::buyerName),
            Codec.STRING.optionalFieldOf("custom_name", "").forGetter(CorePart::customName),
            Codec.BOOL.optionalFieldOf("binding_cursed", false).forGetter(CorePart::bindingCursed),
            Codec.INT.optionalFieldOf("black_hole_mode", 0).forGetter(CorePart::blackHoleMode),
            Codec.BOOL.optionalFieldOf("lewd_speech_active", false).forGetter(CorePart::lewdSpeechActive),
            Codec.BOOL.optionalFieldOf("hollow_body", false).forGetter(CorePart::hollowBody),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("stored_slots", List.of()).forGetter(CorePart::storedSlots),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("special_slot", ItemStack.EMPTY).forGetter(CorePart::specialSlot),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("charm_slot", ItemStack.EMPTY).forGetter(CorePart::charmSlot),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("chastity_slot", ItemStack.EMPTY).forGetter(CorePart::chastitySlot),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("nipple_slot", ItemStack.EMPTY).forGetter(CorePart::nippleSlot)
    ).apply(instance, CorePart::new));

    private static final com.mojang.serialization.MapCodec<StatePart> STATE_MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.LONG.optionalFieldOf("post_train_weak_until", 0L).forGetter(StatePart::postTrainWeakUntil),
            Codec.LONG.optionalFieldOf("post_train_afterglow_until", 0L).forGetter(StatePart::postTrainAfterglowUntil),
            Codec.LONG.optionalFieldOf("climax_until", 0L).forGetter(StatePart::climaxUntil),
            Codec.INT.optionalFieldOf("climax_amp", 0).forGetter(StatePart::climaxAmp),
            Codec.LONG.optionalFieldOf("slow_until", 0L).forGetter(StatePart::slowUntil),
            Codec.INT.optionalFieldOf("slow_amp", 0).forGetter(StatePart::slowAmp),
            Codec.INT.optionalFieldOf("lewdness_points", 0).forGetter(StatePart::lewdnessPoints),
            Codec.INT.optionalFieldOf("lewdness_tick_progress", 0).forGetter(StatePart::lewdnessTickProgress)
    ).apply(instance, StatePart::new));

    public static final Codec<BodyContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CORE_MAP_CODEC.forGetter(c -> new CorePart(
                    c.bodyUuid(), c.modelId(), c.textureId(), c.modelDisplayName(), c.buyerName(), c.customName(),
                    c.bindingCursed(), c.blackHoleMode(), c.lewdSpeechActive(), c.hollowBody(),
                    c.storedSlots(), c.specialSlot(), c.charmSlot(), c.chastitySlot(), c.nippleSlot()
            )),
            STATE_MAP_CODEC.forGetter(c -> new StatePart(
                    c.postTrainWeakUntil(), c.postTrainAfterglowUntil(),
                    c.climaxUntil(), c.climaxAmp(), c.slowUntil(), c.slowAmp(),
                    c.lewdnessPoints(), c.lewdnessTickProgress()
            ))
    ).apply(instance, (core, state) -> new BodyContents(
            core.bodyUuid(), core.modelId(), core.textureId(), core.modelDisplayName(), core.buyerName(), core.customName(),
            core.bindingCursed(), core.blackHoleMode(), core.lewdSpeechActive(), core.hollowBody(),
            core.storedSlots(), core.specialSlot(), core.charmSlot(), core.chastitySlot(), core.nippleSlot(),
            state.postTrainWeakUntil(), state.postTrainAfterglowUntil(),
            state.climaxUntil(), state.climaxAmp(), state.slowUntil(), state.slowAmp(),
            Math.max(0, Math.min(MAX_LEWDNESS_POINTS, state.lewdnessPoints())),
            Math.max(0, state.lewdnessTickProgress())
    )));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACK_LIST_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyContents> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, data.bodyUuid());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.modelId());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.textureId());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.modelDisplayName());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.buyerName());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.customName());
                buf.writeBoolean(data.bindingCursed());
                buf.writeVarInt(data.blackHoleMode());
                buf.writeBoolean(data.lewdSpeechActive());
                buf.writeBoolean(data.hollowBody());
                STACK_LIST_CODEC.encode(buf, data.storedSlots());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.specialSlot());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.charmSlot());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.chastitySlot());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.nippleSlot());
                buf.writeVarLong(data.postTrainWeakUntil());
                buf.writeVarLong(data.postTrainAfterglowUntil());
                buf.writeVarLong(data.climaxUntil());
                buf.writeVarInt(data.climaxAmp());
                buf.writeVarLong(data.slowUntil());
                buf.writeVarInt(data.slowAmp());
                buf.writeVarInt(data.lewdnessPoints());
                buf.writeVarInt(data.lewdnessTickProgress());
            },
            buf -> new BodyContents(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    STACK_LIST_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readVarLong(),
                    buf.readVarLong(),
                    buf.readVarLong(),
                    buf.readVarInt(),
                    buf.readVarLong(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    public static BodyContents createFresh(String modelId, String textureId, String modelDisplayName, String buyerName) {
        List<ItemStack> empty = new ArrayList<>(STORED_SIZE);
        for (int i = 0; i < STORED_SIZE; i++) {
            empty.add(ItemStack.EMPTY);
        }
        String tex = (textureId == null || textureId.isBlank()) ? "-" : textureId;
        return new BodyContents(UUID.randomUUID().toString(), modelId, tex, modelDisplayName, buyerName, "", false, 0, false, false, empty, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, 0L, 0L, 0L, 0, 0L, 0, 0, 0);
    }

    public boolean blackHoleActive() {
        return blackHoleMode > 0;
    }

    public int lewdnessLevel() {
        int clamped = Math.max(0, Math.min(MAX_LEWDNESS_POINTS, lewdnessPoints));
        return Math.min(MAX_LEWDNESS_LEVEL, clamped / POINTS_PER_LEWDNESS_LEVEL);
    }

    public int lewdnessPointsInCurrentLevel() {
        int clamped = Math.max(0, Math.min(MAX_LEWDNESS_POINTS, lewdnessPoints));
        if (clamped >= MAX_LEWDNESS_POINTS) return POINTS_PER_LEWDNESS_LEVEL;
        return clamped % POINTS_PER_LEWDNESS_LEVEL;
    }

    public String ensureUuid() {
        return (bodyUuid == null || bodyUuid.isBlank()) ? UUID.randomUUID().toString() : bodyUuid;
    }

    public String getEffectiveOverheadName() {
        if (customName != null && !customName.isBlank()) {
            return customName;
        }
        return buyerName;
    }

    public BodyContents withCustomName(String newCustomName) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, newCustomName == null ? "" : newCustomName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withBindingCursed(boolean cursed) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, cursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withBlackHoleMode(int mode) {
        int normalized = mode <= 0 ? 0 : com.example.ysmbody.item.BlackHoleTotemItem.normalizeMode(mode);
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, normalized, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withBlackHoleActive(boolean active) {
        return withBlackHoleMode(active ? 4 : 0);
    }

    public BodyContents withLewdSpeechActive(boolean active) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, active, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withHollowBody(boolean hollow) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollow, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withStoredSlots(List<ItemStack> newSlots) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, newSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withSpecialSlot(ItemStack newSpecial) {
        ItemStack safe = (newSpecial == null || newSpecial.isEmpty()) ? ItemStack.EMPTY : newSpecial.copy();
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, safe, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withCharmSlot(ItemStack newCharm) {
        ItemStack safe = (newCharm == null || newCharm.isEmpty()) ? ItemStack.EMPTY : newCharm.copy();
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, safe, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withChastitySlot(ItemStack newChastity) {
        ItemStack safe = (newChastity == null || newChastity.isEmpty()) ? ItemStack.EMPTY : newChastity.copy();
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, safe, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withNippleSlot(ItemStack newNipple) {
        ItemStack safe = (newNipple == null || newNipple.isEmpty()) ? ItemStack.EMPTY : newNipple.copy();
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, safe, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withPostTrainTimers(long weakUntil, long afterglowUntil) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, Math.max(0L, weakUntil), Math.max(0L, afterglowUntil), climaxUntil, climaxAmp, slowUntil, slowAmp, lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withBodyEffects(long newClimaxUntil, int newClimaxAmp, long newSlowUntil, int newSlowAmp) {
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, Math.max(0L, newClimaxUntil), Math.max(0, newClimaxAmp), Math.max(0L, newSlowUntil), Math.max(0, newSlowAmp), lewdnessPoints, lewdnessTickProgress);
    }

    public BodyContents withLewdness(int newPoints, int newTickProgress) {
        int clampedPts = Math.max(0, Math.min(MAX_LEWDNESS_POINTS, newPoints));
        int clampedTicks = clampedPts >= MAX_LEWDNESS_POINTS ? 0 : Math.max(0, newTickProgress);
        return new BodyContents(ensureUuid(), modelId, textureId, modelDisplayName, buyerName, customName, bindingCursed, blackHoleMode, lewdSpeechActive, hollowBody, storedSlots, specialSlot, charmSlot, chastitySlot, nippleSlot, postTrainWeakUntil, postTrainAfterglowUntil, climaxUntil, climaxAmp, slowUntil, slowAmp, clampedPts, clampedTicks);
    }
}
