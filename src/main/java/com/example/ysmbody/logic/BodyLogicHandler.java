package com.example.ysmbody.logic;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.ShopSavedData;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.block.LoveJuiceCollectorBlockEntity;
import com.example.ysmbody.entity.GoblinEntity;
import com.example.ysmbody.entity.HollowBodyEntity;
import com.example.ysmbody.entity.PodSeatEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ClarityCharmItem;
import com.example.ysmbody.item.ChastityKeyItem;
import com.example.ysmbody.item.ChastityLockItem;
import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.item.DildoItem;
import com.example.ysmbody.item.NippleBellClampsItem;
import com.example.ysmbody.item.LewdTotemItem;
import com.example.ysmbody.item.MysticTotemItem;
import com.example.ysmbody.menu.BodyStatusMenu;
import com.example.ysmbody.network.OpenArmorStandPosePayload;
import com.example.ysmbody.network.SyncArmorStandPayload;
import com.example.ysmbody.network.SyncBodyStatePayload;
import com.example.ysmbody.network.SyncShopStatePayload;
import com.example.ysmbody.network.SyncPostTrainStatePayload;
import com.example.ysmbody.network.UpdateArmorStandPosePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.example.ysmbody.entity.ClimaxArcherEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = YsmBodyMod.MODID)
public class BodyLogicHandler {
    private static final ResourceLocation SLIME_SCALE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "slime_scale");
    private static final ResourceLocation CLIMAX1_SLOW_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax1_slow");
    private static final ResourceLocation CLIMAX_IMMOBILIZE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_immobilize");
    private static final ResourceLocation CLIMAX_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_jump");
    private static final ResourceLocation CLIMAX_WEAKNESS_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_weakness");
    private static final ResourceLocation CLIMAX_FATIGUE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_fatigue");
    private static final ResourceLocation HEELS_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "heels_jump");
    private static final ResourceLocation HEELS_SPRINT_NEGATE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "heels_sprint_negate");
    private static final ResourceLocation POST_TRAIN_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "post_train_jump");
    private static final ResourceLocation LEWD_NO_EGG_IMMOBILIZE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "lewd_no_egg_immobilize");
    private static final ResourceLocation LEWD_NO_EGG_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "lewd_no_egg_jump");
    private static final DustParticleOptions PINK_CROTCH_GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.78F), 0.78F);
    private static final ThreadLocal<Boolean> INTERNAL_CLIMAX_ANNOUNCED = ThreadLocal.withInitial(() -> false);

    private record CachedBlackHoleTarget(int entityId, BlockPos podPos, int mode, long scanTick) {}
    private static final Map<UUID, CachedBlackHoleTarget> BLACK_HOLE_CACHE = new ConcurrentHashMap<>();

    public static void broadcastClimaxActionBar(ServerPlayer player, String reason, boolean intensified) {
        if (player == null || reason == null || reason.isBlank()) return;
        boolean inHollow = isWearingHollowBody(player);
        String name = inHollow ? player.getGameProfile().getName() : player.getDisplayName().getString();
        String msg;
        if (inHollow) {
            msg = intensified
                    ? ("§d§l" + name + "在空体怪体内因为" + reason + "而快感加剧♡")
                    : ("§d" + name + "在空体怪体内因为" + reason + "而高潮♡");
        } else {
            msg = intensified
                    ? ("§d§l" + name + "因为" + reason + "而快感加剧♡")
                    : ("§d" + name + "因为" + reason + "而高潮♡");
        }
        Component comp = Component.literal(msg);
        // 仅发送给高潮玩家本人，服务器里其他人看不到非本人的高潮提示
        player.displayClientMessage(comp, true);
    }

    public static boolean isSafeGroundPos(ServerLevel level, BlockPos feetPos) {
        if (level == null || feetPos == null) return false;
        if (feetPos.getY() <= level.getMinBuildHeight() + 2 || feetPos.getY() >= level.getMaxBuildHeight() - 2) {
            return false;
        }
        BlockPos belowPos = feetPos.below();
        BlockState belowState = level.getBlockState(belowPos);
        if (belowState.isAir() || !belowState.getFluidState().isEmpty()) {
            return false;
        }
        if (!belowState.isSolidRender(level, belowPos) && !belowState.canOcclude()) {
            return false;
        }
        if (belowState.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                || belowState.is(net.minecraft.world.level.block.Blocks.CACTUS)
                || belowState.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
                || belowState.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)
                || belowState.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE)) {
            return false;
        }
        BlockState atFeet = level.getBlockState(feetPos);
        BlockState atHead = level.getBlockState(feetPos.above());
        if (!atFeet.getFluidState().isEmpty() || !atHead.getFluidState().isEmpty()) {
            return false;
        }
        if (atFeet.is(net.minecraft.world.level.block.Blocks.FIRE) || atFeet.is(net.minecraft.world.level.block.Blocks.SOUL_FIRE)
                || atFeet.is(net.minecraft.world.level.block.Blocks.COBWEB)) {
            return false;
        }
        return !atFeet.blocksMotion() && !atHead.blocksMotion();
    }

    public static BlockPos findNearestSafeGround(ServerLevel level, BlockPos preferred) {
        if (level == null) return BlockPos.ZERO;
        BlockPos start = (preferred == null || preferred.equals(BlockPos.ZERO))
                ? level.getSharedSpawnPos()
                : preferred;
        int minY = level.getMinBuildHeight() + 3;
        int maxY = Math.min(level.getMaxBuildHeight() - 3, start.getY() + 12);
        int startY = Math.max(minY, Math.min(maxY, start.getY()));

        // Check around preferred position expanding radius up to 16 blocks
        for (int r = 0; r <= 16; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    int x = start.getX() + dx;
                    int z = start.getZ() + dz;
                    // Search vertically near startY first
                    for (int dy = 0; dy <= 10; dy++) {
                        int candY = startY + (dy % 2 == 0 ? dy / 2 : -(dy + 1) / 2);
                        if (candY < minY || candY > maxY) continue;
                        BlockPos cand = new BlockPos(x, candY, z);
                        if (isSafeGroundPos(level, cand)) {
                            return cand;
                        }
                    }
                }
            }
        }

        // Fallback to world spawn if available
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos safeSpawn = new BlockPos(spawn.getX(), Math.max(minY, spawn.getY()), spawn.getZ());
        if (isSafeGroundPos(level, safeSpawn)) {
            return safeSpawn;
        }

        // Last resort (e.g., over void in The End): place a small solid stone pad at safe height so the body is never lost in the void
        int padY = Math.max(minY, Math.min(80, start.getY() > minY ? start.getY() : 65));
        BlockPos center = new BlockPos(start.getX(), padY, start.getZ());
        level.getChunk(center.getX() >> 4, center.getZ() >> 4);
        for (int px = -1; px <= 1; px++) {
            for (int pz = -1; pz <= 1; pz++) {
                BlockPos floorPos = center.offset(px, -1, pz);
                if (level.getBlockState(floorPos).isAir() || !level.getBlockState(floorPos).getFluidState().isEmpty()) {
                    level.setBlock(floorPos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                }
                level.setBlock(center.offset(px, 0, pz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(center.offset(px, 1, pz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
        return center;
    }

    public static void preloadChunksAround(ServerLevel level, BlockPos center, int radiusChunks) {
        if (level == null || center == null) return;
        int r = Math.max(0, Math.min(3, radiusChunks));
        int baseCx = center.getX() >> 4;
        int baseCz = center.getZ() >> 4;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                level.getChunkSource().getChunk(
                        baseCx + dx,
                        baseCz + dz,
                        net.minecraft.world.level.chunk.status.ChunkStatus.FULL,
                        true
                );
            }
        }
    }

    public static void ensureChunkLoaded(ServerLevel level, BlockPos pos) {
        preloadChunksAround(level, pos, 1);
    }

    private static void feedCollectorBelowPodIfClimax(ServerPlayer player, int climaxLevel) {
        if (player == null) return;
        if (!(player.getVehicle() instanceof PodSeatEntity seat)) return;
        BlockPos podBasePos = seat.getPodPos();
        if (!(player.level().getBlockEntity(podBasePos) instanceof BodyPodBlockEntity podBe)) return;
        if (!podBe.isBrainwashPod() || !podBe.isTrainingActive()) return;
        if (player.level().getBlockEntity(podBasePos.below()) instanceof LoveJuiceCollectorBlockEntity collector) {
            String bodyKey = LoveJuiceCollectorBlockEntity.resolvePlayerBodyKey(player);
            String ownerName = LoveJuiceCollectorBlockEntity.resolvePlayerBodyOwnerName(player);
            collector.receiveClimaxFluid(climaxLevel, bodyKey, ownerName, getBodyLewdnessLevel(player) >= 24);
        }
    }

    public static boolean isLewdnessEligibleReason(String reason) {
        if (reason == null || reason.isBlank()) return false;
        return reason.contains("跳蛋")
                || reason.contains("假阴茎")
                || reason.contains("乳夹铃铛")
                || reason.contains("催情符")
                || reason.contains("洗脑舱");
    }

    public static void applyClimaxWithReason(ServerPlayer player, int duration, int amplifier,
                                             boolean ambient, boolean visible, boolean showIcon, String reason) {
        if (player == null || player.isSpectator()) return;
        if (!player.getData(YsmBodyMod.PLAYER_BODY).hasBody()) return;
        MobEffectInstance prev = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        int finalAmp = amplifier;
        if (finalAmp == 0 && (HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS))
                || getBodyLewdnessLevel(player) >= 17)) {
            finalAmp = 1;
        }
        boolean wasNone = (prev == null);
        boolean wasUpgraded = (prev != null && prev.getAmplifier() == 0 && finalAmp >= 1);
        boolean eligible = isLewdnessEligibleReason(reason);
        if (wasNone) {
            player.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness", eligible);
            incrementClimaxScore(player);
        } else if (eligible) {
            player.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness", true);
        }

        INTERNAL_CLIMAX_ANNOUNCED.set(true);
        UPGRADING_CLIMAX_GUARD.set(true);
        try {
            if (prev != null && prev.getAmplifier() != finalAmp) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
            player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, Math.max(1, duration), finalAmp, ambient, visible, showIcon));
        } finally {
            UPGRADING_CLIMAX_GUARD.set(false);
            INTERNAL_CLIMAX_ANNOUNCED.set(false);
        }

        if (wasNone) {
            broadcastClimaxActionBar(player, reason, false);
            feedCollectorBelowPodIfClimax(player, finalAmp >= 1 ? 2 : 1);
        } else if (wasUpgraded) {
            broadcastClimaxActionBar(player, reason, true);
            feedCollectorBelowPodIfClimax(player, 2);
        }
    }

    public static boolean hasLewdSpeech(Player player) {
        if (HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) {
            return true;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.lewdSpeechActive();
    }

    public static boolean hasSoulBinding(Player player) {
        return player.hasEffect(YsmBodyMod.SOUL_BINDING_EFFECT);
    }

    public static boolean isInTrainingPod(Player player) {
        if (player.getVehicle() instanceof PodSeatEntity seat) {
            if (player.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe) {
                return podBe.isTrainingActive();
            }
        }
        return false;
    }

    public static boolean hasPostTrainBinding(Player player) {
        // 已删除高潮/调教后不能脱离身体的设定
        return false;
    }

    public static int getBodyLewdnessLevel(Player player) {
        if (player == null) return 0;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return 0;
        if (att.getLiveLewdnessPoints() >= 0) {
            return Math.min(BodyContents.MAX_LEWDNESS_LEVEL, att.getLiveLewdnessPoints() / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
        }
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents == null ? 0 : contents.lewdnessLevel();
    }

    public static void flushDynamicBodyState(ServerPlayer player, boolean sendFullSync) {
        if (player == null) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;
        ItemStack eqBody = att.getEquippedBody();
        BodyContents bc = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
        if (bc == null) return;

        boolean changed = false;
        BodyContents cur = bc;

        int livePts = att.getLiveLewdnessPoints() >= 0 ? att.getLiveLewdnessPoints() : bc.lewdnessPoints();
        int pendingTicks = att.getPendingLewdnessTicks();
        if (livePts != bc.lewdnessPoints() || pendingTicks != bc.lewdnessTickProgress()) {
            cur = cur.withLewdness(livePts, pendingTicks);
            changed = true;
        }

        if (!cur.chastitySlot().isEmpty() && cur.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) {
            var lockData = ChastityLockItem.getData(cur.chastitySlot());
            if (lockData.storedClimaxTicks() != att.getStoredClimaxTicks()) {
                ItemStack lockCopy = cur.chastitySlot().copy();
                ChastityLockItem.setData(lockCopy, lockData.withStoredTicks(att.getStoredClimaxTicks()));
                cur = cur.withChastitySlot(lockCopy);
                changed = true;
            }
        }

        if (att.getLiveDildoChance() >= 0 && !cur.specialSlot().isEmpty() && cur.specialSlot().getItem() instanceof DildoItem) {
            if (DildoItem.getCurrentChance(cur.specialSlot()) != att.getLiveDildoChance()) {
                ItemStack dildoCopy = cur.specialSlot().copy();
                DildoItem.setCurrentChance(dildoCopy, att.getLiveDildoChance());
                cur = cur.withSpecialSlot(dildoCopy);
                changed = true;
            }
        }

        if (att.getLiveBellChance() >= 0 && !cur.nippleSlot().isEmpty() && cur.nippleSlot().getItem() instanceof NippleBellClampsItem) {
            if (NippleBellClampsItem.getCurrentChance(cur.nippleSlot()) != att.getLiveBellChance()) {
                ItemStack bellCopy = cur.nippleSlot().copy();
                NippleBellClampsItem.setCurrentChance(bellCopy, att.getLiveBellChance());
                cur = cur.withNippleSlot(bellCopy);
                changed = true;
            }
        }

        if (changed) {
            ItemStack updatedBody = eqBody.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), cur);
            att.setEquippedBody(updatedBody);
            if (sendFullSync) {
                syncPlayerState(player);
            }
        }
    }

    public static boolean hasAnyEggEquipped(Player player) {
        return getActiveEggData(player) != null;
    }

    public static boolean hasHolyWaterUnlock(Player player) {
        if (player == null) return false;
        return player.getData(YsmBodyMod.PLAYER_BODY).getHolyWaterUnlockTicks() > 0;
    }

    public static void addBodyLewdnessPoints(ServerPlayer player, int pts) {
        if (player == null || pts <= 0) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;
        ItemStack eqBody = att.getEquippedBody();
        BodyContents bc = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
        if (bc == null) return;
        int curPts = att.getLiveLewdnessPoints() >= 0 ? att.getLiveLewdnessPoints() : bc.lewdnessPoints();
        if (curPts >= BodyContents.MAX_LEWDNESS_POINTS) return;
        int oldLv = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, curPts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
        int newPts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, curPts + pts);
        att.setLiveLewdnessPoints(newPts);
        syncPostTrainState(player);
        int newLv = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, newPts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
        if (newLv > oldLv) {
            flushDynamicBodyState(player, false);
            player.sendSystemMessage(Component.literal(
                    "§d[身体淫乱度] 当前身体淫乱度提升至 Lv." + newLv
                            + (newLv >= BodyContents.MAX_LEWDNESS_LEVEL ? " (已满级)" : "")
            ));
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
    }

    public static boolean hasClimaxClarityCharm(Player player) {
        if (player == null) return false;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return false;
        return (!contents.charmSlot().isEmpty() && contents.charmSlot().getItem() instanceof ClarityCharmItem)
                || (!contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof ClarityCharmItem);
    }

    public static boolean hasLewdnessClarityCharm(Player player) {
        if (player == null) return false;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return false;
        if (!contents.charmSlot().isEmpty() && contents.charmSlot().getItem() instanceof ClarityCharmItem c && c.blocksLewdnessGain()) {
            return true;
        }
        return !contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof ClarityCharmItem c2 && c2.blocksLewdnessGain();
    }

    public static boolean hasEquippedChastityLock(Player player) {
        if (player == null) return false;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && !contents.chastitySlot().isEmpty() && contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get());
    }

    public static void storeClimaxInChastityLock(ServerPlayer player, int rawTicks) {
        if (player == null || rawTicks <= 0) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;
        ItemStack eqBody = att.getEquippedBody();
        BodyContents contents = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.chastitySlot().isEmpty() || !contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) return;

        int maxStored = getChastityMaxStoredTicks(player);
        int newStored = att.getStoredClimaxTicks() + rawTicks;
        if (newStored > maxStored) {
            // 超过上限（默认5分钟，Lv.23为10分钟）：原地高潮，储存清零
            att.setStoredClimaxTicks(0);
            ItemStack lockStack = contents.chastitySlot().copy();
            ChastityLockItem.setData(lockStack, ChastityLockItem.getData(lockStack).withStoredTicks(0));
            ItemStack updatedBody = eqBody.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withChastitySlot(lockStack));
            att.setEquippedBody(updatedBody);
            syncPlayerState(player);
            int maxMins = maxStored / 1200;
            player.displayClientMessage(Component.literal("§d§l粉色贞操带储存已超" + maxMins + "分钟上限，快感爆发并原地高潮♡"), true);
            player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 300, 1, false, true, true));
        } else {
            att.setStoredClimaxTicks(newStored);
            syncPostTrainState(player);
        }
    }

    public static boolean tryUnlockChastityLockWithItem(ServerPlayer player, ItemStack keyStack) {
        if (player == null || keyStack == null || !keyStack.is(YsmBodyMod.CHASTITY_KEY.get())) return false;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        ItemStack eqBody = att.getEquippedBody();
        BodyContents contents = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.chastitySlot().isEmpty() || !contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) return false;

        ItemStack lockStack = contents.chastitySlot().copy();
        var lockData = ChastityLockItem.getData(lockStack);
        if (!ChastityKeyItem.canUseWithLock(keyStack, lockData.keyId())) {
            player.displayClientMessage(Component.literal("§c这把贞操带钥匙与当前粉色贞操带不匹配！"), true);
            return false;
        }
        String boundId = lockData.keyId().isEmpty() ? ChastityKeyItem.getOrCreateKeyId(keyStack) : lockData.keyId();
        if (ChastityKeyItem.getKeyId(keyStack).isEmpty()) {
            keyStack.set(YsmBodyMod.CHASTITY_KEY_ID.get(), boundId);
        }

        if (!lockData.locked()) {
            // 未上锁 -> 使用钥匙锁上贞操带（不可主动穿脱，且体内玩具无法取出）
            ChastityLockItem.setData(lockStack, lockData.withKeyId(boundId).withLocked(true));
            ItemStack updatedBody = eqBody.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withChastitySlot(lockStack));
            att.setEquippedBody(updatedBody);
            syncPlayerState(player);
            player.displayClientMessage(Component.literal("§d已使用贞操带钥匙锁上粉色贞操带（当前无法自行脱下）"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 1.0F, 0.9F);
            return true;
        }

        // 已上锁 -> 解锁贞操带，但贞操带以未上锁状态留在玩家体内而不是消失
        int totalReleaseTicks = Math.max(att.getStoredClimaxTicks(), lockData.storedClimaxTicks());
        att.setStoredClimaxTicks(0);
        ChastityLockItem.setData(lockStack, lockData.withKeyId(boundId).withStoredTicks(0).withLocked(false));

        ItemStack updatedBody = eqBody.copy();
        updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withChastitySlot(lockStack));
        att.setEquippedBody(updatedBody);
        syncPlayerState(player);

        if (totalReleaseTicks > 0) {
            att.setChastityReleaseTicks(totalReleaseTicks);
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, totalReleaseTicks, 1, false, true, true));
            player.displayClientMessage(Component.literal("§d§l粉色贞操带已解锁（仍留在体内）！储存的 " + (totalReleaseTicks / 20) + " 秒高潮立即爆发（高潮II）♡"), true);
        } else {
            player.displayClientMessage(Component.literal("§d粉色贞操带已解锁（已转为未上锁状态留在体内）"), true);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 1.0F, 1.2F);
        return true;
    }

    public static int getChastityMaxStoredTicks(Player player) {
        return getBodyLewdnessLevel(player) >= 23
                ? com.example.ysmbody.data.ChastityLockData.MAX_STORED_TICKS_ENHANCED
                : com.example.ysmbody.data.ChastityLockData.MAX_STORED_TICKS;
    }

    public static int getToyClimaxBonusTicks(int lewdLv) {
        if (lewdLv >= 20) return 300; // Lv.20: +15s
        if (lewdLv >= 7) return 100;  // Lv.7: +5s
        return 0;
    }

    @org.jetbrains.annotations.Nullable
    public static GoblinEntity findGoblinOnPlayer(ServerPlayer player) {
        if (player == null) return null;
        ServerLevel srvLevel = player.serverLevel();
        List<GoblinEntity> goblins = srvLevel.getEntitiesOfClass(
                GoblinEntity.class,
                player.getBoundingBox().inflate(6.0),
                g -> g.isAlive()
                        && g.getHostEntityId() == player.getId()
                        && (g.getGoblinState() == GoblinEntity.STATE_CLINGING_PLAYER
                        || g.getGoblinState() == GoblinEntity.STATE_CONTROLLING_PLAYER)
        );
        return goblins.isEmpty() ? null : goblins.get(0);
    }

    public static boolean isGoblinControlling(Player player) {
        if (player == null) return false;
        if (player instanceof ServerPlayer sp) {
            GoblinEntity g = findGoblinOnPlayer(sp);
            return g != null && g.getGoblinState() == GoblinEntity.STATE_CONTROLLING_PLAYER;
        }
        return player.getData(YsmBodyMod.PLAYER_BODY).getGoblinControlState() == 2;
    }

    public static boolean cannotLeaveBody(Player player) {
        if (hasBindingCurse(player) || isInTrainingPod(player) || hasPostTrainBinding(player)) {
            return true;
        }
        // 被哥布林接管身体控制权时，允许玩家脱离身体反击（除非被神秘图腾诅咒或在洗脑舱中）
        if (isGoblinControlling(player)) {
            return false;
        }
        return hasSoulBinding(player)
                || (getBodyLewdnessLevel(player) >= 21 && player.hasEffect(YsmBodyMod.CLIMAX_EFFECT));
    }

    public static void syncPostTrainState(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        int livePts = att.getLiveLewdnessPoints();
        if (livePts < 0 && att.hasBody()) {
            BodyContents bc = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (bc != null) livePts = bc.lewdnessPoints();
        }
        GoblinEntity g = findGoblinOnPlayer(player);
        int goblinState = 0;
        if (g != null) {
            goblinState = (g.getGoblinState() == GoblinEntity.STATE_CONTROLLING_PLAYER) ? 2 : 1;
        }
        att.setGoblinControlState(goblinState);
        PacketDistributor.sendToPlayer(player, new SyncPostTrainStatePayload(
                att.getPostTrainWeakTicks(),
                att.getPostTrainAfterglowTicks(),
                att.getLewdArousal(),
                att.getHolyWaterUnlockTicks(),
                livePts,
                att.getStoredClimaxTicks(),
                att.getFixedDildoPosLong(),
                goblinState
        ));
    }

    public static boolean isVanillaMonsterSpawnAllowed(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos) {
        if (level == null || pos == null) return false;
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return false;
        var biomeHolder = level.getBiome(pos);
        if (biomeHolder.is(net.neoforged.neoforge.common.Tags.Biomes.IS_MUSHROOM)
                || biomeHolder.is(net.minecraft.world.level.biome.Biomes.MUSHROOM_FIELDS)
                || biomeHolder.is(net.minecraft.world.level.biome.Biomes.DEEP_DARK)
                || biomeHolder.is(net.minecraft.world.level.biome.Biomes.THE_VOID)) {
            return false;
        }
        // 确保该群系在原版会自然刷新至少一种原版敌对怪物，避免在任何不刷怪群系生成
        boolean hasVanillaMonster = false;
        for (var spawner : biomeHolder.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap()) {
            ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(spawner.type);
            if (typeId != null && "minecraft".equals(typeId.getNamespace())) {
                hasVanillaMonster = true;
                break;
            }
        }
        if (!hasVanillaMonster) return false;
        if (!level.getFluidState(pos).isEmpty()) return false;
        net.minecraft.world.level.block.state.BlockState below = level.getBlockState(pos.below());
        if (below.is(Blocks.BEDROCK) || below.is(Blocks.BARRIER)
                || !below.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
            return false;
        }
        return true;
    }

    public static boolean isWearingHollowBody(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.hollowBody();
    }

    public static boolean isHollowAbsorbClimaxSafe(Player player) {
        return player != null
                && player.getPersistentData().getBoolean("YsmHollowAbsorbClimaxSafe")
                && player.hasEffect(YsmBodyMod.CLIMAX_EFFECT);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMobChangeTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (!(newTarget instanceof Player targetPlayer)) return;
        // 刚被空体怪吸进身体高潮期间，不会成为任何怪物的攻击目标，直到高潮结束
        if (isHollowAbsorbClimaxSafe(targetPlayer)) {
            event.setCanceled(true);
            return;
        }
        // 在空体怪身体里的玩家不再成为空体怪的攻击目标
        if (event.getEntity() instanceof HollowBodyEntity && isWearingHollowBody(targetPlayer)) {
            event.setCanceled(true);
        }
    }

    public static boolean hasBindingCurse(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.bindingCursed();
    }

    public static boolean hasNippleBellClamps(Player player) {
        if (player == null) return false;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && !contents.nippleSlot().isEmpty()
                && contents.nippleSlot().getItem() instanceof NippleBellClampsItem;
    }

    public static void playNippleBellSound(ServerLevel level, ServerPlayer player, float volScale) {
        if (level == null || player == null) return;
        double chestY = player.getY() + (player.isShiftKeyDown() ? 0.95 : 1.18);
        float pitch = 0.93F + level.random.nextFloat() * 0.15F;
        level.playSound(null, player.getX(), chestY, player.getZ(),
                YsmBodyMod.NIPPLE_BELL_SOUND.get(), SoundSource.PLAYERS, 0.65F * volScale, pitch);
    }

    public static void mountFixedDildo(ServerPlayer player, BlockPos pos) {
        if (player == null || pos == null) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) {
            player.displayClientMessage(Component.literal("§c史莱姆形态无法使用固定假阴茎，请先进入一具身体"), true);
            return;
        }
        if (player.getVehicle() instanceof PodSeatEntity) return;
        att.setFixedDildoPosLong(pos.asLong());
        player.getPersistentData().putInt("YsmFixedDildoChance", 2);
        player.setShiftKeyDown(false);
        player.setPose(net.minecraft.world.entity.Pose.STANDING);
        player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        syncPostTrainState(player);
        player.serverLevel().playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.55F, 1.30F);
        player.displayClientMessage(Component.literal("§d已站上固定假阴茎：下蹲即可蹲起使用，按跳跃键离开"), true);
    }

    public static void leaveFixedDildo(ServerPlayer player, boolean giveHop) {
        if (player == null) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.isOnFixedDildo()) return;
        att.clearFixedDildo();
        player.getPersistentData().putInt("YsmFixedDildoChance", 2);
        syncPostTrainState(player);
        if (giveHop) {
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x, Math.max(vel.y, 0.36), vel.z);
            player.hurtMarked = true;
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.45F, 1.15F);
        }
        player.displayClientMessage(Component.literal("§7已离开固定假阴茎"), true);
    }

    public static void releasePlayersOnFixedDildo(Level level, BlockPos pos) {
        if (level == null || pos == null || level.getServer() == null) return;
        long targetLong = pos.asLong();
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            if (sp.level() == level) {
                PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
                if (att.getFixedDildoPosLong() == targetLong) {
                    leaveFixedDildo(sp, false);
                }
            }
        }
    }

    public static RemoteEggData getActiveEggData(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return null;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return null;

        RemoteEggData specialData = null;
        ItemStack special = contents.specialSlot();
        if (!special.isEmpty()) {
            if (special.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                specialData = new RemoteEggData("", true, false, 2, false);
            } else if (special.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || special.is(YsmBodyMod.VIBRATING_DILDO.get())) {
                RemoteEggData data = special.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                if (data != null && data.enabled()) {
                    specialData = data;
                }
            }
        }

        RemoteEggData nippleData = null;
        ItemStack nipple = contents.nippleSlot();
        if (!nipple.isEmpty() && nipple.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
            RemoteEggData data = nipple.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (data != null && data.enabled()) {
                nippleData = data;
            }
        }

        if (specialData == null) return nippleData;
        if (nippleData == null) return specialData;
        if (nippleData.aphrodisiac() && !specialData.aphrodisiac()) return nippleData;
        if (specialData.aphrodisiac() && !nippleData.aphrodisiac()) return specialData;
        return nippleData.clampedGear() > specialData.clampedGear() ? nippleData : specialData;
    }

    public static boolean hasEquippedVibratorEgg(Player player) {
        return getActiveEggData(player) != null;
    }

    public static int getEquippedCharmLevel(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return 0;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return 0;
        if (!contents.charmSlot().isEmpty() && contents.charmSlot().getItem() instanceof AphrodisiacCharmItem charm) {
            return charm.getClimaxLevel();
        }
        if (!contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof AphrodisiacCharmItem charm) {
            return charm.getClimaxLevel();
        }
        return 0;
    }

    public static float getWearerBuzzVolume(int gear) {
        return switch (gear) {
            case 1 -> 0.03F;
            case 3 -> 0.20F;
            default -> 0.09F;
        };
    }

    public static void stopBuzzSoundAround(ServerPlayer player) {
        if (player == null) return;
        ServerLevel srvLevel = player.serverLevel();
        ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                SoundEvents.BEE_LOOP.getLocation(),
                SoundSource.PLAYERS
        );
        ClientboundStopSoundPacket stopAmbient = new ClientboundStopSoundPacket(
                SoundEvents.BEE_LOOP.getLocation(),
                SoundSource.AMBIENT
        );
        for (ServerPlayer listener : srvLevel.players()) {
            if (listener == player || listener.distanceToSqr(player) <= 36.0) {
                listener.connection.send(stopPlayers);
                listener.connection.send(stopAmbient);
            }
        }
    }

    private static boolean tryUnbindTotemStack(ItemStack stack, String bodyUuid) {
        if (stack == null || stack.isEmpty()) return false;
        boolean isTotem = stack.is(YsmBodyMod.MYSTIC_TOTEM.get())
                || stack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get())
                || stack.is(YsmBodyMod.LEWD_TOTEM.get());
        if (!isTotem) return false;
        TotemBindingData binding = stack.get(YsmBodyMod.TOTEM_BINDING.get());
        if (binding == null || !binding.isBound() || !bodyUuid.equals(binding.boundBodyUuid())) {
            return false;
        }
        stack.remove(YsmBodyMod.TOTEM_BINDING.get());
        if (stack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get())) {
            BlackHoleTotemItem.updateTotemDisplayName(stack, null);
        } else {
            stack.remove(DataComponents.CUSTOM_NAME);
        }
        return true;
    }

    private static boolean unbindTotemsInsideBodyStack(ItemStack bodyStack, String bodyUuid) {
        if (bodyStack == null || bodyStack.isEmpty() || !bodyStack.is(YsmBodyMod.BODY_SHELL.get())) return false;
        BodyContents c = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c == null) return false;
        boolean changed = false;
        List<ItemStack> slots = new ArrayList<>(c.storedSlots());
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i).copy();
            if (tryUnbindTotemStack(s, bodyUuid)) {
                slots.set(i, s);
                changed = true;
            }
        }
        ItemStack spec = c.specialSlot().copy();
        if (tryUnbindTotemStack(spec, bodyUuid)) {
            changed = true;
        }
        if (changed) {
            bodyStack.set(YsmBodyMod.BODY_CONTENTS.get(), c.withStoredSlots(slots).withSpecialSlot(spec));
        }
        return changed;
    }

    public static void unbindAllTotemsForBody(MinecraftServer server, String bodyUuid) {
        if (server == null || bodyUuid == null || bodyUuid.isBlank()) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean changed = false;
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                    changed = true;
                }
            }
            var ender = sp.getEnderChestInventory();
            for (int i = 0; i < ender.getContainerSize(); i++) {
                ItemStack st = ender.getItem(i);
                if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                    changed = true;
                }
            }
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack eq = att.getEquippedBody().copy();
                if (unbindTotemsInsideBodyStack(eq, bodyUuid)) {
                    att.setEquippedBody(eq);
                    syncPlayerState(sp);
                    changed = true;
                }
            }
            if (changed) {
                sp.inventoryMenu.broadcastChanges();
            }
        }
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof ItemEntity itemEnt) {
                    ItemStack st = itemEnt.getItem();
                    if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        itemEnt.setItem(st);
                    }
                } else if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    if (unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        bodyEnt.setBodyStack(st);
                    }
                } else if (entity instanceof ArmorStand stand) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        ItemStack st = stand.getItemBySlot(slot);
                        if (tryUnbindTotemStack(st, bodyUuid)) {
                            stand.setItemSlot(slot, st);
                        }
                    }
                } else if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame) {
                    ItemStack st = frame.getItem().copy();
                    if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        frame.setItem(st, false);
                    }
                }
            }
        }
    }

    public static void syncBoundBlackHoleModeAcrossServer(MinecraftServer server, String bodyUuid, int newMode) {
        if (server == null || bodyUuid == null || bodyUuid.isBlank()) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean changed = false;
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents c = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                    ItemStack updated = body.copy();
                    updated.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                    att.setEquippedBody(updated);
                    changed = true;
                }
            }
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.is(YsmBodyMod.BODY_SHELL.get())) {
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        changed = true;
                    }
                }
            }
            if (changed) {
                syncPlayerState(sp);
                sp.inventoryMenu.broadcastChanges();
            }
        }
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        bodyEnt.setBodyStack(st);
                    }
                } else if (entity instanceof ArmorStand stand && stand.getPersistentData().contains("YsmBodyItem")) {
                    ItemStack st = ItemStack.parseOptional(lvl.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        stand.getPersistentData().put("YsmBodyItem", st.save(lvl.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, st, anim, frame);
                    }
                }
            }
        }
    }

    public static int getRandomCooldownForGear(ServerLevel level, int gear) {
        return getRandomCooldownForGear(level, gear, 0);
    }

    public static int getRandomCooldownForGear(ServerLevel level, int gear, int lewdLv) {
        int base = switch (gear) {
            // Gear 1: 3 - 5 minutes (3600 - 6000 ticks)
            case 1 -> 3600 + level.random.nextInt(2401);
            // Gear 3: within 30 seconds (1 - 600 ticks)
            case 3 -> 1 + level.random.nextInt(600);
            // Gear 2: 30 seconds - 3 minutes (600 - 3600 ticks)
            default -> 600 + level.random.nextInt(3001);
        };
        if (lewdLv >= 1) {
            return Math.max(1, (int) (base * 0.90F));
        }
        return base;
    }

    public static void syncLinkedRemoteEggAcrossServer(MinecraftServer server, RemoteEggData updatedData) {
        if (server == null || updatedData == null || !updatedData.isBound()) return;
        String targetUuid = updatedData.linkUuid();

        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean playerChanged = false;

            // 1. Check player's currently equipped body's special & nipple accessory slots
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                boolean matchedEquipped = false;
                if (contents != null) {
                    BodyContents updatedContents = contents;
                    if (!contents.specialSlot().isEmpty()
                            && (contents.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || contents.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get()))) {
                        RemoteEggData cur = contents.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                        if (cur != null && targetUuid.equals(cur.linkUuid())) {
                            ItemStack newEgg = contents.specialSlot().copy();
                            newEgg.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                            updatedContents = updatedContents.withSpecialSlot(newEgg);
                            matchedEquipped = true;
                        }
                    }
                    if (!contents.nippleSlot().isEmpty()
                            && contents.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
                        RemoteEggData cur = contents.nippleSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                        if (cur != null && targetUuid.equals(cur.linkUuid())) {
                            ItemStack newBell = contents.nippleSlot().copy();
                            newBell.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                            updatedContents = updatedContents.withNippleSlot(newBell);
                            matchedEquipped = true;
                        }
                    }
                    if (matchedEquipped) {
                        ItemStack newBody = body.copy();
                        newBody.set(YsmBodyMod.BODY_CONTENTS.get(), updatedContents);
                        att.setEquippedBody(newBody);
                        playerChanged = true;

                        stopBuzzSoundAround(sp);
                        if (!updatedData.aphrodisiac()) {
                            MobEffectInstance cInst = sp.getEffect(YsmBodyMod.CLIMAX_EFFECT);
                            if (cInst != null && cInst.getAmplifier() >= 1) {
                                sp.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                            }
                        }
                        if (!updatedData.enabled() && getActiveEggData(sp) == null) {
                            att.setClimaxCooldownTicks(-1);
                            att.setEggClimaxSustained(false);
                            sp.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                        }
                    }
                }
            }

            // 2. Check player's inventory (loose Remote Egg or BodyShell containing the Remote Egg)
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (updateEggInItemStack(st, targetUuid, updatedData)) {
                    playerChanged = true;
                }
            }
            if (updateEggInItemStack(sp.containerMenu.getCarried(), targetUuid, updatedData)) {
                playerChanged = true;
            }

            if (playerChanged) {
                syncPlayerState(sp);
                if (sp.containerMenu instanceof BodyStatusMenu bsm) {
                    bsm.refreshFromAttachment();
                    bsm.broadcastChanges();
                } else {
                    sp.inventoryMenu.broadcastChanges();
                }
            }
        }

        // 3. Also check dropped BodyEntity and ArmorStand entities in all loaded levels
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    if (updateEggInItemStack(st, targetUuid, updatedData)) {
                        bodyEnt.setBodyStack(st);
                        if (!updatedData.enabled()) {
                            ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                                    SoundEvents.BEE_LOOP.getLocation(),
                                    SoundSource.PLAYERS
                            );
                            for (ServerPlayer listener : lvl.players()) {
                                if (listener.distanceToSqr(bodyEnt) <= 36.0) {
                                    listener.connection.send(stopPlayers);
                                }
                            }
                        }
                    }
                } else if (entity instanceof ArmorStand stand && stand.getPersistentData().contains("YsmBodyItem")) {
                    ItemStack st = ItemStack.parseOptional(lvl.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    if (updateEggInItemStack(st, targetUuid, updatedData)) {
                        stand.getPersistentData().put("YsmBodyItem", st.save(lvl.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, st, anim, frame);
                    }
                } else if (entity instanceof GoblinEntity goblin && goblin.isAlive() && !goblin.getPossessedBodyStack().isEmpty()) {
                    ItemStack st = goblin.getPossessedBodyStack().copy();
                    if (updateEggInItemStack(st, targetUuid, updatedData)) {
                        goblin.setPossessedBodyStack(st);
                        goblin.onRemoteToyUpdated(updatedData);
                        if (!updatedData.enabled()) {
                            ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                                    SoundEvents.BEE_LOOP.getLocation(),
                                    SoundSource.PLAYERS
                            );
                            for (ServerPlayer listener : lvl.players()) {
                                if (listener.distanceToSqr(goblin) <= 36.0) {
                                    listener.connection.send(stopPlayers);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean updateEggInItemStack(ItemStack stack, String targetUuid, RemoteEggData updatedData) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())
                || stack.is(YsmBodyMod.VIBRATING_DILDO.get())
                || stack.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
            RemoteEggData cur = stack.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (cur != null && targetUuid.equals(cur.linkUuid())) {
                stack.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                return true;
            }
        } else if (stack.is(YsmBodyMod.BODY_SHELL.get())) {
            BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                boolean changed = false;
                BodyContents curC = contents;
                if (!curC.specialSlot().isEmpty()
                        && (curC.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || curC.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get()))) {
                    RemoteEggData cur = curC.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                    if (cur != null && targetUuid.equals(cur.linkUuid())) {
                        ItemStack newEgg = curC.specialSlot().copy();
                        newEgg.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                        curC = curC.withSpecialSlot(newEgg);
                        changed = true;
                    }
                }
                if (!curC.nippleSlot().isEmpty()
                        && curC.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
                    RemoteEggData cur = curC.nippleSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                    if (cur != null && targetUuid.equals(cur.linkUuid())) {
                        ItemStack newBell = curC.nippleSlot().copy();
                        newBell.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                        curC = curC.withNippleSlot(newBell);
                        changed = true;
                    }
                }
                if (changed) {
                    stack.set(YsmBodyMod.BODY_CONTENTS.get(), curC);
                    return true;
                }
            }
        }
        return false;
    }

    public static void playBlackHoleAbsorbSound(ServerPlayer player) {
        // Wet, tight, erotic suction & slurp sound combination when a black-hole body sucks in a slime player
        player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 1.25F, 1.15F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.15F, 1.38F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1.35F, 0.82F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 1.0F, 0.90F);
    }

    public static void playEnterBodySlimeSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.0F, 1.35F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.85F, 1.45F);
    }

    public static void playDetachBodySlimeSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.1F, 0.72F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 0.85F);
    }

    @SubscribeEvent
    public static void onRegisterBrewing(RegisterBrewingRecipesEvent event) {
        // Awkward Potion + Slime Ball -> Personality Excretion Potion
        event.getBuilder().addMix(Potions.AWKWARD, Items.SLIME_BALL, YsmBodyMod.PERSONALITY_EXCRETION_POTION);
        // Personality Excretion Potion + Fermented Spider Eye -> Prank Personality Excretion Potion (no blockage)
        event.getBuilder().addMix(YsmBodyMod.PERSONALITY_EXCRETION_POTION, Items.FERMENTED_SPIDER_EYE, YsmBodyMod.PRANK_EXCRETION_POTION);
        // Awkward Potion + Pink Dye -> Aphrodisiac Potion 1 (30s Climax I)
        event.getBuilder().addMix(Potions.AWKWARD, Items.PINK_DYE, YsmBodyMod.APHRODISIAC_POTION_1);
        // Aphrodisiac Potion 1 + Glowstone Dust -> Aphrodisiac Potion 2 (30s Climax II)
        event.getBuilder().addMix(YsmBodyMod.APHRODISIAC_POTION_1, Items.GLOWSTONE_DUST, YsmBodyMod.APHRODISIAC_POTION_2);
        // Holy Water & Custom Holy Water upgrades (Redstone = 2 min duration, Glowstone Dust = Level II potency)
        event.getBuilder().addRecipe(new com.example.ysmbody.recipe.HolyWaterBrewingRecipe());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onModEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null) return;

        // 2. 史莱姆形态免疫高潮效果
        if (inst.is(YsmBodyMod.CLIMAX_EFFECT)) {
            PlayerBodyAttachment pAtt = player.getData(YsmBodyMod.PLAYER_BODY);
            if (!pAtt.hasBody()) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                return;
            }
            if (hasEquippedChastityLock(player) && pAtt.getChastityReleaseTicks() <= 0) {
                int dur = Math.max(1, inst.getDuration());
                if (inst.getAmplifier() <= 0) {
                    // 高潮1不会生效，时间不会消失而是储存进贞操锁
                    storeClimaxInChastityLock(player, dur);
                    event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                    return;
                } else {
                    // 高潮2变成高潮1且时间减半，另一半时间储存进贞操锁
                    int half = Math.max(1, dur / 2);
                    storeClimaxInChastityLock(player, Math.max(1, dur - half));
                    event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                    player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, half, 0, inst.isAmbient(), inst.isVisible(), inst.showIcon()));
                    return;
                }
            }
        }

        // 处于无法离体状态时受到非本人投掷的人格排泄/恶作剧人格排泄药水影响，不发送“药水好像对这具身体没有作用”提示
        if (inst.getEffect().equals(YsmBodyMod.EXCRETION_EFFECT) || inst.getEffect().equals(YsmBodyMod.PRANK_EXCRETION_EFFECT)) {
            boolean selfCaused = false;
            net.minecraft.world.entity.Entity directSource = null;
            try {
                var m = event.getClass().getMethod("getEffectSource");
                Object res = m.invoke(event);
                if (res instanceof net.minecraft.world.entity.Entity ent) {
                    directSource = ent;
                }
            } catch (Throwable ignored) {
            }
            if (directSource instanceof net.minecraft.world.entity.projectile.ThrownPotion thrown) {
                selfCaused = player.equals(thrown.getOwner());
            } else if (directSource instanceof net.minecraft.world.entity.AreaEffectCloud cloud) {
                selfCaused = player.equals(cloud.getOwner());
            } else if (directSource != null) {
                selfCaused = player.equals(directSource);
            }
            if (cannotLeaveBody(player) && selfCaused) {
                player.sendSystemMessage(Component.translatable("message.ysmbody.excretion_cursed_ineffective").withStyle(ChatFormatting.DARK_PURPLE));
            }
        }
    }

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.MILK_BUCKET)) {
            RemoteEggData egg = getActiveEggData(player);
            if (egg != null && getBodyLewdnessLevel(player) < 8) {
                int slowAmp = egg.clampedGear() - 1;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, true));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffectInstance() == null) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getCure() == net.neoforged.neoforge.common.EffectCures.MILK) {
            if (event.getEffect().equals(YsmBodyMod.CLIMAX_EFFECT)
                    || event.getEffect().equals(YsmBodyMod.SOUL_BINDING_EFFECT)
                    || event.getEffect().equals(YsmBodyMod.BLOCKAGE_EFFECT)) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN)) {
            RemoteEggData egg = getActiveEggData(player);
            if (egg != null && getBodyLewdnessLevel(player) < 8) {
                player.server.execute(() -> {
                    RemoteEggData curEgg = getActiveEggData(player);
                    if (curEgg != null && player.getData(YsmBodyMod.PLAYER_BODY).hasBody() && getBodyLewdnessLevel(player) < 8) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, curEgg.clampedGear() - 1, true, false, true));
                    }
                });
            }
        }
    }

    public static boolean isBlackHoleEjecting(ServerPlayer player) {
        return player != null && player.getPersistentData().getInt("YsmBlackHoleEjectTicks") > 0;
    }

    public static void enterBody(ServerPlayer player, ItemStack bodyStack) {
        if (bodyStack == null || bodyStack.isEmpty()) return;
        if (player.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
            player.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
            return;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) return;

        ItemStack bodySingle = bodyStack.copyWithCount(1);
        BodyContents contents = bodySingle.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
            bodySingle.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
        }

        loadBodySlotsIntoPlayer(player, contents);
        att.setEquippedBody(bodySingle);
        att.setClimaxCooldownTicks(-1);
        att.setCharmClimaxActive(false);
        att.setEggClimaxSustained(false);
        att.setPendingLewdnessTicks(contents.lewdnessTickProgress());
        att.setLiveLewdnessPoints(contents.lewdnessPoints());
        att.setLiveDildoChance((!contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof DildoItem)
                ? DildoItem.getCurrentChance(contents.specialSlot()) : -1);
        att.setLiveBellChance((!contents.nippleSlot().isEmpty() && contents.nippleSlot().getItem() instanceof NippleBellClampsItem)
                ? NippleBellClampsItem.getCurrentChance(contents.nippleSlot()) : -1);
        att.clearFixedDildo();
        att.setStoredClimaxTicks((!contents.chastitySlot().isEmpty() && contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get()))
                ? ChastityLockItem.getData(contents.chastitySlot()).storedClimaxTicks() : 0);
        BLACK_HOLE_CACHE.remove(player.getUUID());
        player.getPersistentData().putInt("YsmLewdReabsorbTicks", 0);
        player.getPersistentData().putInt("YsmLewdReabsorbEntityId", -1);
        player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 0);
        player.getPersistentData().putInt("YsmLewdReabsorbTicks", 0);
        player.getPersistentData().putInt("YsmLewdReabsorbEntityId", -1);
        player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 0);
        player.setShiftKeyDown(false);
        if (!player.isSleeping() && !player.isSwimming() && !player.isFallFlying()) {
            player.setPose(net.minecraft.world.entity.Pose.STANDING);
        }
        // 继承该具身体上剩余的高潮、缓慢、调教虚弱/发抖发情滴水时间
        long nowTick = player.serverLevel().getGameTime();
        int remWeak = (int) Math.max(0L, Math.min(3600L, contents.postTrainWeakUntil() - nowTick));
        int remAfterglow = (int) Math.max(0L, Math.min(12000L, contents.postTrainAfterglowUntil() - nowTick));
        att.setPostTrainWeakTicks(remWeak);
        att.setPostTrainAfterglowTicks(remAfterglow);
        syncPostTrainState(player);

        if (contents.climaxUntil() > nowTick) {
            int remClimax = (int) Math.min(72000L, contents.climaxUntil() - nowTick);
            att.setPostClimaxImmunityTicks(0);
            INTERNAL_CLIMAX_ANNOUNCED.set(true);
            UPGRADING_CLIMAX_GUARD.set(true);
            try {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, remClimax, contents.climaxAmp(), false, true, true));
            } finally {
                UPGRADING_CLIMAX_GUARD.set(false);
                INTERNAL_CLIMAX_ANNOUNCED.set(false);
            }
        }
        if (contents.slowUntil() > nowTick) {
            int remSlow = (int) Math.min(72000L, contents.slowUntil() - nowTick);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, remSlow, contents.slowAmp(), true, false, true));
        }
        applyBodyVisuals(player, contents);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        playEnterBodySlimeSound(player);

        // 身体淫乱度入体自动高潮 (Lv.10: 10s高潮1, Lv.22: 15s高潮1)
        int enterLewdLv = contents.lewdnessLevel();
        if (enterLewdLv >= 22) {
            applyClimaxWithReason(player, 300, 0, false, true, true, "身体极度敏感");
        } else if (enterLewdLv >= 10) {
            applyClimaxWithReason(player, 200, 0, false, true, true, "身体过于敏感");
        }

        // Lv.25: 每当有人进入该身体时，全服务器播报（非玩家聊天）
        if (enterLewdLv >= 25 && player.server != null) {
            String bodyName = contents.getEffectiveOverheadName();
            String playerName = player.getGameProfile().getName();
            player.server.getPlayerList().broadcastSystemMessage(
                    Component.literal("§d肉便器" + bodyName + "已上线，该肉便器由" + playerName + "为大家服务。"),
                    false
            );
        }
    }

    public static boolean detachBodyToWorldEntity(ServerPlayer player, Vec3 spawnPos) {
        return detachBodyInternal(player, spawnPos, false);
    }

    public static boolean forceExcreteBodyToWorldEntity(ServerPlayer player, Vec3 spawnPos) {
        return detachBodyInternal(player, spawnPos, false);
    }

    private static boolean detachBodyInternal(ServerPlayer player, Vec3 spawnPos, boolean ignoreCurse) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ItemStack bodyStack = att.getEquippedBody();
        if (bodyStack.isEmpty()) return false;

        GoblinEntity attachedGoblin = findGoblinOnPlayer(player);
        boolean goblinControllingNow = attachedGoblin != null
                && attachedGoblin.getGoblinState() == GoblinEntity.STATE_CONTROLLING_PLAYER;
        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (!ignoreCurse) {
            if (isInTrainingPod(player) || hasPostTrainBinding(player) || (contents != null && contents.bindingCursed())) {
                return false;
            }
            if (!goblinControllingNow && hasSoulBinding(player)) {
                return false;
            }
        }

        att.setEquippedBody(ItemStack.EMPTY);
        att.setClimaxCooldownTicks(-1);

        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
        }

        Inventory inv = player.getInventory();
        List<ItemStack> savedSlots = new ArrayList<>(BodyContents.STORED_SIZE);
        for (int i = 0; i < 27; i++) {
            savedSlots.add(inv.getItem(9 + i).copy());
            inv.setItem(9 + i, ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            savedSlots.add(inv.armor.get(i).copy());
            inv.armor.set(i, ItemStack.EMPTY);
        }
        // Slime can equip items in offhand, so leave player's offhand intact and store empty placeholder in slot 31
        savedSlots.add(ItemStack.EMPTY);

        // 将剩余的高潮、缓慢、调教虚弱/发情滴水时长写入脱离的身体，并立即清除史莱姆玩家身上的相关状态
        long detachNow = player.serverLevel().getGameTime();
        long savedWeakUntil = att.getPostTrainWeakTicks() > 0
                ? Math.max(contents.postTrainWeakUntil(), detachNow + att.getPostTrainWeakTicks())
                : (contents.postTrainWeakUntil() > detachNow ? contents.postTrainWeakUntil() : 0L);
        long savedAfterglowUntil = att.getPostTrainAfterglowTicks() > 0
                ? Math.max(contents.postTrainAfterglowUntil(), detachNow + att.getPostTrainAfterglowTicks())
                : (contents.postTrainAfterglowUntil() > detachNow ? contents.postTrainAfterglowUntil() : 0L);

        long savedClimaxUntil = 0L;
        int savedClimaxAmp = 0;
        MobEffectInstance curClimax = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (curClimax != null && curClimax.getDuration() > 1) {
            // 仅由常驻催情符/3档跳蛋持续维持的假性刷新不作为独立剩余时长固化，除非原本就有高潮计时
            boolean purelySustained = (att.isCharmClimaxActive() || att.isEggClimaxSustained()) && contents.climaxUntil() <= detachNow;
            if (!purelySustained) {
                savedClimaxUntil = Math.max(contents.climaxUntil(), detachNow + curClimax.getDuration());
                savedClimaxAmp = Math.max(contents.climaxAmp(), curClimax.getAmplifier());
            }
        } else if (contents.climaxUntil() > detachNow) {
            savedClimaxUntil = contents.climaxUntil();
            savedClimaxAmp = contents.climaxAmp();
        }

        long savedSlowUntil = 0L;
        int savedSlowAmp = 0;
        MobEffectInstance curSlow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (curSlow != null && curSlow.getDuration() > 45) {
            // 持续时间 > 45 ticks 说明是药水等外部缓慢（非每tick续命40t的跳蛋/高跟鞋/虚弱），保存其剩余时间
            savedSlowUntil = Math.max(contents.slowUntil(), detachNow + curSlow.getDuration());
            savedSlowAmp = Math.max(contents.slowAmp(), curSlow.getAmplifier());
        } else if (contents.slowUntil() > detachNow) {
            savedSlowUntil = contents.slowUntil();
            savedSlowAmp = contents.slowAmp();
        }

        int pendingLewdTicks = att.getPendingLewdnessTicks();
        int flushAddedPts = pendingLewdTicks / 200;
        int flushRemTicks = pendingLewdTicks % 200;
        int baseLewdPts = att.getLiveLewdnessPoints() >= 0 ? att.getLiveLewdnessPoints() : contents.lewdnessPoints();
        int flushedLewdPts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, baseLewdPts + flushAddedPts);
        att.setPendingLewdnessTicks(0);
        att.setLiveLewdnessPoints(-1);
        if (!contents.chastitySlot().isEmpty() && contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) {
            ItemStack lockCopy = contents.chastitySlot().copy();
            ChastityLockItem.setData(lockCopy, ChastityLockItem.getData(lockCopy).withStoredTicks(att.getStoredClimaxTicks()));
            contents = contents.withChastitySlot(lockCopy);
        }
        if (att.getLiveDildoChance() >= 0 && !contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof DildoItem) {
            ItemStack dildoCopy = contents.specialSlot().copy();
            DildoItem.setCurrentChance(dildoCopy, att.getLiveDildoChance());
            contents = contents.withSpecialSlot(dildoCopy);
        }
        if (att.getLiveBellChance() >= 0 && !contents.nippleSlot().isEmpty() && contents.nippleSlot().getItem() instanceof NippleBellClampsItem) {
            ItemStack bellCopy = contents.nippleSlot().copy();
            NippleBellClampsItem.setCurrentChance(bellCopy, att.getLiveBellChance());
            contents = contents.withNippleSlot(bellCopy);
        }
        att.setLiveDildoChance(-1);
        att.setLiveBellChance(-1);
        att.setStoredClimaxTicks(0);
        att.clearFixedDildo();

        player.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness", false);
        att.setPostTrainWeakTicks(0);
        att.setPostTrainAfterglowTicks(0);
        att.setCharmClimaxActive(false);
        att.setEggClimaxSustained(false);
        att.setPostClimaxImmunityTicks(0);
        syncPostTrainState(player);

        // Preserve the body's special accessory slot item, body-bound effect timers & flushed lewdness progress
        ItemStack packedBody = bodyStack.copyWithCount(1);
        packedBody.set(YsmBodyMod.BODY_CONTENTS.get(),
                contents.withStoredSlots(savedSlots)
                        .withPostTrainTimers(savedWeakUntil, savedAfterglowUntil)
                        .withBodyEffects(savedClimaxUntil, savedClimaxAmp, savedSlowUntil, savedSlowAmp)
                        .withLewdness(flushedLewdPts, flushRemTicks));

        ServerLevel level = player.serverLevel();
        BodyEntity spawnedBodyEntity = null;
        boolean handledHollowOrPod = false;

        if (contents.hollowBody()) {
            handledHollowOrPod = true;
            // Hollow body vanishes and drops normal stored items (brainwash cursed armor & fixed egg vanish and cannot be obtained)
            for (ItemStack slotItem : savedSlots) {
                if (!slotItem.isEmpty() && !HollowBodyEntity.isBrainwashArmor(slotItem)) {
                    ItemEntity drop = new ItemEntity(level, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, slotItem.copy());
                    drop.setDefaultPickUpDelay();
                    level.addFreshEntity(drop);
                }
            }
            // Also drop any non-brainwash, non-fixed-egg item equipped in specialSlot (e.g. player-placed items/toys)
            ItemStack specItem = contents.specialSlot();
            if (!specItem.isEmpty() && !HollowBodyEntity.isBrainwashArmor(specItem) && !specItem.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                ItemEntity specDrop = new ItemEntity(level, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, specItem.copy());
                specDrop.setDefaultPickUpDelay();
                level.addFreshEntity(specDrop);
            }
            level.sendParticles(ParticleTypes.POOF, spawnPos.x, spawnPos.y + 0.9, spawnPos.z, 18, 0.35, 0.5, 0.35, 0.04);
        } else if (goblinControllingNow && attachedGoblin != null && attachedGoblin.isAlive()) {
            handledHollowOrPod = true;
            // 不抢走玩家快捷装备栏 (0..8) 的任何物品，哥布林仅从身体内部背包取出武器
            attachedGoblin.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
            attachedGoblin.takeOverDetachedPlayerBody(packedBody, ItemStack.EMPTY, player, GoblinEntity.STATE_POSSESSED_ATTACK);
            // 把脱离后的史莱姆玩家往后轻推一小段，方便立刻反击
            float yawRad = (float) Math.toRadians(player.getYRot());
            double pushX = -Math.sin(yawRad) * 0.45;
            double pushZ = Math.cos(yawRad) * 0.45;
            player.setDeltaMovement(pushX, 0.25, pushZ);
            player.hurtMarked = true;
        } else if (player.getVehicle() instanceof PodSeatEntity seat
                && level.getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe
                && podBe.getStoredBody().isEmpty()) {
            handledHollowOrPod = true;
            podBe.setStoredBody(packedBody);
            player.stopRiding();
        } else {
            BlockPos dropBlockPos = BlockPos.containing(spawnPos);
            preloadChunksAround(level, dropBlockPos, 1);
            player.getPersistentData().putString("YsmLastBodyDim", level.dimension().location().toString());
            player.getPersistentData().putLong("YsmLastBodyPos", dropBlockPos.asLong());

            spawnedBodyEntity = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), level);
            spawnedBodyEntity.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
            spawnedBodyEntity.setBodyStack(packedBody);
            spawnedBodyEntity.setOwnerUUID(player.getUUID());
            level.addFreshEntity(spawnedBodyEntity);
            WildBodySavedData.get(level).trackBodyEntity(level, spawnedBodyEntity);
        }

        // Now safely clear player effects & visuals after the body entity/pod storage is guaranteed persisted
        try {
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (contents.hollowBody()) {
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.DIG_SLOWDOWN);
            }
        } catch (Throwable ignored) {
        }
        player.setShiftKeyDown(false);
        if (!player.isSleeping() && !player.isSwimming() && !player.isFallFlying()) {
            player.setPose(net.minecraft.world.entity.Pose.STANDING);
        }
        clearBodyAttributeModifiers(player);

        applySlimeVisuals(player);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        playDetachBodySlimeSound(player);

        if (handledHollowOrPod) {
            if (!contents.hollowBody() && contents.blackHoleActive()) {
                float yawRad = (float) Math.toRadians(player.getYRot());
                double ejectX = -Math.sin(yawRad) * 0.28;
                double ejectZ = Math.cos(yawRad) * 0.28;
                player.setDeltaMovement(ejectX, 0.22, ejectZ);
                player.hurtMarked = true;
                player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 8);
            }
            return true;
        }

        BodyEntity entity = spawnedBodyEntity;



        // 若该身体带有黑洞图腾效果，先让史莱姆完整弹出身体，再在缓冲结束后被平滑拉回吸收
        if (contents.blackHoleActive()) {
            float yawRad = (float) Math.toRadians(player.getYRot());
            double ejectX = -Math.sin(yawRad) * 0.28;
            double ejectZ = Math.cos(yawRad) * 0.28;
            player.setDeltaMovement(ejectX, 0.22, ejectZ);
            player.hurtMarked = true;
            player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 8);
        }
        return true;
    }

    public static double scoreWeaponStack(ItemStack st) {
        if (st == null || st.isEmpty()) return 0.0;
        if (st.getItem() instanceof net.minecraft.world.item.SwordItem) return 10.0 + st.getDamageValue() * 0.0001;
        if (st.getItem() instanceof net.minecraft.world.item.AxeItem) return 9.0;
        if (st.getItem() instanceof net.minecraft.world.item.TridentItem) return 9.5;
        if (st.getItem() instanceof net.minecraft.world.item.MaceItem) return 11.0;
        return 0.0;
    }

    private static ItemStack snatchBestMeleeWeaponForGoblin(ServerPlayer player) {
        Inventory inv = player.getInventory();
        ItemStack main = player.getMainHandItem();
        if (scoreWeaponStack(main) > 0.0) {
            ItemStack taken = main.copyWithCount(1);
            main.shrink(1);
            return taken;
        }
        int bestSlot = -1;
        double bestScore = 0.0;
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getItem(i);
            double sc = scoreWeaponStack(st);
            if (sc > bestScore) {
                bestScore = sc;
                bestSlot = i;
            }
        }
        if (bestSlot >= 0) {
            ItemStack st = inv.getItem(bestSlot);
            ItemStack taken = st.copyWithCount(1);
            st.shrink(1);
            return taken;
        }
        return ItemStack.EMPTY;
    }

    private static void loadBodySlotsIntoPlayer(ServerPlayer player, BodyContents contents) {
        Inventory inv = player.getInventory();
        List<ItemStack> stored = contents.storedSlots();
        for (int i = 0; i < 27; i++) {
            inv.setItem(9 + i, i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            int idx = 27 + i;
            inv.armor.set(i, idx < stored.size() ? stored.get(idx).copy() : ItemStack.EMPTY);
        }
        ItemStack savedOffhand = 31 < stored.size() ? stored.get(31).copy() : ItemStack.EMPTY;
        if (!savedOffhand.isEmpty()) {
            if (inv.offhand.get(0).isEmpty()) {
                inv.offhand.set(0, savedOffhand);
            } else {
                inv.placeItemBackInInventory(savedOffhand);
            }
        }
    }

    public static void upgradeDefaultHollowBodies(MinecraftServer server) {
        if (server == null || !YsmModelCatalog.hasVerifiedModels()) return;
        for (ServerLevel srvLevel : server.getAllLevels()) {
            for (Entity entity : srvLevel.getAllEntities()) {
                if (entity instanceof HollowBodyEntity hollow && hollow.isAlive()) {
                    ItemStack bs = hollow.getBodyStack();
                    BodyContents c = bs.isEmpty() ? null : bs.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && ("default".equals(c.modelId())
                            || YsmModelCatalog.isHollowExcludedModel(c.modelId(), c.modelDisplayName())
                            || !YsmModelCatalog.isRuntimeVerifiedIfAvailable(c.modelId()))) {
                        YsmModelCatalog.ModelEntry entry = YsmModelCatalog.pickRandomModel(srvLevel);
                        if (!"default".equals(entry.modelId())) {
                            int idx = entry.modelId().lastIndexOf('/');
                            if (idx < 0) idx = entry.modelId().lastIndexOf(':');
                            String dName = idx >= 0 ? entry.modelId().substring(idx + 1) : entry.modelId();
                            BodyContents upgraded = BodyContents.createFresh(entry.modelId(), entry.textureId(), dName, "空体怪")
                                    .withStoredSlots(c.storedSlots())
                                    .withSpecialSlot(c.specialSlot())
                                    .withBlackHoleMode(c.blackHoleMode())
                                    .withHollowBody(true);
                            ItemStack updatedStack = bs.copy();
                            updatedStack.set(YsmBodyMod.BODY_CONTENTS.get(), upgraded);
                            hollow.setBodyStack(updatedStack);
                        }
                    }
                }
            }
        }
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && c.hollowBody() && ("default".equals(c.modelId())
                        || YsmModelCatalog.isHollowExcludedModel(c.modelId(), c.modelDisplayName())
                        || !YsmModelCatalog.isRuntimeVerifiedIfAvailable(c.modelId()))) {
                    YsmModelCatalog.ModelEntry entry = YsmModelCatalog.pickRandomModel(sp.serverLevel());
                    if (!"default".equals(entry.modelId())) {
                        int idx = entry.modelId().lastIndexOf('/');
                        if (idx < 0) idx = entry.modelId().lastIndexOf(':');
                        String dName = idx >= 0 ? entry.modelId().substring(idx + 1) : entry.modelId();
                        BodyContents upgraded = BodyContents.createFresh(entry.modelId(), entry.textureId(), dName, "空体怪")
                                .withStoredSlots(c.storedSlots())
                                .withSpecialSlot(c.specialSlot())
                                .withBlackHoleMode(c.blackHoleMode())
                                .withHollowBody(true);
                        ItemStack updatedStack = att.getEquippedBody().copy();
                        updatedStack.set(YsmBodyMod.BODY_CONTENTS.get(), upgraded);
                        att.setEquippedBody(updatedStack);
                        applyBodyVisuals(sp, upgraded);
                        syncPlayerState(sp);
                    }
                }
            }
        }
    }

    public static void applyBodyVisuals(ServerPlayer player, BodyContents contents) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(SLIME_SCALE_ID);
        }
        player.refreshDisplayName();
        player.refreshTabListName();
        YsmBridge.applyModelToPlayer(player, contents.modelId(), contents.textureId());
    }

    public static void clearBodyAttributeModifiers(ServerPlayer player) {
        if (player == null) return;
        AttributeInstance moveSpeedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeedAttr != null) {
            moveSpeedAttr.removeModifier(CLIMAX1_SLOW_ID);
            moveSpeedAttr.removeModifier(CLIMAX_IMMOBILIZE_ID);
            moveSpeedAttr.removeModifier(HEELS_SPRINT_NEGATE_ID);
            moveSpeedAttr.removeModifier(LEWD_NO_EGG_IMMOBILIZE_ID);
        }
        AttributeInstance jumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            jumpAttr.removeModifier(CLIMAX_JUMP_ID);
            jumpAttr.removeModifier(POST_TRAIN_JUMP_ID);
            jumpAttr.removeModifier(HEELS_JUMP_ID);
            jumpAttr.removeModifier(LEWD_NO_EGG_JUMP_ID);
        }
        AttributeInstance atkDmgAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkDmgAttr != null) {
            atkDmgAttr.removeModifier(CLIMAX_WEAKNESS_ID);
        }
        AttributeInstance atkSpdAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (atkSpdAttr != null) {
            atkSpdAttr.removeModifier(CLIMAX_FATIGUE_ID);
        }
    }

    public static void applySlimeVisuals(ServerPlayer player) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && !scaleAttr.hasModifier(SLIME_SCALE_ID)) {
            scaleAttr.addTransientModifier(new AttributeModifier(SLIME_SCALE_ID, -0.62, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    public static void syncPlayerState(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player,
                new SyncBodyStatePayload(player.getId(), att.getEquippedBody())
        );
    }

    public static void syncShopState(ServerPlayer player) {
        ShopSavedData shop = ShopSavedData.get(player.serverLevel());
        PacketDistributor.sendToPlayer(player, new SyncShopStatePayload(
                shop.getPriceForPlayer(player.getUUID()),
                !shop.hasClaimedFree(player.getUUID()),
                shop.getPurchasedOwners()
        ));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ServerLevel srvLevel = player.serverLevel();

        // Handle Personality Excretion Potion countdown (5s Blindness + Nausea -> eject uncursed body + 15s Blockage buff)
        MobEffectInstance excretionInst = player.getEffect(YsmBodyMod.EXCRETION_EFFECT);
        if (excretionInst != null) {
            att.setExcretionActive(true);
            att.setExcretionLastDuration(excretionInst.getDuration());
            player.getPersistentData().putInt("YsmNoReabsorbExcretionTicks", 40);
        } else if (att.isExcretionActive()) {
            boolean completedNaturally = att.getExcretionLastDuration() <= 2;
            att.setExcretionActive(false);
            att.setExcretionLastDuration(0);
            if (completedNaturally && att.hasBody() && !cannotLeaveBody(player)) {
                player.getPersistentData().putInt("YsmNoReabsorbExcretionTicks", 40);
                if (detachBodyToWorldEntity(player, player.position())) {
                    player.addEffect(new MobEffectInstance(YsmBodyMod.BLOCKAGE_EFFECT, 300, 0));
                }
            }
        }

        // Handle Prank Personality Excretion Potion countdown (same as above, NO Blockage buff)
        MobEffectInstance prankInst = player.getEffect(YsmBodyMod.PRANK_EXCRETION_EFFECT);
        if (prankInst != null) {
            att.setPrankExcretionActive(true);
            att.setPrankExcretionLastDuration(prankInst.getDuration());
            player.getPersistentData().putInt("YsmNoReabsorbExcretionTicks", 40);
        } else if (att.isPrankExcretionActive()) {
            boolean completedNaturally = att.getPrankExcretionLastDuration() <= 2;
            att.setPrankExcretionActive(false);
            att.setPrankExcretionLastDuration(0);
            if (completedNaturally && att.hasBody() && !cannotLeaveBody(player)) {
                player.getPersistentData().putInt("YsmNoReabsorbExcretionTicks", 40);
                detachBodyToWorldEntity(player, player.position());
            }
        }

        int noReabsorbExTicks = player.getPersistentData().getInt("YsmNoReabsorbExcretionTicks");
        if (noReabsorbExTicks > 0) {
            player.getPersistentData().putInt("YsmNoReabsorbExcretionTicks", noReabsorbExTicks - 1);
        }

        // Permanent Weakness V (amp 4) and Mining Fatigue V (amp 4) while wearing a Hollow Body
        if (isWearingHollowBody(player)) {
            MobEffectInstance weak = player.getEffect(MobEffects.WEAKNESS);
            if (weak == null || weak.getAmplifier() < 4 || weak.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 4, true, false, true));
            }
            MobEffectInstance fatigue = player.getEffect(MobEffects.DIG_SLOWDOWN);
            if (fatigue == null || fatigue.getAmplifier() < 4 || fatigue.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4, true, false, true));
            }
        }
        // 记录真实水平位移（供高跟鞋按速度发声与战斗服走动/奔跑触发判定共用）
        double prevMoveX = player.getPersistentData().contains("YsmPrevMoveX") ? player.getPersistentData().getDouble("YsmPrevMoveX") : player.getX();
        double prevMoveZ = player.getPersistentData().contains("YsmPrevMoveZ") ? player.getPersistentData().getDouble("YsmPrevMoveZ") : player.getZ();
        double moveDx = player.getX() - prevMoveX;
        double moveDz = player.getZ() - prevMoveZ;
        double moveDist = Math.sqrt(moveDx * moveDx + moveDz * moveDz);
        player.getPersistentData().putDouble("YsmPrevMoveX", player.getX());
        player.getPersistentData().putDouble("YsmPrevMoveZ", player.getZ());
        if (moveDist > 1.5) moveDist = 0.0; // 忽略传送

        // 固定假阴茎：站在上面时锁定在方块中心，被破坏或失活自动解除
        if (att.isOnFixedDildo()) {
            BlockPos fdPos = att.getFixedDildoPos();
            if (!att.hasBody() || !player.isAlive() || player.isSpectator()
                    || player.getVehicle() instanceof PodSeatEntity
                    || fdPos == null || !srvLevel.getBlockState(fdPos).is(YsmBodyMod.FIXED_DILDO.get())) {
                leaveFixedDildo(player, false);
            } else {
                double tx = fdPos.getX() + 0.5;
                double ty = fdPos.getY();
                double tz = fdPos.getZ() + 0.5;
                double dxh = player.getX() - tx;
                double dzh = player.getZ() - tz;
                if (dxh * dxh + dzh * dzh > 0.08 || Math.abs(player.getY() - ty) > 0.35) {
                    player.teleportTo(tx, ty, tz);
                }
                Vec3 vel = player.getDeltaMovement();
                if (vel.x != 0.0 || vel.z != 0.0) {
                    player.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
                    player.hurtMarked = true;
                }
            }
        }

        // 乳夹铃铛 / 震动乳夹铃铛：戴上后奔跑偶尔发出清脆铃铛声（降低触发频率）
        if (att.hasBody() && hasNippleBellClamps(player) && player.onGround() && player.isSprinting() && moveDist > 0.005) {
            double bellAcc = player.getPersistentData().getDouble("YsmBellDistAcc") + moveDist;
            if (bellAcc >= 3.6) {
                bellAcc = bellAcc % 3.6;
                playNippleBellSound(srvLevel, player, 0.80F);
            }
            player.getPersistentData().putDouble("YsmBellDistAcc", bellAcc);
        }

        // 洗脑员高跟鞋: 奔跑无加速效果 + 跳跃高度上限 0.5 格 + 脚步频率与行走速度一致且奔跑时频率加快
        boolean wearingHeels = HollowBodyEntity.isBrainwashBoots(player.getItemBySlot(EquipmentSlot.FEET));
        AttributeInstance heelsSprintAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (heelsSprintAttr != null) {
            if (wearingHeels && player.isSprinting()) {
                if (!heelsSprintAttr.hasModifier(HEELS_SPRINT_NEGATE_ID)) {
                    // 抵消原版奔跑的 +30% 移速加成 (1.3 * (1 - 0.23077) = 1.0)，实现奔跑无加速效果
                    heelsSprintAttr.addTransientModifier(new AttributeModifier(HEELS_SPRINT_NEGATE_ID, -0.23077, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (heelsSprintAttr.hasModifier(HEELS_SPRINT_NEGATE_ID)) {
                heelsSprintAttr.removeModifier(HEELS_SPRINT_NEGATE_ID);
            }
        }
        if (wearingHeels) {
            boolean wasOnGround = player.getPersistentData().getBoolean("YsmHeelsPrevGround");
            boolean onGround = player.onGround();

            if (onGround && moveDist > 0.005) {
                double distAcc = player.getPersistentData().getDouble("YsmHeelsDistAcc") + moveDist;
                // 正常行走按步距 1.55 格发声（与原版步频一致），奔跑时（无加速）步距缩至 1.05 格使频率加快
                double stepThreshold = player.isSprinting() ? 1.05 : 1.55;
                if (distAcc >= stepThreshold) {
                    distAcc = distAcc % stepThreshold;
                    boolean leftFoot = !player.getPersistentData().getBoolean("YsmHeelsLeftFoot");
                    player.getPersistentData().putBoolean("YsmHeelsLeftFoot", leftFoot);
                    float pitch = leftFoot ? 0.96F : 1.02F;
                    srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                            YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.50F, pitch);
                }
                player.getPersistentData().putDouble("YsmHeelsDistAcc", distAcc);
            } else if (wasOnGround && !onGround && player.getDeltaMovement().y > 0.12) {
                // 轻盈起跳木跟声 (柔和版)
                srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.42F, 1.05F);
            } else if (!wasOnGround && onGround) {
                // 轻盈落地木跟声 (柔和版)
                srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.56F, 0.92F);
            }
            player.getPersistentData().putBoolean("YsmHeelsPrevGround", onGround);
        }
        AttributeInstance heelsJumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (heelsJumpAttr != null) {
            if (wearingHeels) {
                if (!heelsJumpAttr.hasModifier(HEELS_JUMP_ID)) {
                    heelsJumpAttr.addTransientModifier(new AttributeModifier(HEELS_JUMP_ID, -0.4086, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (heelsJumpAttr.hasModifier(HEELS_JUMP_ID)) {
                heelsJumpAttr.removeModifier(HEELS_JUMP_ID);
            }
        }

        // 玩家在空体怪体内时：清空任何玩家误放入特殊栏的物品，不可给空体怪装备物品
        if (isWearingHollowBody(player)) {
            ItemStack eqBody = att.getEquippedBody();
            BodyContents eqContents = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
            if (eqContents != null && (!eqContents.specialSlot().isEmpty() || !eqContents.charmSlot().isEmpty() || !eqContents.chastitySlot().isEmpty() || !eqContents.nippleSlot().isEmpty())) {
                ItemStack updatedBody = eqBody.copy();
                updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), eqContents
                        .withSpecialSlot(ItemStack.EMPTY)
                        .withCharmSlot(ItemStack.EMPTY)
                        .withChastitySlot(ItemStack.EMPTY)
                        .withNippleSlot(ItemStack.EMPTY));
                att.setEquippedBody(updatedBody);
                syncPlayerState(player);
            }
        }

        // 史莱姆状态下绝不保留调教虚弱/发情滴水/高潮效果
        if (!att.hasBody()) {
            if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
            if (att.getPostTrainWeakTicks() > 0 || att.getPostTrainAfterglowTicks() > 0) {
                att.setPostTrainWeakTicks(0);
                att.setPostTrainAfterglowTicks(0);
                syncPostTrainState(player);
            }
        }

        int podDismountStandTicks = player.getPersistentData().getInt("YsmPodDismountStandTicks");
        if (podDismountStandTicks > 0) {
            player.getPersistentData().putInt("YsmPodDismountStandTicks", podDismountStandTicks - 1);
            player.setShiftKeyDown(false);
            if (player.getPose() != net.minecraft.world.entity.Pose.STANDING) {
                player.setPose(net.minecraft.world.entity.Pose.STANDING);
            }
        }

        // 调教结束后 25 秒：缓慢1、强制下蹲、不能跳跃和奔跑
        int weakTicks = att.getPostTrainWeakTicks();
        AttributeInstance postJumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (weakTicks > 0) {
            att.setPostTrainWeakTicks(weakTicks - 1);
            if (!(player.getVehicle() instanceof PodSeatEntity) && podDismountStandTicks <= 0) {
                player.setShiftKeyDown(true);
                if (player.getPose() != net.minecraft.world.entity.Pose.CROUCHING) {
                    player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
                }
            }
            if (player.isSprinting()) player.setSprinting(false);
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false, true));
            }
            if (postJumpAttr != null && !postJumpAttr.hasModifier(POST_TRAIN_JUMP_ID)) {
                postJumpAttr.addTransientModifier(new AttributeModifier(POST_TRAIN_JUMP_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (weakTicks == 1) {
                player.setShiftKeyDown(false);
                player.setPose(net.minecraft.world.entity.Pose.STANDING);
                syncPostTrainState(player);
            }
        } else if (postJumpAttr != null && postJumpAttr.hasModifier(POST_TRAIN_JUMP_ID)) {
            postJumpAttr.removeModifier(POST_TRAIN_JUMP_ID);
        }

        // 调教结束后 5 分钟：走路冒爱心粒子 + 即使没跳蛋也会滴水 + 隐形身体绑定诅咒
        int afterglowTicks = att.getPostTrainAfterglowTicks();
        if (afterglowTicks > 0) {
            att.setPostTrainAfterglowTicks(afterglowTicks - 1);
            double horizSpeedSq = player.getDeltaMovement().horizontalDistanceSqr();
            if (horizSpeedSq > 0.002 && player.tickCount % 12 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        player.getX(), player.getY() + 0.4, player.getZ(),
                        1, 0.25, 0.15, 0.25, 0.02);
            }
            if (player.tickCount % 22 == 0) {
                double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        player.getX(), crotchY, player.getZ(),
                        1, 0.06, 0.01, 0.06, 0.0);
                if (player.tickCount % 44 == 0) {
                    srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.35F, 1.05F);
                }
            }
            if (afterglowTicks == 1 || afterglowTicks % 100 == 0) {
                syncPostTrainState(player);
            }
        }

        RemoteEggData activeEgg = getActiveEggData(player);
        int charmLevel = getEquippedCharmLevel(player);
        MobEffectInstance climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);

        // Req 3: 10-second (200 ticks) post-climax refractory cooldown after every climax ends
        int immunityTicks = att.getPostClimaxImmunityTicks();
        if (immunityTicks > 0) {
            att.setPostClimaxImmunityTicks(immunityTicks - 1);
            if (climaxInst != null) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        } else if (immunityTicks == -1 && climaxInst == null) {
            // Climax just ended -> start post-climax cooldown (Lv.6+ reduced by 50%: 100 ticks / 5s)
            int cdTicks = getBodyLewdnessLevel(player) >= 5 ? 100 : 200;
            att.setPostClimaxImmunityTicks(cdTicks);
            immunityTicks = cdTicks;
        }
        boolean inPostClimaxCooldown = att.getPostClimaxImmunityTicks() > 0;

        // 1. Handle Aphrodisiac Charm (催情符): immediately grant & sustain Climax I/II while equipped (outside 10s post-climax cooldown); remove immediately when unequipped
        if (charmLevel > 0 && !inPostClimaxCooldown) {
            int targetAmp = charmLevel - 1;
            // 洗脑员下装会将高潮 I 升级为高潮 II，目标等级同步对齐，避免每 tick 反复删装导致无限重触发高潮
            if (targetAmp == 0 && HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS))) {
                targetAmp = 1;
            }
            att.setCharmClimaxActive(true);
            if (climaxInst == null || climaxInst.getAmplifier() != targetAmp || climaxInst.getDuration() <= 40) {
                if (climaxInst != null && climaxInst.getAmplifier() != targetAmp) {
                    player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                }
                BodyContents bcCharm = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                boolean isForcedCharm = bcCharm != null && ((bcCharm.charmSlot().getItem() instanceof AphrodisiacCharmItem ac && ac.isForced())
                        || (bcCharm.specialSlot().getItem() instanceof AphrodisiacCharmItem ac2 && ac2.isForced()));
                applyClimaxWithReason(player, 400, targetAmp, false, true, true, isForcedCharm ? "强制催情符" : "催情符");
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (att.isCharmClimaxActive()) {
            att.setCharmClimaxActive(false);
            if (climaxInst != null) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        }

        // 2. If egg was unequipped or turned off while under sustained Gear 3 / Remote Aphrodisiac mode, clear sustained climax
        if (climaxInst != null && activeEgg == null && charmLevel == 0 && att.isEggClimaxSustained()) {
            att.setEggClimaxSustained(false);
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            climaxInst = null;
        }

        // 3. Remote Egg Aphrodisiac Mode / Gear 3 sustained climax (ONLY sustained while egg is active and mode/gear is on!)
        if (activeEgg != null && activeEgg.aphrodisiac() && climaxInst != null) {
            att.setEggClimaxSustained(true);
            if (climaxInst.getAmplifier() < 1 || climaxInst.getDuration() <= 40) {
                applyClimaxWithReason(player, 400, 1, false, true, true, "远程跳蛋的催情模式");
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (activeEgg != null && activeEgg.clampedGear() == 3 && climaxInst != null) {
            att.setEggClimaxSustained(true);
            if (climaxInst.getDuration() <= 40) {
                INTERNAL_CLIMAX_ANNOUNCED.set(true);
                try {
                    player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 400, climaxInst.getAmplifier(), false, true, true));
                } finally {
                    INTERNAL_CLIMAX_ANNOUNCED.set(false);
                }
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (att.isEggClimaxSustained()) {
            att.setEggClimaxSustained(false);
            if (climaxInst != null && charmLevel == 0) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        }

        if (player.isSpectator() && climaxInst != null) {
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            climaxInst = null;
        }
        boolean isClimaxing = climaxInst != null && !player.isSpectator();
        boolean isClimaxLevel2 = climaxInst != null && climaxInst.getAmplifier() >= 1;
        player.getPersistentData().putInt("YsmLastClimaxAmp", isClimaxing ? climaxInst.getAmplifier() : -1);
        if (isClimaxing) {
            // Sentinel -1 indicates climax is currently active so ending triggers the 10s cooldown
            att.setPostClimaxImmunityTicks(-1);
            // 身体淫乱度累积：纯内存计数 + 轻量包同步，仅升级或打开界面/离体时才写回 ItemStack
            if (att.hasBody() && player.getPersistentData().getBoolean("YsmClimaxEligibleForLewdness") && !hasLewdnessClarityCharm(player)) {
                int curPts = att.getLiveLewdnessPoints();
                if (curPts < 0) {
                    BodyContents bc = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    curPts = bc == null ? BodyContents.MAX_LEWDNESS_POINTS : bc.lewdnessPoints();
                    att.setLiveLewdnessPoints(curPts);
                }
                if (curPts < BodyContents.MAX_LEWDNESS_POINTS) {
                    int delta = isClimaxLevel2 ? 2 : 1;
                    int newTickProg = att.getPendingLewdnessTicks() + delta;
                    if (newTickProg >= 200) {
                        int addedPoints = newTickProg / 200;
                        int remTicks = newTickProg % 200;
                        int oldLevel = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, curPts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                        int newPoints = Math.min(BodyContents.MAX_LEWDNESS_POINTS, curPts + addedPoints);
                        att.setPendingLewdnessTicks(newPoints >= BodyContents.MAX_LEWDNESS_POINTS ? 0 : remTicks);
                        att.setLiveLewdnessPoints(newPoints);
                        syncPostTrainState(player);
                        int newLevel = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, newPoints / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                        if (newLevel > oldLevel) {
                            flushDynamicBodyState(player, false);
                            player.sendSystemMessage(Component.literal(
                                    "§d[身体淫乱度] 当前身体淫乱度提升至 Lv." + newLevel
                                            + (newLevel >= BodyContents.MAX_LEWDNESS_LEVEL ? " (已满级)" : "")
                            ));
                            srvLevel.playSound(null, player.blockPosition(),
                                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
                        }
                    } else {
                        att.setPendingLewdnessTicks(newTickProg);
                    }
                }
            }
        } else if (player.getPersistentData().getBoolean("YsmClimaxEligibleForLewdness")) {
            player.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness", false);
        }
        if (player.getPersistentData().getBoolean("YsmHollowAbsorbClimaxSafe")) {
            if (!isClimaxing || !isWearingHollowBody(player)) {
                player.getPersistentData().putBoolean("YsmHollowAbsorbClimaxSafe", false);
            } else if (player.tickCount % 10 == 0) {
                for (net.minecraft.world.entity.Mob mob : srvLevel.getEntitiesOfClass(
                        net.minecraft.world.entity.Mob.class,
                        player.getBoundingBox().inflate(42.0),
                        m -> m.getTarget() == player)) {
                    mob.setTarget(null);
                }
            }
        }
        // 高潮内置隐藏效果：等效虚弱 V（攻击力 -20）与挖掘疲劳 V（攻速 -50%，挖矿速度在 BreakSpeed 中大幅降低），不显示额外药水图标
        AttributeInstance atkDmgAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkDmgAttr != null) {
            if (isClimaxing) {
                if (!atkDmgAttr.hasModifier(CLIMAX_WEAKNESS_ID)) {
                    atkDmgAttr.addTransientModifier(new AttributeModifier(CLIMAX_WEAKNESS_ID, -20.0, AttributeModifier.Operation.ADD_VALUE));
                }
            } else if (atkDmgAttr.hasModifier(CLIMAX_WEAKNESS_ID)) {
                atkDmgAttr.removeModifier(CLIMAX_WEAKNESS_ID);
            }
        }
        AttributeInstance atkSpdAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (atkSpdAttr != null) {
            if (isClimaxing) {
                if (!atkSpdAttr.hasModifier(CLIMAX_FATIGUE_ID)) {
                    atkSpdAttr.addTransientModifier(new AttributeModifier(CLIMAX_FATIGUE_ID, -0.50, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (atkSpdAttr.hasModifier(CLIMAX_FATIGUE_ID)) {
                atkSpdAttr.removeModifier(CLIMAX_FATIGUE_ID);
            }
        }

        // 4. Forced sneaking during BOTH Climax I and Climax II
        if (isClimaxing && !hasClimaxClarityCharm(player) && !player.isShiftKeyDown() && !(player.getVehicle() instanceof PodSeatEntity) && podDismountStandTicks <= 0) {
            player.setShiftKeyDown(true);
        }

        // 5. Movement speed control:
        //    - Climax II (amplifier >= 1): completely immobilized (-100% speed)
        //    - Climax I  (amplifier == 0): Slowness III movement speed (-45% speed, matching vanilla Slowness III)
        AttributeInstance moveSpeedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeedAttr != null) {
            if (isClimaxLevel2) {
                if (moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX1_SLOW_ID);
                }
                if (!moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.addTransientModifier(new AttributeModifier(CLIMAX_IMMOBILIZE_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                Vec3 vel = player.getDeltaMovement();
                if (vel.x != 0.0 || vel.z != 0.0) {
                    player.setDeltaMovement(0.0, vel.y, 0.0);
                    player.hurtMarked = true;
                }
            } else if (isClimaxing) {
                if (moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX_IMMOBILIZE_ID);
                }
                if (!moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.addTransientModifier(new AttributeModifier(CLIMAX1_SLOW_ID, -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else {
                if (moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX_IMMOBILIZE_ID);
                }
                if (moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX1_SLOW_ID);
                }
            }
        }

        // Climax jump height capped to ~0.1 blocks (default JUMP_STRENGTH 0.42 * 0.215 = 0.0903 -> ~0.10 block peak)
        AttributeInstance jumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            if (isClimaxing) {
                if (!jumpAttr.hasModifier(CLIMAX_JUMP_ID)) {
                    jumpAttr.addTransientModifier(new AttributeModifier(CLIMAX_JUMP_ID, -0.785, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (jumpAttr.hasModifier(CLIMAX_JUMP_ID)) {
                jumpAttr.removeModifier(CLIMAX_JUMP_ID);
            }
        }

        // Handle Climax I & Climax II particles and crotch water drip sound (throttled for FPS/TPS)
        if (isClimaxing) {
            double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);
            int dropCount = isClimaxLevel2 ? 4 : 2;
            int dripSoundInterval = isClimaxLevel2 ? 2 : 3;
            float dripSoundVol = isClimaxLevel2 ? 1.0F : 0.75F;

            if (player.tickCount % 2 == 0) {
                srvLevel.sendParticles(
                        ParticleTypes.FALLING_DRIPSTONE_WATER,
                        player.getX(), crotchY, player.getZ(),
                        dropCount, 0.16, 0.02, 0.16, 0.0
                );
            }
            if (player.tickCount % dripSoundInterval == 0) {
                srvLevel.playSound(
                        null,
                        player.getX(), crotchY, player.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                        SoundSource.PLAYERS,
                        dripSoundVol,
                        (isClimaxLevel2 ? 1.00F : 0.95F) + srvLevel.random.nextFloat() * 0.28F
                );
            }
            if (isClimaxLevel2 && player.tickCount % 3 == 1) {
                srvLevel.playSound(
                        null,
                        player.getX(), crotchY, player.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                        SoundSource.PLAYERS,
                        0.85F,
                        1.08F + srvLevel.random.nextFloat() * 0.30F
                );
            }
            if (isClimaxLevel2 && player.tickCount % 3 == 0) {
                srvLevel.sendParticles(
                        ParticleTypes.HEART,
                        player.getX(), player.getY() + player.getBbHeight() + 0.35, player.getZ(),
                        2, 0.42, 0.25, 0.42, 0.03
                );
            } else if (!isClimaxLevel2 && player.tickCount % 5 == 0) {
                srvLevel.sendParticles(
                        ParticleTypes.HEART,
                        player.getX(), player.getY() + player.getBbHeight() + 0.35, player.getZ(),
                        1, 0.28, 0.18, 0.28, 0.02
                );
            }
        }

        // 洗脑员高跟鞋缓慢效果：默认缓慢 II (amp=1)，若体内有跳蛋且淫乱度未达 Lv.8 则升级至缓慢 III (amp=2)
        if (wearingHeels) {
            int heelsSlowAmp = (activeEgg != null && getBodyLewdnessLevel(player) < 8) ? 2 : 1;
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getAmplifier() < heelsSlowAmp || slow.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, heelsSlowAmp, true, false, true));
            }
        }

        // 洗脑员战斗服：走路每秒 4%、跑步每秒 8% 触发 12 秒高潮 I；高潮 I 期间再次触发则获得剩余时长的高潮 II
        if (HollowBodyEntity.isBrainwashChestplate(player.getItemBySlot(EquipmentSlot.CHEST))) {
            double walkAcc = player.getPersistentData().getDouble("YsmChestMoveAcc") + moveDist;
            if (player.tickCount % 20 == 0) {
                player.getPersistentData().putDouble("YsmChestMoveAcc", 0.0);
                if (walkAcc > 0.12) {
                    boolean sprinting = player.isSprinting();
                    float chance = sprinting ? 0.08F : 0.04F;
                    tryTriggerChestplateClimax(player, chance, sprinting ? "穿着洗脑员战斗服奔跑" : "穿着洗脑员战斗服走动");
                }
            } else {
                player.getPersistentData().putDouble("YsmChestMoveAcc", walkAcc);
            }
        }

        // Handle active Vibrator Egg / Remote Vibrator Egg equipped in current body's special accessory slot
        if (activeEgg != null) {
            int gear = activeEgg.clampedGear();
            // Lv.8: 消除塞道具的缓慢效果
            if (getBodyLewdnessLevel(player) < 8) {
                int slowAmp = Math.max(gear - 1, wearingHeels ? 2 : 0); // Gear 1->I, 2->II, 3->III; with heels -> at least III
                MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow == null || slow.getAmplifier() != slowAmp || slow.getDuration() <= 10) {
                    if (slow != null && slow.getAmplifier() != slowAmp) {
                        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    }
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, true));
                }
            }

            double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);

            // Multiplayer proximity buzzing: nearby players within 6.5 blocks hear 3D positional buzzing from the wearer's crotch position (closer = clearer, strictly capped below wearer's own volume)
            if (player.tickCount % 14 == 0) {
                float wearerVol = getWearerBuzzVolume(gear);
                float buzzPitch = 0.45F;
                double maxHearDist = 6.5;
                long seed = srvLevel.random.nextLong();
                for (ServerPlayer listener : srvLevel.players()) {
                    if (listener != player && listener.level() == srvLevel) {
                        double dist = listener.distanceTo(player);
                        if (dist <= maxHearDist) {
                            float proximity = Math.max(0.18F, 1.0F - (float) (dist / maxHearDist));
                            // Scale 3D world volume cleanly while capping strictly below wearer's own perceived volume
                            float base3dVol = switch (gear) {
                                case 1 -> 0.16F;
                                case 3 -> 0.42F;
                                default -> 0.28F;
                            };
                            float nearbyVol = Math.min(wearerVol * 0.95F, base3dVol * proximity);
                            // Ensure audible 3D volume floor so OpenAL doesn't cull it while still staying below wearerVol
                            nearbyVol = Math.min(wearerVol * 0.95F, Math.max(nearbyVol, wearerVol * 0.55F * proximity));
                            listener.connection.send(new ClientboundSoundPacket(
                                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BEE_LOOP),
                                    SoundSource.PLAYERS,
                                    player.getX(),
                                    crotchY,
                                    player.getZ(),
                                    nearbyVol,
                                    buzzPitch,
                                    seed
                            ));
                        }
                    }
                }
            }

            // Normal crotch drip particle & sound scaled by gear when not climaxing
            if (!isClimaxing) {
                int dripParticleInterval = (gear == 1) ? 16 : (gear == 3 ? 5 : 10);
                int dripSoundInterval = (gear == 1) ? 42 : (gear == 3 ? 16 : 28);
                float dripSoundVol = (gear == 1) ? 0.24F : (gear == 3 ? 0.45F : 0.32F);

                if (player.tickCount % dripParticleInterval == 0) {
                    srvLevel.sendParticles(
                            ParticleTypes.FALLING_DRIPSTONE_WATER,
                            player.getX(), crotchY, player.getZ(),
                            1, 0.05, 0.01, 0.05, 0.0
                    );
                }
                if (player.tickCount % dripSoundInterval == 0) {
                    srvLevel.playSound(
                            null,
                            player.getX(), crotchY, player.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                            SoundSource.PLAYERS,
                            dripSoundVol,
                            1.05F + srvLevel.random.nextFloat() * 0.2F
                    );
                }
            }

            // Climax trigger timer scaled by gear (paused during the 10s post-climax cooldown)
            if (!inPostClimaxCooldown && !isClimaxing) {
                int eggLewdLv = getBodyLewdnessLevel(player);
                int cd = att.getClimaxCooldownTicks();
                int baseMaxCd = (gear == 1) ? 6000 : (gear == 3 ? 600 : 3600);
                int maxCdForGear = eggLewdLv >= 1 ? (int) (baseMaxCd * 0.90F) : baseMaxCd;
                if (cd < 0 || cd > maxCdForGear) {
                    att.setClimaxCooldownTicks(getRandomCooldownForGear(srvLevel, gear, eggLewdLv));
                } else if (cd == 0) {
                    int amp = activeEgg.aphrodisiac() ? 1 : 0;
                    boolean sustained = activeEgg.aphrodisiac() || gear == 3;
                    int dur = sustained ? 400 : (200 + getToyClimaxBonusTicks(eggLewdLv));
                    att.setEggClimaxSustained(sustained);
                    BodyContents bcEgg = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    String eggReason = "体内的跳蛋";
                    if (bcEgg != null) {
                        boolean nippleActive = !bcEgg.nippleSlot().isEmpty()
                                && bcEgg.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())
                                && bcEgg.nippleSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get()) != null
                                && bcEgg.nippleSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get()).enabled();
                        boolean specialActive = !bcEgg.specialSlot().isEmpty()
                                && (bcEgg.specialSlot().is(YsmBodyMod.VIBRATOR_EGG.get())
                                    || ((bcEgg.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || bcEgg.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get()))
                                        && bcEgg.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get()) != null
                                        && bcEgg.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get()).enabled()));
                        if (nippleActive && !specialActive) {
                            eggReason = "胸前的震动乳夹铃铛";
                        } else if (bcEgg.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get())) {
                            eggReason = "体内的震动假阴茎";
                        } else if (bcEgg.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                            eggReason = "体内的远程跳蛋";
                        }
                    }
                    applyClimaxWithReason(player, dur, amp, false, true, true, eggReason);
                    att.setClimaxCooldownTicks(getRandomCooldownForGear(srvLevel, gear, eggLewdLv));
                } else {
                    att.setClimaxCooldownTicks(cd - 1);
                }
            }
        } else {
            if (att.getClimaxCooldownTicks() != -1) {
                att.setClimaxCooldownTicks(-1);
                stopBuzzSoundAround(player);
            }
        }

        // 固定假阴茎 & 假阴茎 / 震动假阴茎：每次主动按下下蹲键触发摩擦判定
        boolean prevSneak = player.getPersistentData().getBoolean("YsmPrevSneak");
        boolean nowSneak = player.isShiftKeyDown();
        player.getPersistentData().putBoolean("YsmPrevSneak", nowSneak);
        if (nowSneak && !prevSneak && att.hasBody()
                && !isClimaxing && !inPostClimaxCooldown
                && att.getPostTrainWeakTicks() <= 0
                && !(player.getVehicle() instanceof PodSeatEntity)) {
            if (att.isOnFixedDildo()) {
                int curChance = player.getPersistentData().contains("YsmFixedDildoChance")
                        ? Math.max(2, Math.min(100, player.getPersistentData().getInt("YsmFixedDildoChance")))
                        : 2;
                double crotchY = player.getY() + 0.56;
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        player.getX(), crotchY, player.getZ(), 2, 0.06, 0.02, 0.06, 0.0);
                srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                        SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.42F, 1.32F);

                if (srvLevel.random.nextInt(100) < curChance) {
                    player.getPersistentData().putInt("YsmFixedDildoChance", 2);
                    int dildoDur = 300 + getToyClimaxBonusTicks(getBodyLewdnessLevel(player));
                    applyClimaxWithReason(player, dildoDur, 0, false, true, true, "固定假阴茎");
                } else {
                    int step = (curChance < 20) ? 2 : 5;
                    int nextChance = Math.min(100, curChance + step);
                    player.getPersistentData().putInt("YsmFixedDildoChance", nextChance);
                }
            } else {
                BodyContents dildoContents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (dildoContents != null && !dildoContents.specialSlot().isEmpty()
                        && dildoContents.specialSlot().getItem() instanceof DildoItem) {
                    ItemStack dildoStack = dildoContents.specialSlot();
                    boolean isVibDildo = dildoStack.is(YsmBodyMod.VIBRATING_DILDO.get());
                    int curChance = att.getLiveDildoChance() >= 0 ? att.getLiveDildoChance() : DildoItem.getCurrentChance(dildoStack);
                    if (isVibDildo) {
                        curChance = Math.max(2, Math.min(20, curChance));
                    }
                    double crotchY = player.getY() + 0.56;
                    srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                            player.getX(), crotchY, player.getZ(), 1, 0.05, 0.01, 0.05, 0.0);
                    srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                            SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.35F, 1.35F);

                    if (srvLevel.random.nextInt(100) < curChance) {
                        att.setLiveDildoChance(2);
                        String reason = isVibDildo ? "体内的震动假阴茎" : "体内的假阴茎";
                        int dildoDur = 300 + getToyClimaxBonusTicks(getBodyLewdnessLevel(player));
                        applyClimaxWithReason(player, dildoDur, 0, false, true, true, reason);
                    } else {
                        int nextChance;
                        if (isVibDildo) {
                            // 震动假阴茎：初始 2%，前 9 次每次 +2% 至第 10 次达到 20%，第 10 次及以后不再变化
                            nextChance = (curChance < 20) ? Math.min(20, curChance + 2) : 20;
                        } else {
                            int step = (curChance < 20) ? 2 : 5;
                            nextChance = Math.min(100, curChance + step);
                        }
                        att.setLiveDildoChance(nextChance);
                    }
                }
            }
        }

        if (att.getChastityReleaseTicks() > 0) {
            att.setChastityReleaseTicks(att.getChastityReleaseTicks() - 1);
        }

        // --- 身体淫乱度 Lv.1~25 持续逻辑 ---
        int lewdLv = getBodyLewdnessLevel(player);
        if (att.getHolyWaterUnlockTicks() > 0) {
            att.setHolyWaterUnlockTicks(att.getHolyWaterUnlockTicks() - 1);
            if (att.getHolyWaterUnlockTicks() == 0 || att.getHolyWaterUnlockTicks() % 100 == 0) {
                syncPostTrainState(player);
            }
        }

        // 清理旧版本遗留的未塞玩具定身修饰器，避免旧存档升级后残留
        AttributeInstance noEggSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (noEggSpeed != null && noEggSpeed.hasModifier(LEWD_NO_EGG_IMMOBILIZE_ID)) {
            noEggSpeed.removeModifier(LEWD_NO_EGG_IMMOBILIZE_ID);
        }
        AttributeInstance noEggJump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (noEggJump != null && noEggJump.hasModifier(LEWD_NO_EGG_JUMP_ID)) {
            noEggJump.removeModifier(LEWD_NO_EGG_JUMP_ID);
        }

        if (att.hasBody() && lewdLv > 0) {
            double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);
            boolean hasEggPlug = hasAnyEggEquipped(player);

            // Lv.2: 无跳蛋也会自己滴水
            if (lewdLv >= 2 && activeEgg == null && !isClimaxing) {
                if (player.tickCount % 32 == 0) {
                    srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                            player.getX(), crotchY, player.getZ(), 1, 0.05, 0.01, 0.05, 0.0);
                }
                if (player.tickCount % 64 == 0) {
                    srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.26F, 1.08F);
                }
            }

            // Lv.3: 走路偶尔发出啾啾声
            if (lewdLv >= 3 && player.onGround() && moveDist > 0.06 && srvLevel.random.nextInt(28) == 0) {
                srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                        SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.38F, 1.55F + srvLevel.random.nextFloat() * 0.25F);
                srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                        SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.25F, 1.30F);
            }

            // Lv.6: 装备玩具后获得对应增益（激活的跳蛋：力量按档位1/2/3；激活的假阴茎：速度按档位1/2/3；乳夹铃铛：急迫）
            if (lewdLv >= 6) {
                BodyContents toyBc = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (toyBc != null) {
                    ItemStack spSlot = toyBc.specialSlot();
                    if (!spSlot.isEmpty()) {
                        if (spSlot.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                            // 普通跳蛋常驻 2 档 -> 力量 II
                            applyAmbientToyBuff(player, MobEffects.DAMAGE_BOOST, 1);
                        } else if (spSlot.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                            RemoteEggData d = spSlot.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                            if (d != null && d.enabled()) {
                                applyAmbientToyBuff(player, MobEffects.DAMAGE_BOOST, d.clampedGear() - 1);
                            }
                        } else if (spSlot.is(YsmBodyMod.VIBRATING_DILDO.get())) {
                            RemoteEggData d = spSlot.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                            if (d != null && d.enabled()) {
                                applyAmbientToyBuff(player, MobEffects.MOVEMENT_SPEED, d.clampedGear() - 1);
                            }
                        }
                    }
                    ItemStack npSlot = toyBc.nippleSlot();
                    if (!npSlot.isEmpty() && npSlot.getItem() instanceof NippleBellClampsItem) {
                        int hasteAmp = 0;
                        if (npSlot.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
                            RemoteEggData d = npSlot.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                            if (d != null && d.enabled()) {
                                hasteAmp = d.clampedGear() - 1;
                            }
                        }
                        applyAmbientToyBuff(player, MobEffects.DIG_SPEED, hasteAmp);
                    }
                }
            }

            // Lv.11: 裆部发出粉色荧光
            if (lewdLv >= 11 && player.tickCount % 6 == 0) {
                srvLevel.sendParticles(PINK_CROTCH_GLOW,
                        player.getX(), crotchY, player.getZ(),
                        2, 0.09, 0.05, 0.09, 0.0);
            }

            // Lv.14: 未塞激活玩具虚弱/疲劳 I
            if (lewdLv >= 14 && !hasEggPlug) {
                MobEffectInstance w = player.getEffect(MobEffects.WEAKNESS);
                if (w == null || w.getDuration() <= 10) {
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, true));
                }
                MobEffectInstance f = player.getEffect(MobEffects.DIG_SLOWDOWN);
                if (f == null || f.getDuration() <= 10) {
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 0, true, false, true));
                }
            }

            // Lv.15: 高潮的时候获得生命恢复效果（哥布林在身体内时不触发生命恢复）
            if (lewdLv >= 15 && isClimaxing && !isGoblinControlling(player)) {
                int regenAmp = isClimaxLevel2 ? 1 : 0;
                MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
                if (regen == null || regen.getAmplifier() < regenAmp || regen.getDuration() <= 5) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, regenAmp, true, false, true));
                }
            }

            // Lv.16: 每 5 分钟公屏发淫语
            if (lewdLv >= 16) {
                int autoChatTicks = player.getPersistentData().getInt("YsmAutoLewdChatTicks") + 1;
                if (autoChatTicks >= 6000) {
                    autoChatTicks = 0;
                    String line = LewdSpeechData.getRandomLine(player.getRandom());
                    player.server.getPlayerList().broadcastSystemMessage(
                            Component.literal("<" + player.getDisplayName().getString() + "> " + line),
                            false
                    );
                }
                player.getPersistentData().putInt("YsmAutoLewdChatTicks", autoChatTicks);
            }

            // Lv.19: 穿戴护甲或裤子激烈运动累计发情高潮
            if (lewdLv >= 19) {
                int arousal = att.getLewdArousal();
                int prevArousal = arousal;
                if (player.tickCount % 20 == 0) {
                    if (isWearingChestOrLegArmor(player) && player.isSprinting() && moveDist > 0.05) {
                        arousal = Math.min(100, arousal + 6);
                    } else if (arousal > 0 && !isClimaxing) {
                        arousal = Math.max(0, arousal - 3);
                    }
                    if (arousal >= 40 && arousal < 100 && !isClimaxing && srvLevel.random.nextFloat() < 0.35F) {
                        srvLevel.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                                SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.55F, 1.05F);
                        player.displayClientMessage(Component.literal("§d" + buildClimaxMoanText(player.getRandom(), 3)), true);
                    }
                    if (arousal >= 100 && !isClimaxing && !inPostClimaxCooldown) {
                        arousal = 0;
                        applyClimaxWithReason(player, 200, 0, false, true, true, "穿戴护甲激烈运动导致发情");
                    }
                    if (arousal != prevArousal) {
                        att.setLewdArousal(arousal);
                        syncPostTrainState(player);
                    }
                }
            } else if (att.getLewdArousal() > 0) {
                att.setLewdArousal(0);
                syncPostTrainState(player);
            }
        } else {
            if (att.getLewdArousal() > 0) {
                att.setLewdArousal(0);
                syncPostTrainState(player);
            }
        }

        if (isSafeGroundPos(player.serverLevel(), player.blockPosition())) {
            att.updateSafePos(player.blockPosition(), player.serverLevel().dimension().location().toString());
        }

        if (att.hasBody()) {
            BodyContents worn = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (worn != null && player.tickCount % 20 == 0) {
                String srvModel = YsmBridge.getServerPlayerYsmModelId(player);
                // 仅在模型 ID 确实不一致时才重新同步，避免打断动作同时快速纠正商店预览切模
                if (!srvModel.isEmpty() && !srvModel.equals(worn.modelId())) {
                    YsmBridge.applyModelToPlayer(player, worn.modelId(), worn.textureId());
                }
            }
        } else {
            String srvModel = YsmBridge.getServerPlayerYsmModelId(player);
            if (!srvModel.isEmpty() && !"default".equals(srvModel)) {
                YsmBridge.applyModelToPlayer(player, "default", "-");
            }
            applySlimeVisuals(player);
            Inventory inv = player.getInventory();
            boolean ejectedAny = false;
            for (int i = 9; i < 36; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            for (int i = 0; i < 4; i++) {
                ItemStack s = inv.armor.get(i);
                if (!s.isEmpty()) {
                    inv.armor.set(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            // Slime form is allowed to equip items in the offhand slot (slot 40)
            if (ejectedAny) {
                player.displayClientMessage(Component.translatable("message.ysmbody.slime_no_bag").withStyle(ChatFormatting.RED), true);
            }
            handleBlackHoleAttraction(player);
        }
    }

    private static double getRadiusForBlackHoleMode(int mode) {
        if (mode <= 0) return 0.0;
        int rangeTier = BlackHoleTotemItem.getRangeTier(mode);
        return switch (rangeTier) {
            case 1 -> 5.0;
            case 2 -> 15.0;
            case 3 -> 25.0;
            case 4 -> 40.0;
            default -> 5.0;
        };
    }

    private static boolean hasClearBlackHoleSight(ServerLevel level, ServerPlayer player, Vec3 targetPos, @org.jetbrains.annotations.Nullable BlockPos ignoredPodBase) {
        Vec3 start = player.getEyePosition();
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(
                start,
                targetPos,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player
        ));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return true;
        }
        if (ignoredPodBase != null && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            BlockPos hitPos = hit.getBlockPos();
            if (hitPos.equals(ignoredPodBase) || hitPos.equals(ignoredPodBase.above())) {
                return true;
            }
        }
        return false;
    }

    private static int getBlackHoleModeFromStack(ItemStack stack) {
        if (stack == null || !stack.is(YsmBodyMod.BODY_SHELL.get())) return 0;
        BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null ? contents.blackHoleMode() : 0;
    }

    private static void handleBlackHoleAttraction(ServerPlayer player) {
        if (!player.isAlive() || player.isDeadOrDying() || player.isSpectator()) {
            return;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody() || player.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
            return;
        }

        ServerLevel level = player.serverLevel();
        // Lv.23 脱离身体后概率被吸回
        int reabsorbTicks = player.getPersistentData().getInt("YsmLewdReabsorbTicks");
        if (reabsorbTicks > 0) {
            player.getPersistentData().putInt("YsmLewdReabsorbTicks", reabsorbTicks - 1);
            int targetEntId = player.getPersistentData().getInt("YsmLewdReabsorbEntityId");
            Entity targetEnt = level.getEntity(targetEntId);
            if (targetEnt == null || !targetEnt.isAlive()) {
                player.getPersistentData().putInt("YsmLewdReabsorbTicks", 0);
            } else if (targetEnt instanceof BodyEntity reBody && reBody.isAlive()) {
                int ejectTicks = player.getPersistentData().getInt("YsmBlackHoleEjectTicks");
                if (ejectTicks > 0) {
                    player.getPersistentData().putInt("YsmBlackHoleEjectTicks", ejectTicks - 1);
                    if (ejectTicks > 5) return;
                }
                Vec3 diff = reBody.position().add(0.0, 0.3, 0.0).subtract(player.position());
                double dist = diff.length();
                if (dist <= 1.35) {
                    player.getPersistentData().putInt("YsmLewdReabsorbTicks", 0);
                    ItemStack stack = reBody.getBodyStack().copy();
                    reBody.discard();
                    enterBody(player, stack);
                    playBlackHoleAbsorbSound(player);
                    return;
                }
                Vec3 pull = player.getDeltaMovement().scale(0.45).add(diff.normalize().scale(0.55));
                player.setDeltaMovement(pull);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.1, 0.1, 0.1, 0.02);
                return;
            }
        }
        Entity nearestTarget = null;
        BlockPos nearestPodPos = null;
        int nearestMode = 0;
        long nowGameTick = level.getGameTime();

        // 优先复用缓存的吸引目标，仅每 4 tick 执行一次 40 格大范围扫描，大幅降低服务端 TPS 消耗
        CachedBlackHoleTarget cached = BLACK_HOLE_CACHE.get(player.getUUID());
        boolean needRescan = (cached == null) || ((nowGameTick - cached.scanTick()) >= 4L);
        if (!needRescan) {
            if (cached.podPos() != null) {
                if (level.isLoaded(cached.podPos())
                        && level.getBlockEntity(cached.podPos()) instanceof BodyPodBlockEntity podBe
                        && !podBe.getStoredBody().isEmpty()
                        && podBe.getBlockState().getBlock() instanceof BodyPodBlock
                        && podBe.getBlockState().getValue(BodyPodBlock.OPEN)) {
                    int m = getBlackHoleModeFromStack(podBe.getStoredBody());
                    if (m > 0) {
                        double r = getRadiusForBlackHoleMode(m);
                        double dSq = player.distanceToSqr(cached.podPos().getX() + 0.5, cached.podPos().getY() + 0.8, cached.podPos().getZ() + 0.5);
                        if (dSq <= r * r) {
                            nearestPodPos = cached.podPos();
                            nearestMode = m;
                        } else {
                            needRescan = true;
                        }
                    } else {
                        needRescan = true;
                    }
                } else {
                    needRescan = true;
                }
            } else if (cached.entityId() >= 0) {
                Entity ent = level.getEntity(cached.entityId());
                if (ent != null && ent.isAlive()) {
                    int m = 0;
                    double r = 0.0;
                    if (ent instanceof BodyEntity be) {
                        m = getBlackHoleModeFromStack(be.getBodyStack());
                        r = getRadiusForBlackHoleMode(m);
                    } else if (ent instanceof ArmorStand stand && stand.getPersistentData().contains("YsmBodyItem")) {
                        ItemStack body = ItemStack.parseOptional(level.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                        m = getBlackHoleModeFromStack(body);
                        r = getRadiusForBlackHoleMode(m);
                    } else if (ent instanceof ItemEntity ie) {
                        m = getBlackHoleModeFromStack(ie.getItem());
                        r = getRadiusForBlackHoleMode(m);
                    } else if (ent instanceof HollowBodyEntity hollow && hollow.isBlackHoleActive() && !hollow.getBodyStack().isEmpty()) {
                        r = 10.0;
                        double d = Math.sqrt(hollow.distanceToSqr(player));
                        int dynStrength = d <= 2.0 ? 6 : (d <= 3.0 ? 5 : (d <= 5.0 ? 3 : (d <= 7.0 ? 2 : 1)));
                        m = BlackHoleTotemItem.encodeMode(2, dynStrength);
                    }
                    if (m > 0 && ent.distanceToSqr(player) <= r * r) {
                        nearestTarget = ent;
                        nearestMode = m;
                    } else {
                        needRescan = true;
                    }
                } else {
                    needRescan = true;
                }
            }
        }

        if (needRescan) {
            double maxScanRadius = 40.5;
            AABB searchBox = player.getBoundingBox().inflate(maxScanRadius);
            double nearestDistSq = Double.MAX_VALUE;

            for (BodyEntity bodyEntity : level.getEntitiesOfClass(BodyEntity.class, searchBox)) {
                if (bodyEntity.isAlive()) {
                    int mode = getBlackHoleModeFromStack(bodyEntity.getBodyStack());
                    if (mode > 0) {
                        double r = getRadiusForBlackHoleMode(mode);
                        double dSq = bodyEntity.distanceToSqr(player);
                        if (dSq <= r * r && dSq < nearestDistSq
                                && hasClearBlackHoleSight(level, player, bodyEntity.position().add(0.0, Math.max(0.3, bodyEntity.getBbHeight() * 0.5), 0.0), null)) {
                            nearestDistSq = dSq;
                            nearestTarget = bodyEntity;
                            nearestPodPos = null;
                            nearestMode = mode;
                        }
                    }
                }
            }

            for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, searchBox)) {
                if (stand.isAlive() && stand.getPersistentData().contains("YsmBodyItem")) {
                    ItemStack body = ItemStack.parseOptional(level.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    int mode = getBlackHoleModeFromStack(body);
                    if (mode > 0) {
                        double r = getRadiusForBlackHoleMode(mode);
                        double dSq = stand.distanceToSqr(player);
                        if (dSq <= r * r && dSq < nearestDistSq
                                && hasClearBlackHoleSight(level, player, stand.position().add(0.0, Math.max(0.3, stand.getBbHeight() * 0.5), 0.0), null)) {
                            nearestDistSq = dSq;
                            nearestTarget = stand;
                            nearestPodPos = null;
                            nearestMode = mode;
                        }
                    }
                }
            }

            for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, searchBox)) {
                if (itemEntity.isAlive()) {
                    int mode = getBlackHoleModeFromStack(itemEntity.getItem());
                    if (mode > 0) {
                        itemEntity.setUnlimitedLifetime();
                        double r = getRadiusForBlackHoleMode(mode);
                        double dSq = itemEntity.distanceToSqr(player);
                        if (dSq <= r * r && dSq < nearestDistSq
                                && hasClearBlackHoleSight(level, player, itemEntity.position().add(0.0, 0.25, 0.0), null)) {
                            nearestDistSq = dSq;
                            nearestTarget = itemEntity;
                            nearestPodPos = null;
                            nearestMode = mode;
                        }
                    }
                }
            }

            for (HollowBodyEntity hollow : level.getEntitiesOfClass(HollowBodyEntity.class, searchBox)) {
                if (hollow.isAlive() && hollow.isBlackHoleActive() && !hollow.getBodyStack().isEmpty()) {
                    double r = 10.0;
                    double dSq = hollow.distanceToSqr(player);
                    if (dSq <= r * r && dSq < nearestDistSq) {
                        double d = Math.sqrt(dSq);
                        int dynStrength = d <= 2.0 ? 6 : (d <= 3.0 ? 5 : (d <= 5.0 ? 3 : (d <= 7.0 ? 2 : 1)));
                        nearestDistSq = dSq;
                        nearestTarget = hollow;
                        nearestPodPos = null;
                        nearestMode = BlackHoleTotemItem.encodeMode(2, dynStrength);
                    }
                }
            }

            // 直接遍历已注册的 loadedPods 集合，避免遍历 6x6 区块内所有方块实体
            for (BlockPos bp : BodyPodBlockEntity.getLoadedPods(level.dimension())) {
                double dSq = player.distanceToSqr(bp.getX() + 0.5, bp.getY() + 0.8, bp.getZ() + 0.5);
                if (dSq > 1600.0 || dSq >= nearestDistSq) continue;
                if (!level.isLoaded(bp)) continue;
                if (level.getBlockEntity(bp) instanceof BodyPodBlockEntity podBe && !podBe.getStoredBody().isEmpty()) {
                    BlockState podState = podBe.getBlockState();
                    if (podState.getBlock() instanceof BodyPodBlock && podState.getValue(BodyPodBlock.OPEN)) {
                        int mode = getBlackHoleModeFromStack(podBe.getStoredBody());
                        if (mode > 0) {
                            double r = getRadiusForBlackHoleMode(mode);
                            if (dSq <= r * r
                                    && hasClearBlackHoleSight(level, player, new Vec3(bp.getX() + 0.5, bp.getY() + 0.8, bp.getZ() + 0.5), bp)) {
                                nearestDistSq = dSq;
                                nearestTarget = null;
                                nearestPodPos = bp;
                                nearestMode = mode;
                            }
                        }
                    }
                }
            }

            if ((nearestTarget != null || nearestPodPos != null) && nearestMode > 0) {
                BLACK_HOLE_CACHE.put(player.getUUID(), new CachedBlackHoleTarget(
                        nearestTarget != null ? nearestTarget.getId() : -1,
                        nearestPodPos,
                        nearestMode,
                        nowGameTick
                ));
            } else {
                BLACK_HOLE_CACHE.put(player.getUUID(), new CachedBlackHoleTarget(-1, null, 0, nowGameTick));
            }
        }

        if ((nearestTarget == null && nearestPodPos == null) || nearestMode <= 0) return;

        int strengthTier = BlackHoleTotemItem.getStrengthTier(nearestMode);
        double pullRadius = getRadiusForBlackHoleMode(nearestMode);
        double enterRadius = switch (strengthTier) {
            case 6 -> 2.15;
            case 5 -> 1.65;
            case 4 -> 1.35;
            default -> 1.15;
        };

        Vec3 targetPos = (nearestPodPos != null)
                ? new Vec3(nearestPodPos.getX() + 0.5, nearestPodPos.getY() + 0.8, nearestPodPos.getZ() + 0.5)
                : nearestTarget.position().add(0.0, Math.max(0.2, nearestTarget.getBbHeight() * 0.4), 0.0);
        Vec3 diff = targetPos.subtract(player.position());
        double dist = diff.length();
        if (dist > pullRadius) return;

        int ejectTicks = player.getPersistentData().getInt("YsmBlackHoleEjectTicks");
        if (ejectTicks > 0) {
            player.getPersistentData().putInt("YsmBlackHoleEjectTicks", ejectTicks - 1);
            // 前 3 tick 让史莱姆短促弹出，不施加吸力
            if (ejectTicks > 5) {
                return;
            }
            // 后 5 tick 快速拉回吸收，动画更短促利落
            Vec3 pullDir = diff.normalize();
            double pullRatio = (6 - ejectTicks) / 5.0;
            Vec3 pullMotion = player.getDeltaMovement().scale(0.55).add(pullDir.scale(0.24 + 0.36 * pullRatio));
            player.setDeltaMovement(pullMotion);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 0.25, player.getZ(), 2, 0.1, 0.1, 0.1, 0.05);
            return;
        }

        if (dist <= enterRadius) {
            boolean absorbed = false;
            if (nearestPodPos != null) {
                if (level.getBlockEntity(nearestPodPos) instanceof BodyPodBlockEntity podBe && !podBe.getStoredBody().isEmpty()) {
                    BlockState podState = podBe.getBlockState();
                    if (podState.getBlock() instanceof BodyPodBlock && podState.getValue(BodyPodBlock.OPEN)) {
                        ItemStack stack = podBe.extractStoredBody();
                        enterBody(player, stack);
                        BodyPodBlock.seatPlayerInPod(level, nearestPodPos, podState, player);
                        if (podBe.isBrainwashPod()) {
                            BodyPodBlock.setDoorOpen(level, nearestPodPos, podState, false);
                            if (podBe.isAutoStart()) {
                                podBe.startTraining();
                            }
                        }
                        absorbed = true;
                    }
                }
            } else if (nearestTarget instanceof BodyEntity bodyEntity) {
                ItemStack stack = bodyEntity.getBodyStack().copy();
                bodyEntity.discard();
                enterBody(player, stack);
                absorbed = true;
            } else if (nearestTarget instanceof ArmorStand stand) {
                ItemStack body = ItemStack.parseOptional(level.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    enterBody(player, body);
                    absorbed = true;
                }
            } else if (nearestTarget instanceof ItemEntity itemEntity) {
                ItemStack stack = itemEntity.getItem().copyWithCount(1);
                itemEntity.getItem().shrink(1);
                if (itemEntity.getItem().isEmpty()) {
                    itemEntity.discard();
                }
                enterBody(player, stack);
                absorbed = true;
            } else if (nearestTarget instanceof HollowBodyEntity hollow) {
                hollow.setBlackHoleActive(false);
                ItemStack stack = hollow.getBodyStack().copy();
                BodyContents c = stack.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null) {
                    String mId = c.modelId();
                    String tId = c.textureId();
                    String dName = c.modelDisplayName();
                    if ("default".equals(mId) || YsmModelCatalog.isHollowExcludedModel(mId, dName)
                            || !YsmModelCatalog.isRuntimeVerifiedIfAvailable(mId)) {
                        YsmModelCatalog.ModelEntry picked = YsmModelCatalog.pickRandomModel(level);
                        mId = picked.modelId();
                        tId = picked.textureId();
                        dName = mId;
                    }
                    BodyContents updatedContents = BodyContents.createFresh(mId, tId, dName, c.buyerName())
                            .withStoredSlots(c.storedSlots())
                            .withSpecialSlot(c.specialSlot())
                            .withBlackHoleMode(0)
                            .withHollowBody(true);
                    stack.set(YsmBodyMod.BODY_CONTENTS.get(), updatedContents);
                }
                hollow.discard();
                enterBody(player, stack);
                boolean hasBrainwashHelmet = HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD));
                boolean hasBrainwashLegs = HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS));
                int climaxDur = hasBrainwashHelmet ? 600 : 300;
                int soulBindDur = hasBrainwashHelmet ? 1200 : 600;
                int climaxAmp = hasBrainwashLegs ? 1 : 0;
                applyClimaxWithReason(player, climaxDur, climaxAmp, false, true, true, "被空体怪强行吸入");
                player.getPersistentData().putBoolean("YsmHollowAbsorbClimaxSafe", true);
                for (Entity mobEnt : level.getAllEntities()) {
                    if (mobEnt instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == player) {
                        mob.setTarget(null);
                    }
                }
                player.addEffect(new MobEffectInstance(YsmBodyMod.SOUL_BINDING_EFFECT, soulBindDur, 0, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 4, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4, true, false, true));
                absorbed = true;
            }
            if (absorbed) {
                playBlackHoleAbsorbSound(player);
            }
            return;
        }

        Vec3 dir = diff.normalize();
        double closeness = 1.0 - Math.min(dist / pullRadius, 1.0);
        double damping;
        double pullStrength;
        switch (strengthTier) {
            case 1 -> { // 弱
                damping = 0.88;
                pullStrength = 0.025 + closeness * 0.03;
            }
            case 2 -> { // 中（对应原引力）
                damping = 0.82;
                pullStrength = 0.055 + closeness * 0.055;
            }
            case 3 -> { // 强
                damping = 0.72;
                pullStrength = 0.13 + closeness * 0.20;
            }
            case 4 -> { // 极强（对应原黑洞）
                damping = 0.60;
                pullStrength = 0.25 + closeness * 0.45;
            }
            case 5 -> { // 黑洞
                damping = 0.45;
                pullStrength = 0.50 + closeness * 0.75;
            }
            default -> { // 6: 超级黑洞（玩家能察觉瞬间剧烈拉扯，但完全反应不过来、无法反制即被吸入）
                damping = 0.22;
                pullStrength = 1.25 + closeness * 1.65;
            }
        }
        Vec3 newMotion = player.getDeltaMovement().scale(damping).add(dir.scale(pullStrength));
        player.setDeltaMovement(newMotion);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
    }


    private static final ThreadLocal<Boolean> UPGRADING_CLIMAX_GUARD = ThreadLocal.withInitial(() -> false);
    private static final String CLIMAX_SCOREBOARD_OBJ = "ysm_climax_count";
    private static boolean pendingRestoreDeathMessages = false;

    private static void lockClimaxScoreDisplayName(MinecraftServer server, String realName) {
        if (server == null || realName == null || realName.isBlank()) return;
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(CLIMAX_SCOREBOARD_OBJ);
        if (obj == null) return;
        ScoreHolder holder = ScoreHolder.forNameOnly(realName);
        if (scoreboard.getPlayerScoreInfo(holder, obj) != null) {
            scoreboard.getOrCreatePlayerScore(holder, obj).display(Component.literal(realName));
        }
    }

    private static void clearHollowBodyClimaxScore(MinecraftServer server) {
        if (server == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(CLIMAX_SCOREBOARD_OBJ);
        if (obj != null) {
            scoreboard.resetSinglePlayerScore(ScoreHolder.forNameOnly("空体怪"), obj);
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                lockClimaxScoreDisplayName(server, sp.getGameProfile().getName());
            }
        }
    }

    private static void incrementClimaxScore(ServerPlayer player) {
        if (player == null || player.server == null) return;
        Scoreboard scoreboard = player.server.getScoreboard();
        Objective obj = scoreboard.getObjective(CLIMAX_SCOREBOARD_OBJ);
        if (obj == null) {
            obj = scoreboard.addObjective(
                    CLIMAX_SCOREBOARD_OBJ,
                    ObjectiveCriteria.DUMMY,
                    Component.literal("§d高潮次数"),
                    ObjectiveCriteria.RenderType.INTEGER,
                    true,
                    null
            );
            if (scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR) == null) {
                scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, obj);
            }
        }
        // 清理服务器内残留的“空体怪”高潮计分项
        scoreboard.resetSinglePlayerScore(ScoreHolder.forNameOnly("空体怪"), obj);
        // 始终使用玩家真实游戏名作为 ScoreHolder，并锁定侧边栏显示名为真实 ID，防止被空体怪显示名覆盖
        String realName = player.getGameProfile().getName();
        var scoreAccess = scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly(realName), obj);
        scoreAccess.increment();
        scoreAccess.display(Component.literal(realName));
    }

    @SubscribeEvent
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        if (pendingRestoreDeathMessages) {
            pendingRestoreDeathMessages = false;
            event.getServer().getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES).set(true, event.getServer());
        }
    }

    @SubscribeEvent
    public static void onClimaxShieldBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getBlocked()) return;
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            // 高潮期间使用护盾被攻击后立马破盾
            player.getCooldowns().addCooldown(Items.SHIELD, 100);
            player.stopUsingItem();
            player.level().broadcastEntityEvent(player, (byte) 30);
        }
    }


    @SubscribeEvent
    public static void onPodInWallDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getVehicle() instanceof PodSeatEntity
                && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        // 记录箭矢高潮来源（供屏幕下方提示使用）
        if (event.getEntity() instanceof ServerPlayer hitPlayer
                && event.getSource().getDirectEntity() instanceof AbstractArrow hitArrow) {
            if (hitArrow.getPersistentData().getBoolean("YsmClimaxArcherArrow")) {
                hitPlayer.getPersistentData().putString("YsmPendingClimaxReason", "被高潮射手射中");
                hitPlayer.getPersistentData().putLong("YsmPendingClimaxTick", hitPlayer.level().getGameTime());
            } else if (hitArrow instanceof Arrow regularArrow) {
                ItemStack pickup = regularArrow.getPickupItemStackOrigin();
                PotionContents pc = pickup.isEmpty() ? null : pickup.get(DataComponents.POTION_CONTENTS);
                if (pc != null && (pc.is(YsmBodyMod.APHRODISIAC_POTION_1) || pc.is(YsmBodyMod.APHRODISIAC_POTION_2))) {
                    hitPlayer.getPersistentData().putString("YsmPendingClimaxReason", "被催情之箭射中");
                    hitPlayer.getPersistentData().putLong("YsmPendingClimaxTick", hitPlayer.level().getGameTime());
                }
            }
        }
        // 仅当玩家被命中时“已经处于高潮状态”，才标记拦截刷新/叠加；冷却期或非高潮状态绝不拦截
        if (event.getEntity() instanceof ServerPlayer player
                && event.getSource().getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentData().getBoolean("YsmClimaxArcherArrow")
                && player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            player.getPersistentData().putLong("YsmArcherBlockClimaxTick", player.level().getGameTime());
        }
        // 高潮射手对处于高潮状态的玩家伤害翻倍
        if (event.getEntity() instanceof ServerPlayer targetPlayer
                && targetPlayer.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            boolean fromClimaxArcher = event.getSource().getEntity() instanceof ClimaxArcherEntity
                    || (event.getSource().getDirectEntity() instanceof AbstractArrow arr
                        && arr.getPersistentData().getBoolean("YsmClimaxArcherArrow"));
            if (fromClimaxArcher) {
                event.setAmount(event.getAmount() * 2.0F);
            }
        }
    }

    public static boolean isInBrainwashPodSeat(Player player) {
        if (player != null && player.getVehicle() instanceof PodSeatEntity seat) {
            if (player.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe) {
                return podBe.isBrainwashPod();
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerLoggedInClearHollowScore(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearHollowBodyClimaxScore(player.server);
            lockClimaxScoreDisplayName(player.server, player.getGameProfile().getName());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOutPodCleanup(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BLACK_HOLE_CACHE.remove(player.getUUID());
        player.getData(YsmBodyMod.PLAYER_BODY).clearFixedDildo();
        flushDynamicBodyState(player, false);
        if (player.getVehicle() instanceof PodSeatEntity seat) {
            BlockPos podPos = seat.getPodPos();
            Level lvl = player.level();
            player.stopRiding();
            seat.discard();
            if (lvl.getBlockEntity(podPos) instanceof BodyPodBlockEntity podBe) {
                if (!podBe.hasOccupant() && podBe.isTrainingActive()) {
                    podBe.stopTraining(false);
                }
            }
        }
    }

    private static boolean isBlockedByLockedCabinet(Level level, BlockPos pos, Player player) {
        if (level == null || pos == null || player == null) return false;
        if (player.getAbilities().instabuild) return false;
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof BodyPodBlock podBlock && podBlock.getPodType() == BodyPodBlock.PodType.CABINET) {
            BlockPos basePos = BodyPodBlock.getBasePos(pos, st);
            if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe && podBe.isCabinetLocked()) {
                return !BodyPodBlock.playerHoldsMatchingKey(player, podBe);
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodBlockBreak(BlockEvent.BreakEvent event) {
        if (isInBrainwashPodSeat(event.getPlayer()) || isGoblinControlling(event.getPlayer())) {
            event.setCanceled(true);
            return;
        }
        if (event.getLevel() instanceof Level lvl && isBlockedByLockedCabinet(lvl, event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
            if (event.getPlayer() != null) {
                event.getPlayer().displayClientMessage(Component.literal("§c该身体展示柜已上锁，无法破坏！"), true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (isInBrainwashPodSeat(event.getEntity()) || isGoblinControlling(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (isBlockedByLockedCabinet(event.getLevel(), event.getPos(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isInBrainwashPodSeat(event.getEntity()) || isGoblinControlling(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (isGoblinControlling(player)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        if (!isInBrainwashPodSeat(player)) return;
        PodSeatEntity seat = (PodSeatEntity) player.getVehicle();
        BlockPos clickedPos = event.getPos();
        BlockState clickedState = event.getLevel().getBlockState(clickedPos);
        boolean isOwnPod = clickedState.getBlock() instanceof BodyPodBlock
                && BodyPodBlock.getBasePos(clickedPos, clickedState).equals(seat.getPodPos());
        if (!isOwnPod) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        // 在洗脑舱内右键自己的洗脑舱：仅允许开关门，禁止触发手持物品效果
        if (!event.getItemStack().isEmpty()) {
            if (!event.getLevel().isClientSide && player instanceof ServerPlayer sp
                    && event.getHand() == InteractionHand.MAIN_HAND) {
                BlockPos basePos = seat.getPodPos();
                BlockState baseState = event.getLevel().getBlockState(basePos);
                if (event.getLevel().getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe) {
                    if (podBe.isLocked() && podBe.isTrainingActive()) {
                        sp.displayClientMessage(Component.literal("§c洗脑舱门已锁定，调教进行中无法打开！"), true);
                    } else {
                        boolean nextOpen = !baseState.getValue(BodyPodBlock.OPEN);
                        BodyPodBlock.setDoorOpen(event.getLevel(), basePos, baseState, nextOpen);
                    }
                }
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isInBrainwashPodSeat(event.getEntity()) || isGoblinControlling(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isInBrainwashPodSeat(event.getEntity()) || isGoblinControlling(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClimaxBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player == null) return;
        if (isInBrainwashPodSeat(player)) {
            event.setNewSpeed(0.0F);
            event.setCanceled(true);
            return;
        }
        if (event.getPosition().isPresent() && isBlockedByLockedCabinet(player.level(), event.getPosition().get(), player)) {
            event.setNewSpeed(0.0F);
            event.setCanceled(true);
            return;
        }
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            // 等效挖掘疲劳 V 的挖掘减速（内置于高潮效果，不显示额外状态图标）
            event.setNewSpeed(event.getNewSpeed() * 0.0027F);
        }
    }

    @SubscribeEvent
    public static void onClimaxArcherEffectApplicable(MobEffectEvent.Applicable event) {
        if (UPGRADING_CLIMAX_GUARD.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || !inst.is(YsmBodyMod.CLIMAX_EFFECT)) return;
        long hitTick = player.getPersistentData().getLong("YsmArcherBlockClimaxTick");
        if (hitTick > 0 && Math.abs(player.level().getGameTime() - hitTick) <= 1) {
            player.getPersistentData().remove("YsmArcherBlockClimaxTick");
            if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerShootAphrodisiacArrow(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(arrow.getOwner() instanceof Player)) return;
        ItemStack pickup = arrow.getPickupItemStackOrigin();
        if (pickup.isEmpty()) return;
        PotionContents pc = pickup.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return;
        // 玩家射出的催情之箭 I / II 均延长至 10 秒 (200 ticks)
        if (pc.is(YsmBodyMod.APHRODISIAC_POTION_2)) {
            arrow.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 200, 1));
        } else if (pc.is(YsmBodyMod.APHRODISIAC_POTION_1)) {
            arrow.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 200, 0));
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof PodSeatEntity seat) {
            if (event.getEntityMounting() instanceof ServerPlayer sp) {
                long graceUntil = sp.getPersistentData().getLong("YsmPodMountGraceUntil");
                if (seat.isLockedTraining() || sp.level().getGameTime() < graceUntil) {
                    event.setCanceled(true);
                }
            }
        }
    }


    private static void tryTriggerChestplateClimax(ServerPlayer player, float chance, String reason) {
        if (player == null || player.isSpectator()) return;
        if (!HollowBodyEntity.isBrainwashChestplate(player.getItemBySlot(EquipmentSlot.CHEST))) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.getPostClimaxImmunityTicks() > 0) return;
        MobEffectInstance existing = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (existing != null && existing.getAmplifier() >= 1) return; // 已是高潮 II 不再重复触发
        if (player.getRandom().nextFloat() < chance) {
            if (existing == null) {
                // 首次触发：12 秒 (240 ticks) 高潮 I
                applyClimaxWithReason(player, 240, 0, false, true, true, reason);
            } else {
                // 高潮 I 期间再次触发：获得剩余时长的高潮 II
                applyClimaxWithReason(player, Math.max(1, existing.getDuration()), 1, false, true, true, reason);
            }
        }
    }

    private static void applyAmbientToyBuff(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amp) {
        MobEffectInstance cur = player.getEffect(effect);
        if (cur == null) {
            player.addEffect(new MobEffectInstance(effect, 40, amp, true, false, true));
        } else if (cur.getAmplifier() < amp) {
            player.addEffect(new MobEffectInstance(effect, 40, amp, true, false, true));
        } else if (cur.getAmplifier() == amp && cur.getDuration() <= 10) {
            player.addEffect(new MobEffectInstance(effect, 40, amp, true, false, true));
        } else if (cur.isAmbient() && cur.getDuration() <= 45 && cur.getAmplifier() != amp) {
            player.removeEffect(effect);
            player.addEffect(new MobEffectInstance(effect, 40, amp, true, false, true));
        }
    }

    public static boolean isWearingChestOrLegArmor(Player player) {
        if (player == null) return false;
        return !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
    }

    private static void addLewdArousalOnAction(ServerPlayer player, int amount) {
        if (player == null || player.isSpectator()) return;
        if (getBodyLewdnessLevel(player) < 19 || !isWearingChestOrLegArmor(player)) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.getPostClimaxImmunityTicks() > 0 || player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) return;
        int next = Math.min(100, att.getLewdArousal() + amount);
        if (next >= 100) {
            att.setLewdArousal(0);
            syncPostTrainState(player);
            applyClimaxWithReason(player, 200, 0, false, true, true, "穿戴护甲激烈运动导致发情");
        } else {
            att.setLewdArousal(next);
            syncPostTrainState(player);
        }
    }

    private static java.lang.reflect.Field cachedMerchantMenuTraderField = null;
    private static boolean merchantMenuFieldLookedUp = false;

    private static Merchant getMerchantFromMenu(MerchantMenu menu) {
        if (!merchantMenuFieldLookedUp) {
            merchantMenuFieldLookedUp = true;
            for (var f : MerchantMenu.class.getDeclaredFields()) {
                if (Merchant.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    cachedMerchantMenuTraderField = f;
                    break;
                }
            }
        }
        if (cachedMerchantMenuTraderField != null) {
            try {
                Object val = cachedMerchantMenuTraderField.get(menu);
                if (val instanceof Merchant m) return m;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    // 玩具商保底收购项 + Lv.13 村民交易自带 25% 折扣，玩具商半价 (50%)
    @SubscribeEvent
    public static void onVillagerTradeOpenDiscount(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getContainer() instanceof MerchantMenu merchantMenu)) return;

        Merchant trader = getMerchantFromMenu(merchantMenu);
        if (!(trader instanceof Villager villager)) return;

        boolean isToyMerchant = villager.getVillagerData().getProfession() == YsmBodyMod.TOY_MERCHANT_PROFESSION.get();
        if (isToyMerchant) {
            ToyMerchantTrades.ensureGuaranteedOffers(villager);
        }

        if (getBodyLewdnessLevel(player) < 13) return;
        for (MerchantOffer offer : villager.getOffers()) {
            int curCost = offer.getCostA().getCount();
            if (curCost <= 1) continue;
            int discount;
            if (isToyMerchant) {
                int target = Math.max(1, curCost / 2);
                discount = curCost - target;
            } else {
                discount = Math.max(1, Math.round(curCost * 0.25F));
                discount = Math.min(curCost - 1, discount);
            }
            if (discount > 0) {
                offer.addToSpecialPriceDiff(-discount);
            }
        }
    }

    @SubscribeEvent
    public static void onChestplateAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.10F, "穿着洗脑员战斗服攻击");
            addLewdArousalOnAction(player, 10);
        }
    }

    @SubscribeEvent
    public static void onChestplateRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent
    public static void onChestplateRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent
    public static void onChestplateInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent
    public static void onChestplateJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            GoblinEntity clingingGoblin = findGoblinOnPlayer(player);
            if (clingingGoblin != null && clingingGoblin.getGoblinState() == GoblinEntity.STATE_CLINGING_PLAYER) {
                clingingGoblin.onHostJump(player);
            }
            if (att.isOnFixedDildo()) {
                leaveFixedDildo(player, false);
            }
            if (att.hasBody() && hasNippleBellClamps(player)) {
                ServerLevel srvLevel = player.serverLevel();
                playNippleBellSound(srvLevel, player, 1.0F);
                if (!player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)
                        && att.getPostClimaxImmunityTicks() <= 0
                        && !(player.getVehicle() instanceof PodSeatEntity)) {
                    BodyContents bc = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (bc != null && !bc.nippleSlot().isEmpty() && bc.nippleSlot().getItem() instanceof NippleBellClampsItem) {
                        ItemStack bellStack = bc.nippleSlot();
                        int curBell = att.getLiveBellChance() >= 0
                                ? att.getLiveBellChance()
                                : NippleBellClampsItem.getCurrentChance(bellStack);
                        curBell = Math.max(NippleBellClampsItem.INITIAL_CHANCE, Math.min(NippleBellClampsItem.MAX_CHANCE, curBell));
                        if (srvLevel.random.nextInt(100) < curBell) {
                            att.setLiveBellChance(NippleBellClampsItem.INITIAL_CHANCE);
                            String reason = bellStack.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())
                                    ? "胸前的震动乳夹铃铛" : "胸前的乳夹铃铛";
                            int dur = 240 + getToyClimaxBonusTicks(getBodyLewdnessLevel(player));
                            applyClimaxWithReason(player, dur, 0, false, true, true, reason);
                        } else {
                            int nextBell = (curBell < NippleBellClampsItem.MAX_CHANCE)
                                    ? Math.min(NippleBellClampsItem.MAX_CHANCE, curBell + 2)
                                    : NippleBellClampsItem.MAX_CHANCE;
                            att.setLiveBellChance(nextBell);
                        }
                    }
                }
            }
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服跳跃");
            addLewdArousalOnAction(player, 12);
        }
    }

    @SubscribeEvent
    public static void onBrainwashArmorEquipped(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getSlot().isArmor()) return;
        ItemStack to = event.getTo();
        ItemStack from = event.getFrom();
        if (HollowBodyEntity.isBrainwashHelmet(to) && !ItemStack.isSameItem(from, to)) {
            // 穿戴洗脑头盔改为金属头盔穿戴音效
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.95F);
        } else if (HollowBodyEntity.isBrainwashBoots(to) && !ItemStack.isSameItem(from, to)) {
            // 高跟鞋穿戴轻盈木跟声 (07A)
            player.level().playSound(null, player.blockPosition(), YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.82F, 1.00F);
        } else if (HollowBodyEntity.isBrainwashArmor(to) && !ItemStack.isSameItem(from, to)) {
            // 色气紧身胶衣穿戴音效：柔和贴身滑动 + 轻微湿润紧致吸附声
            player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.85F, 1.35F);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.45F, 1.45F);
        }
    }

    @SubscribeEvent
    public static void onBrainwashLeggingsClimaxUpgrade(MobEffectEvent.Added event) {
        if (UPGRADING_CLIMAX_GUARD.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || !inst.is(YsmBodyMod.CLIMAX_EFFECT)) return;

        int prevAmp = player.getPersistentData().contains("YsmLastClimaxAmp")
                ? player.getPersistentData().getInt("YsmLastClimaxAmp") : -1;
        if (prevAmp < 0) {
            incrementClimaxScore(player);
        }

        // 外部来源（催情药水、催情之箭、高潮射手等）的高潮播报，不计入身体淫乱度
        if (!INTERNAL_CLIMAX_ANNOUNCED.get()) {
            if (prevAmp < 0) {
                player.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness", false);
            }
            String reason = "催情药水";
            long pendingTick = player.getPersistentData().getLong("YsmPendingClimaxTick");
            if (Math.abs(player.level().getGameTime() - pendingTick) <= 3) {
                String pending = player.getPersistentData().getString("YsmPendingClimaxReason");
                if (!pending.isBlank()) {
                    reason = pending;
                }
                player.getPersistentData().remove("YsmPendingClimaxReason");
            }
            if (prevAmp < 0) {
                broadcastClimaxActionBar(player, reason, false);
            } else if (prevAmp == 0 && inst.getAmplifier() >= 1) {
                broadcastClimaxActionBar(player, reason, true);
            }
        }

        // 洗脑员下装 或 身体淫乱度 Lv.15+：高潮 I 自动升级为高潮 II
        boolean lv15Upgrade = getBodyLewdnessLevel(player) >= 17;
        if (inst.getAmplifier() == 0 && (HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS)) || lv15Upgrade)) {
            UPGRADING_CLIMAX_GUARD.set(true);
            INTERNAL_CLIMAX_ANNOUNCED.set(true);
            try {
                player.addEffect(new MobEffectInstance(
                        YsmBodyMod.CLIMAX_EFFECT,
                        inst.getDuration(),
                        1,
                        inst.isAmbient(),
                        inst.isVisible(),
                        inst.showIcon()
                ));
            } finally {
                INTERNAL_CLIMAX_ANNOUNCED.set(false);
                UPGRADING_CLIMAX_GUARD.set(false);
            }
            if (prevAmp == 0) {
                broadcastClimaxActionBar(player, "洗脑员下装", true);
            }
        }
    }

    private static String insertGentleMoans(net.minecraft.util.RandomSource rand, String raw) {
        if (raw == null || raw.isEmpty()) return "嗯♡";
        String[] moans = {"…嗯♡", "…哈啊♡", "♡", "…呜♡"};
        if (raw.length() <= 2) {
            return raw + moans[rand.nextInt(moans.length)];
        }
        int mid = raw.length() / 2;
        return raw.substring(0, mid) + moans[rand.nextInt(moans.length)] + raw.substring(mid) + "♡";
    }

    private static String buildInterruptedMoan(net.minecraft.util.RandomSource rand, String raw) {
        String prefix = "";
        if (raw != null && raw.length() >= 2) {
            int cut = Math.max(1, Math.min(raw.length() - 1, 1 + rand.nextInt(Math.max(1, raw.length() / 2))));
            prefix = raw.substring(0, cut) + "…";
        }
        String[] tails = {
                "啊♡嗯嗯~齁哦哦♡~",
                "呜嗯~♡哈啊♡受不了了~♡",
                "嗯啊♡~不行了~齁哦♡~",
                "哈啊~♡嗯嗯嗯♡~"
        };
        return prefix + tails[rand.nextInt(tails.length)];
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseChastityKeyItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        ItemStack st = event.getItemStack();
        if (st.is(YsmBodyMod.CHASTITY_KEY.get())) {
            if (tryUnlockChastityLockWithItem(sp, st)) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null) return;
        int lewdLv = getBodyLewdnessLevel(player);
        String raw = event.getRawText();
        String transformed = null;

        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            int len = (raw == null) ? 1 : Math.max(1, raw.codePointCount(0, raw.length()));
            transformed = buildClimaxMoanText(player.getRandom(), len);
        } else if (hasLewdSpeech(player)) {
            transformed = LewdSpeechData.getRandomLine(player.getRandom());
        } else if (lewdLv >= 18 && player.getRandom().nextFloat() < 0.45F) {
            transformed = buildInterruptedMoan(player.getRandom(), raw);
        } else if (lewdLv >= 9) {
            transformed = insertGentleMoans(player.getRandom(), raw);
        }

        if (transformed != null) {
            event.setMessage(Component.literal(transformed));
        }
    }

    public static String buildClimaxMoanText(net.minecraft.util.RandomSource random, int originalLen) {
        int targetLen = Math.max(4, originalLen + 3);
        StringBuilder sb = new StringBuilder();
        int remaining = targetLen;
        while (remaining > 0) {
            boolean typeA = random.nextBoolean();
            // Decide segment length (minimum 3 chars so e.g. "嗯嗯♡" or "齁哦♡" has body + '♡')
            int segLen;
            if (remaining <= 7) {
                segLen = remaining;
            } else {
                int maxSeg = Math.min(8, remaining - 3);
                segLen = 4 + random.nextInt(Math.max(1, maxSeg - 3));
            }
            if (typeA && segLen >= 3) {
                sb.append("齁");
                sb.append("哦".repeat(segLen - 2));
                sb.append("♡");
            } else if (segLen >= 2) {
                sb.append("嗯".repeat(segLen - 1));
                sb.append("♡");
            } else {
                sb.append("♡");
            }
            remaining -= segLen;
        }
        return sb.toString();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            att.clearFixedDildo();
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) applyBodyVisuals(player, contents);
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
            syncShopState(player);
            syncPostTrainState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) applyBodyVisuals(player, contents);
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
            syncPostTrainState(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            PlayerBodyAttachment att = target.getData(YsmBodyMod.PLAYER_BODY);
            PacketDistributor.sendToPlayer(
                    viewer,
                    new SyncBodyStatePayload(target.getId(), att.getEquippedBody())
            );
        }
    }

    private static String getFormattedEquippedBodyName(Player player, BodyContents contents) {
        if (contents.hollowBody()) {
            return "空体怪（" + player.getGameProfile().getName() + "）";
        }
        return contents.getEffectiveOverheadName();
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Player player = event.getEntity();
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                event.setDisplayname(Component.literal(getFormattedEquippedBodyName(player, contents)));
                return;
            }
        }
        event.setDisplayname(Component.literal(player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
        Player player = event.getEntity();
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                event.setDisplayName(Component.literal(getFormattedEquippedBodyName(player, contents)));
                return;
            }
        }
        event.setDisplayName(Component.literal(player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        if (left.is(YsmBodyMod.BODY_SHELL.get()) && event.getRight().isEmpty()) {
            String newName = event.getName();
            BodyContents contents = left.get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null && newName != null && !newName.isBlank()) {
                ItemStack out = left.copy();
                BodyContents updated = contents.withCustomName(newName);
                out.set(YsmBodyMod.BODY_CONTENTS.get(), updated);
                out.set(DataComponents.CUSTOM_NAME, Component.literal(newName).withStyle(ChatFormatting.AQUA));
                event.setOutput(out);
                event.setCost(1);
                event.setMaterialCost(0);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractArmorStandSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ArmorStand stand)) return;
        if (event.getLevel().isClientSide) return;
        if (handleArmorStandServer(event.getEntity(), stand, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractArmorStandGeneral(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ArmorStand stand)) return;
        if (event.getLevel().isClientSide) return;
        if (handleArmorStandServer(event.getEntity(), stand, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean handleArmorStandServer(Player player, ArmorStand stand, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        ItemStack held = serverPlayer.getItemInHand(hand);
        boolean hasStoredBody = stand.getPersistentData().contains("YsmBodyItem");

        // Block offhand from ever placing armor/items onto an ArmorStand that holds a body
        if (hand != InteractionHand.MAIN_HAND) {
            return hasStoredBody;
        }

        PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);

        if (held.is(YsmBodyMod.BODY_SHELL.get())) {
            ItemStack existing = hasStoredBody
                    ? ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"))
                    : ItemStack.EMPTY;

            ItemStack toPlace = held.copyWithCount(1);
            stand.getPersistentData().put("YsmBodyItem", toPlace.save(serverPlayer.registryAccess()));
            stand.getPersistentData().putString("YsmStandAnim", "idle");
            stand.getPersistentData().putInt("YsmStandFrame", 0);
            stand.setCustomName(null);
            stand.setCustomNameVisible(false);
            stand.setShowArms(true);

            if (!serverPlayer.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (!existing.isEmpty()) {
                serverPlayer.getInventory().placeItemBackInInventory(existing);
            }
            syncArmorStandToClients(stand, toPlace, "idle", 0);
            serverPlayer.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        } else if (hasStoredBody) {
            // Black Hole Totem & Lewd Totem ONLY work when equipped in OFFHAND (bind/unbind like Mystic Totem)
            ItemStack offhandStack = serverPlayer.getOffhandItem();
            if (offhandStack.getItem() instanceof BlackHoleTotemItem) {
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                ItemStack updated = BlackHoleTotemItem.tryToggleBlackHoleOnBodyStack(serverPlayer, offhandStack, body);
                if (updated != null) {
                    stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                    String anim = stand.getPersistentData().getString("YsmStandAnim");
                    if (anim.isEmpty()) anim = "idle";
                    int frame = stand.getPersistentData().getInt("YsmStandFrame");
                    syncArmorStandToClients(stand, updated, anim, frame);
                }
                return true;
            }
            if (offhandStack.getItem() instanceof LewdTotemItem) {
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                ItemStack updated = LewdTotemItem.tryToggleLewdOnBodyStack(serverPlayer, offhandStack, body);
                if (updated != null) {
                    stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                    String anim = stand.getPersistentData().getString("YsmStandAnim");
                    if (anim.isEmpty()) anim = "idle";
                    int frame = stand.getPersistentData().getInt("YsmStandFrame");
                    syncArmorStandToClients(stand, updated, anim, frame);
                }
                return true;
            }
            // Whenever the ArmorStand has a body, NEVER allow vanilla equipment/item placement onto the stand!
            if (!att.hasBody()) {
                if (serverPlayer.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
                    serverPlayer.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
                    return true;
                }
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                if (isBlackHoleEjecting(serverPlayer)) {
                    return true;
                }
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    enterBody(serverPlayer, body);
                }
                return true;
            } else if (serverPlayer.isShiftKeyDown()) {
                // Req 6: Sneak + right-click retrieves the body from the ArmorStand into player's inventory
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    serverPlayer.getInventory().placeItemBackInInventory(body);
                }
                serverPlayer.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
                return true;
            } else {
                // Req 6: Normal right-click ONLY triggers Mystic Totem if held in offhand; otherwise no action (and blocks vanilla armor placement)
                ItemStack offhand = serverPlayer.getOffhandItem();
                if (offhand.getItem() instanceof MysticTotemItem) {
                    ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    ItemStack updated = MysticTotemItem.tryToggleCurseOnBodyStack(serverPlayer, offhand, body, stand.blockPosition());
                    if (updated != null) {
                        stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, updated, anim, frame);
                    }
                }
                return true;
            }
        }
        return false;
    }

    public static void handleArmorStandPoseUpdate(ServerPlayer player, UpdateArmorStandPosePayload payload) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Entity target = level.getEntity(payload.entityId());
        if (!(target instanceof ArmorStand stand)) return;
        if (!stand.getPersistentData().contains("YsmBodyItem")) return;

        ItemStack body = ItemStack.parseOptional(player.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
        if (payload.retrieve()) {
            stand.getPersistentData().remove("YsmBodyItem");
            stand.getPersistentData().remove("YsmStandAnim");
            stand.getPersistentData().remove("YsmStandFrame");
            stand.setCustomName(null);
            stand.setCustomNameVisible(false);
            syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
            if (!body.isEmpty()) {
                player.getInventory().placeItemBackInInventory(body);
            }
            level.playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        } else {
            String anim = (payload.animName() == null || payload.animName().isBlank()) ? "idle" : payload.animName();
            int frame = Math.max(0, Math.min(200, payload.frameTick()));
            stand.getPersistentData().putString("YsmStandAnim", anim);
            stand.getPersistentData().putInt("YsmStandFrame", frame);
            stand.setYRot(payload.yaw());
            stand.setYBodyRot(payload.yaw());
            stand.setYHeadRot(payload.yaw());
            syncArmorStandToClients(stand, body, anim, frame);
            level.playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.7F, 1.25F);
        }
    }

    public static void syncArmorStandToClients(ArmorStand stand, ItemStack bodyStack, String animName, int frameTick) {
        PacketDistributor.sendToPlayersTrackingEntity(
                stand,
                new SyncArmorStandPayload(stand.getId(), bodyStack, animName, frameTick)
        );
    }

    @SubscribeEvent
    public static void onTrackArmorStand(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ArmorStand stand && event.getEntity() instanceof ServerPlayer viewer) {
            if (stand.getPersistentData().contains("YsmBodyItem")) {
                ItemStack body = ItemStack.parseOptional(stand.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                String anim = stand.getPersistentData().getString("YsmStandAnim");
                if (anim.isEmpty()) anim = "idle";
                int frame = stand.getPersistentData().getInt("YsmStandFrame");
                PacketDistributor.sendToPlayer(viewer, new SyncArmorStandPayload(stand.getId(), body, anim, frame));
            }
        }
    }

    @SubscribeEvent
    public static void onWildBodyJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel srvLevel)) return;
        Entity ent = event.getEntity();
        if (ent instanceof BodyEntity bodyEnt) {
            WildBodySavedData wild = WildBodySavedData.get(srvLevel);
            if (wild.isConsumed(bodyEnt.getUUID())) {
                wild.clearConsumed(bodyEnt.getUUID());
                bodyEnt.discard();
                event.setCanceled(true);
                return;
            }
            if (!bodyEnt.getBodyStack().isEmpty()) {
                wild.trackBodyEntity(srvLevel, bodyEnt);
            }
        } else if (ent instanceof ItemEntity itemEnt && itemEnt.getItem().is(YsmBodyMod.BODY_SHELL.get())) {
            WildBodySavedData wild = WildBodySavedData.get(srvLevel);
            if (wild.isConsumed(itemEnt.getUUID())) {
                wild.clearConsumed(itemEnt.getUUID());
                itemEnt.discard();
                event.setCanceled(true);
                return;
            }
            wild.trackBodyItem(srvLevel, itemEnt);
        } else if (ent instanceof GoblinEntity goblin && !goblin.getPossessedBodyStack().isEmpty()) {
            WildBodySavedData.get(srvLevel).trackGoblinBody(srvLevel, goblin);
        }
    }

    @SubscribeEvent
    public static void onWildBodyLeaveLevel(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel srvLevel)) return;
        Entity ent = event.getEntity();
        if (!(ent instanceof BodyEntity) && !(ent instanceof ItemEntity) && !(ent instanceof GoblinEntity)) return;
        Entity.RemovalReason reason = ent.getRemovalReason();
        WildBodySavedData wild = WildBodySavedData.get(srvLevel);
        if (reason != null && reason.shouldDestroy()) {
            wild.removeEntity(ent.getUUID());
        } else if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
            if (ent instanceof BodyEntity bodyEnt && !bodyEnt.getBodyStack().isEmpty()) {
                wild.trackBodyEntity(srvLevel, bodyEnt);
            } else if (ent instanceof ItemEntity itemEnt && itemEnt.getItem().is(YsmBodyMod.BODY_SHELL.get())) {
                wild.trackBodyItem(srvLevel, itemEnt);
            } else if (ent instanceof GoblinEntity goblin && !goblin.getPossessedBodyStack().isEmpty()) {
                wild.trackGoblinBody(srvLevel, goblin);
            }
        }
    }

    @SubscribeEvent
    public static void onArmorStandRemoved(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof ArmorStand stand)) return;
        if (stand.level().isClientSide || !(stand.level() instanceof ServerLevel serverLevel)) return;

        Entity.RemovalReason reason = stand.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return;

        if (stand.getPersistentData().contains("YsmBodyItem")) {
            ItemStack body = ItemStack.parseOptional(
                    stand.registryAccess(),
                    stand.getPersistentData().getCompound("YsmBodyItem")
            );
            stand.getPersistentData().remove("YsmBodyItem");
            stand.getPersistentData().remove("YsmStandAnim");
            stand.getPersistentData().remove("YsmStandFrame");

            if (!body.isEmpty()) {
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);

                BodyEntity bodyEntity = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), serverLevel);
                bodyEntity.moveTo(stand.getX(), stand.getY(), stand.getZ(), stand.getYRot(), 0.0F);
                bodyEntity.setBodyStack(body.copyWithCount(1));
                serverLevel.addFreshEntity(bodyEntity);
            }
        }
    }

    private static String pickHollowBodyDeathMessage(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source, boolean killedByClimaxArcher) {
        String p = player.getGameProfile().getName();
        net.minecraft.util.RandomSource rand = player.getRandom();
        java.util.List<String> pool = new java.util.ArrayList<>();

        net.minecraft.world.entity.Entity attacker = source.getEntity();
        String attackerName = attacker != null ? attacker.getDisplayName().getString() : "";
        boolean hasAttacker = !attackerName.isBlank();

        boolean isClimaxing = player.hasEffect(YsmBodyMod.CLIMAX_EFFECT) || killedByClimaxArcher;
        boolean inPod = isInTrainingPod(player) || isInBrainwashPodSeat(player);
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        boolean inPostTrainWeak = att.getPostTrainWeakTicks() > 0 || att.getPostTrainAfterglowTicks() > 0;

        boolean hasHelmet = HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD));
        boolean hasChest = HollowBodyEntity.isBrainwashChestplate(player.getItemBySlot(EquipmentSlot.CHEST));
        boolean hasLegs = HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS));
        boolean hasBoots = HollowBodyEntity.isBrainwashBoots(player.getItemBySlot(EquipmentSlot.FEET));
        boolean fullBrainwashSet = hasHelmet && hasChest && hasLegs && hasBoots;

        boolean boundOrCursed = hasSoulBinding(player) || hasBindingCurse(player);
        boolean hasEgg = getActiveEggData(player) != null;
        boolean hasCharm = getEquippedCharmLevel(player) > 0;

        boolean isFall = source.is(DamageTypeTags.IS_FALL);
        boolean isVoid = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || player.getY() < player.level().getMinBuildHeight();
        boolean isLava = source.is(DamageTypes.LAVA);
        boolean isSuffocate = source.is(DamageTypes.IN_WALL);
        boolean isExplosion = source.is(DamageTypeTags.IS_EXPLOSION);
        boolean isProjectile = source.is(DamageTypeTags.IS_PROJECTILE);

        // 1. 特殊装备 / 状态条件播报（优先加入高权重池）
        java.util.List<String> specialPool = new java.util.ArrayList<>();
        if (boundOrCursed) {
            specialPool.add(p + "到死都没能解开这具空体怪身体的束缚——「既然这么喜欢，那就永远留在里面吧♡」");
            specialPool.add(p + "想摆脱这具空体怪身体却被死死绑住，直到最后也没能逃出这份甜蜜的囚笼");
        }
        if (fullBrainwashSet) {
            specialPool.add(p + "穿着全套洗脑胶衣、套着空体怪的躯壳死去——简直像是专门送上门的精巧玩偶");
            specialPool.add(p + "穿着紧绷的洗脑胶衣在空体怪身体里发疯般地高潮，把自己活活玩坏了");
        } else {
            if (hasHelmet) {
                specialPool.add(p + "隔着洗脑头盔什么也听不见，只知道在空体怪身体里笑着迎接了死亡");
            }
            if (hasBoots && (isFall || hasAttacker)) {
                specialPool.add(p + "穿着根本跑不起来的洗脑员高跟鞋，在空体怪身体里崴着脚迎向了死亡");
            }
        }
        if (hasEgg && isClimaxing) {
            specialPool.add(p + "体内还开着跳蛋就硬撑着活动，在空体怪身体里被折腾到高潮迭起、香消玉殒");
        }
        if (hasCharm && isClimaxing) {
            specialPool.add(p + "戴着催情符在空体怪身体里浪过头，最后爽到连站都站不稳就去了");
        }
        if (inPod) {
            java.util.List<String> podPool = new java.util.ArrayList<>();
            podPool.add(p + "的空体怪身体在洗脑舱里被调教到彻底过载，在持续高潮中失去了自我");
            podPool.add(p + "被死死锁在洗脑舱里灌注快感，连求饶都变成娇喘，最终力竭而亡");
            podPool.add(p + "在洗脑舱里被调教得神志不清，连空体怪的身体都快撑不住了");
            return podPool.get(rand.nextInt(podPool.size()));
        } else if (inPostTrainWeak) {
            specialPool.add(p + "刚从调教里缓过劲就又在空体怪身体里折腾，双腿发软地倒在了地上");
        }

        // 若触发了特殊条件播报，有 65% 概率直接从中抽取
        if (!specialPool.isEmpty() && rand.nextFloat() < 0.65F) {
            return specialPool.get(rand.nextInt(specialPool.size()));
        }

        // 2. 特定死因分支播报
        if (isVoid) {
            pool.add(p + "穿着空体怪的身体坠入了空无一物的虚空");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (isLava) {
            pool.add(p + "穿着空体怪的身体在岩浆里烫得浑身发软，化成了灰烬");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (isSuffocate) {
            pool.add(p + "的空体怪身体被死死挤进方块里，憋得喘不上气");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (isExplosion) {
            pool.add(p + "发现空体怪的身体甚至挡不住爆炸的冲击波");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (isFall) {
            if (isClimaxing) {
                pool.add(p + "在空体怪的身体里控制不住高潮而腿软从高处坠落");
            }
            if (hasAttacker) {
                pool.add(p + "在空体怪身体里站都站不稳，被 " + attackerName + " 轻轻一推就从高处摔死了");
                pool.add(p + "正沉溺在空体怪的快感里失了神，被 " + attackerName + " 推下悬崖摔得稀碎");
            }
            pool.add(p + "套着软绵绵的空体怪身子从高处坠落，连缓冲的力气都没有");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (killedByClimaxArcher && hasAttacker) {
            pool.add(p + "穿着空体怪的身体被 " + attackerName + " 的催情箭矢射中，在浑身颤抖与潮吹中瘫死");
            pool.add(p + "穿着空体怪的身体被 " + attackerName + " 的箭矢射中，连惨叫都变成了娇喘");
            pool.add(p + "在空体怪身体里根本躲不开，被 " + attackerName + " 一箭射穿了最后一点理智");
            return pool.get(rand.nextInt(pool.size()));
        }
        if (isProjectile && hasAttacker) {
            pool.add(p + "穿着空体怪的身体被 " + attackerName + " 的箭矢射中，连惨叫都变成了娇喘");
            pool.add(p + "在空体怪身体里根本躲不开，被 " + attackerName + " 一箭射穿了最后一点理智");
            pool.add(p + "在空体怪身体里慢吞吞地挪动，被 " + attackerName + " 当成活靶子射成了筛子");
            pool.add(p + "想从空体怪身体里抽身躲箭却卡在里面，被 " + attackerName + " 一箭带走了");
            return pool.get(rand.nextInt(pool.size()));
        }

        // 3. 有攻击者的近战 / 击杀播报
        if (hasAttacker) {
            pool.add(p + "穿着空体怪的身体毫无还手之力，被 " + attackerName + " 撕成了碎片");
            pool.add(attackerName + "把在空体怪的身体的 " + p + " 当成性奴玩弄至死");
            pool.add(p + "在空体怪身体里根本跑不动，眼睁睁看着 " + attackerName + " 走了过来");
            pool.add(p + "套着弱不禁风的空体怪身体，连反抗都做不到，就被 " + attackerName + " 轻松玩弄致死");
            pool.add(p + "在空体怪身体里手无缚鸡之力，连跑都跑不动，被 " + attackerName + " 活活欺负死了");
            pool.add(p + "套着弱不禁风的空体怪身体毫无还手之力，被 " + attackerName + " 像拆玩具一样轻松玩死了");
            pool.add(p + "想逃离空体怪的身体却死死被吸在里面，只能腿软地被 " + attackerName + " 活活欺负死");
            pool.add(p + "在空体怪身体里手无缚鸡之力，连跑都跑不动，被 " + attackerName + " 一步步逼上了绝路");
            pool.add(p + "被空体怪的身体缠得浑身发软，在逃离 " + attackerName + " 的途中无力地倒下了");
            pool.add(p + "这具空体怪身子脆得像层纸，挨了 " + attackerName + " 几下就软绵绵地断了气");
            // 同时也混入部分通用沉溺/无力感词条，避免有攻击者时过于单调
            if (rand.nextFloat() < 0.72F) {
                return pool.get(rand.nextInt(pool.size()));
            }
            pool.clear();
        }

        // 4. 通用死亡播报（涵盖所有高潮沉溺、无法逃离、弱小无力与史莱姆彩蛋）
        pool.add(p + "想要用空体怪的身体体验极致的爽感时失去了自我");
        pool.add(p + "在空体怪身体因高潮失去了意识");
        pool.add(p + "试图用空体怪的躯壳硬抗伤害，最终没能撑住");
        pool.add(p + "穿着空体怪的身体四肢发软，连站都站不稳就倒下了");
        pool.add(p + "的空体怪身体承受不住刺激，在颤抖中停止了呼吸");
        pool.add(p + "在空体怪身体里贪图快感没把握好分寸，被爽到浑身痉挛着玩死了");
        pool.add(p + "沉迷在空体怪身体传来的酥麻里越玩越疯，高潮迭起间彻底失控咽了气");
        pool.add(p + "舍不得离开空体怪的身体，硬撑着在空体怪身体里一轮又一轮地高潮，最后脱力瘫死");
        pool.add(p + "把空体怪的身体玩得太过了，蜜液流尽、理智崩断，在快感里死去");
        pool.add(p + "想从空体怪的身体里逃出来却死死被吸住，只能眼睁睁看着自己被玩弄致死");
        pool.add(p + "拼命想挣脱这具空体怪身体，却连逃跑的力气都被抽干，只能绝望地迎向死亡");
        pool.add(p + "被空体怪的身体死死缠住出不去，只能绝望地迎向死亡");
        pool.add(p + "明明想抽身离开空体怪的身体，却被紧致地锁在里面，一步步被折磨到断气");
        pool.add(p + "想逃离空体怪身体无法逃离，在半推半就的挣扎里耗尽了最后一口气");
        pool.add(p + "这具空体怪身体实在太软太弱，挨了两下就腿软站不住，只能乖乖等死");
        pool.add(p + "空体怪的身子脆得像层纸，根本扛不住半点伤害，软绵绵地就死掉了");
        pool.add(p + "困在这么弱小的空体怪身体里，连自保都成了奢望，最后只能屈辱地死去");
        pool.add(p + "在空体怪身体里贪图快感没把握好度，被一波接一波的高潮活活爽死了");
        pool.add(p + "沉迷在空体怪身体传来的酥麻里越玩越疯，在失控的痉挛中咽了气");
        pool.add(p + "舍不得离开这具敏感得要命的空体怪身体，硬生生把自己玩到脱力而死");
        pool.add(p + "在空体怪身体里又浪又贪，蜜液流尽、理智彻底崩断，在极乐里失去了呼吸");
        pool.add(p + "本想浅尝辄止，却被空体怪的身体反客为主榨干了最后一丝力气");
        pool.add(p + "的空体怪身体在洗脑舱里被调教到彻底过载，在持续高潮中失去了自我");
        pool.add(p + "被死死锁在洗脑舱里灌注快感，连求饶都变成娇喘，最终力竭而亡");
        pool.add(p + "穿着紧绷的洗脑胶衣在空体怪身体里发疯般地高潮，把自己活活玩坏了");
        pool.add(p + "明明只是一只史莱姆，却因为太贪恋空体怪的身体而把命搭在了里面");
        pool.add(p + "的灵魂没能及时从空体怪身体里抽离，和这具脆弱的躯壳一起碎掉了");
        pool.addAll(specialPool);

        return pool.get(rand.nextInt(pool.size()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // 自定义死亡播报（在脱体前判定是否处于空体怪身体中）
        boolean inHollowBody = isWearingHollowBody(player);
        boolean killedByClimaxArcher = event.getSource().getEntity() instanceof ClimaxArcherEntity
                || (event.getSource().getDirectEntity() instanceof AbstractArrow arr
                    && arr.getPersistentData().getBoolean("YsmClimaxArcherArrow"));
        boolean isClimaxDeath = player.hasEffect(YsmBodyMod.CLIMAX_EFFECT) || killedByClimaxArcher;

        if ((inHollowBody || isClimaxDeath)
                && player.server.getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES)) {
            String realPlayerName = player.getGameProfile().getName();
            Component customDeathMsg = inHollowBody
                    ? Component.literal(pickHollowBodyDeathMessage(player, event.getSource(), killedByClimaxArcher))
                    : Component.literal(realPlayerName + "在极致的潮吹中被爽死了");
            player.server.getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES).set(false, player.server);
            pendingRestoreDeathMessages = true;
            player.server.getPlayerList().broadcastSystemMessage(customDeathMsg, false);
        }

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;

        // Only Mystic Totem Binding Curse keeps body attached on death; Soul Binding buff still detaches on death!
        if (hasBindingCurse(player) || hasPostTrainBinding(player)) {
            player.server.execute(() -> {
                if (player.isAlive() || player.isDeadOrDying()) {
                    player.sendSystemMessage(Component.translatable("message.ysmbody.cursed_cannot_leave").withStyle(ChatFormatting.DARK_PURPLE));
                }
            });
            return;
        }

        ServerLevel level = player.serverLevel();
        Vec3 spawnPos = player.position();
        boolean inVoid = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.getY() < level.getMinBuildHeight();

        if (inVoid) {
            ServerLevel targetLevel = level;
            String savedDim = att.getLastSafeDim();
            if (savedDim != null && !savedDim.isBlank()) {
                ResourceLocation dimLoc = ResourceLocation.tryParse(savedDim);
                if (dimLoc != null) {
                    ServerLevel candidate = player.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimLoc));
                    if (candidate != null) {
                        targetLevel = candidate;
                    }
                }
            }
            BlockPos rawSafe = att.getLastSafePos();
            if (rawSafe.equals(BlockPos.ZERO) || targetLevel != level) {
                rawSafe = targetLevel.getSharedSpawnPos();
            }
            BlockPos safe = findNearestSafeGround(targetLevel, rawSafe);
            preloadChunksAround(targetLevel, safe, 1);
            spawnPos = Vec3.atBottomCenterOf(safe);
            att.updateSafePos(safe, targetLevel.dimension().location().toString());
            player.getPersistentData().putString("YsmLastBodyDim", targetLevel.dimension().location().toString());
            player.getPersistentData().putLong("YsmLastBodyPos", safe.asLong());
            player.getPersistentData().putString("YsmLastBodyDim", targetLevel.dimension().location().toString());
            player.getPersistentData().putLong("YsmLastBodyPos", safe.asLong());

            if (targetLevel != level) {
                BodyEntity entity = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), targetLevel);
                ItemStack rawBody = att.getEquippedBody().copy();
                BodyContents rawContents = rawBody.get(YsmBodyMod.BODY_CONTENTS.get());
                Inventory inv = player.getInventory();
                List<ItemStack> savedSlots = new ArrayList<>(BodyContents.STORED_SIZE);
                for (int i = 0; i < 27; i++) {
                    savedSlots.add(inv.getItem(9 + i).copy());
                    inv.setItem(9 + i, ItemStack.EMPTY);
                }
                for (int i = 0; i < 4; i++) {
                    savedSlots.add(inv.armor.get(i).copy());
                    inv.armor.set(i, ItemStack.EMPTY);
                }
                savedSlots.add(ItemStack.EMPTY);
                if (rawContents != null) {
                    rawBody.set(YsmBodyMod.BODY_CONTENTS.get(), rawContents.withStoredSlots(savedSlots));
                }
                att.setEquippedBody(ItemStack.EMPTY);
                att.setClimaxCooldownTicks(-1);
                applySlimeVisuals(player);
                syncPlayerState(player);
                player.inventoryMenu.broadcastChanges();
                if (rawContents != null && rawContents.hollowBody()) {
                    for (ItemStack slotItem : savedSlots) {
                        if (!slotItem.isEmpty() && !HollowBodyEntity.isBrainwashArmor(slotItem)) {
                            ItemEntity drop = new ItemEntity(targetLevel, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, slotItem.copy());
                            drop.setDefaultPickUpDelay();
                            targetLevel.addFreshEntity(drop);
                        }
                    }
                    ItemStack specItem = rawContents.specialSlot();
                    if (!specItem.isEmpty() && !HollowBodyEntity.isBrainwashArmor(specItem) && !specItem.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                        ItemEntity specDrop = new ItemEntity(targetLevel, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, specItem.copy());
                        specDrop.setDefaultPickUpDelay();
                        targetLevel.addFreshEntity(specDrop);
                    }
                } else {
                    entity.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
                    entity.setBodyStack(rawBody);
                    entity.setOwnerUUID(player.getUUID());
                    targetLevel.addFreshEntity(entity);
                    WildBodySavedData.get(targetLevel).trackBodyEntity(targetLevel, entity);
                }
                player.sendSystemMessage(Component.literal(
                        "§6你掉入了虚空！身体已安全折跃至 [" + targetLevel.dimension().location().getPath() + "] (" + safe.getX() + ", " + safe.getY() + ", " + safe.getZ() + ")"
                ));
                return;
            }

            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.void_recovered",
                    safe.getX(), safe.getY(), safe.getZ()
            ).withStyle(ChatFormatting.GOLD));
        } else {
            ensureChunkLoaded(level, BlockPos.containing(spawnPos));
            player.getPersistentData().putString("YsmLastBodyDim", level.dimension().location().toString());
            player.getPersistentData().putLong("YsmLastBodyPos", BlockPos.containing(spawnPos).asLong());
            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.death_dropped",
                    (int) spawnPos.x, (int) spawnPos.y, (int) spawnPos.z
            ).withStyle(ChatFormatting.YELLOW));
        }

        detachBodyInternal(player, spawnPos, true);
    }

    private static void copyLiveBodyAttachmentState(PlayerBodyAttachment src, PlayerBodyAttachment dst) {
        dst.setExcretionActive(src.isExcretionActive());
        dst.setExcretionLastDuration(src.getExcretionLastDuration());
        dst.setPrankExcretionActive(src.isPrankExcretionActive());
        dst.setPrankExcretionLastDuration(src.getPrankExcretionLastDuration());
        dst.setClimaxCooldownTicks(src.getClimaxCooldownTicks());
        dst.setPostClimaxImmunityTicks(src.getPostClimaxImmunityTicks());
        dst.setCharmClimaxActive(src.isCharmClimaxActive());
        dst.setEggClimaxSustained(src.isEggClimaxSustained());
        dst.setPostTrainWeakTicks(src.getPostTrainWeakTicks());
        dst.setPostTrainAfterglowTicks(src.getPostTrainAfterglowTicks());
        dst.setLewdArousal(src.getLewdArousal());
        dst.setHolyWaterUnlockTicks(src.getHolyWaterUnlockTicks());
        dst.setPendingLewdnessTicks(src.getPendingLewdnessTicks());
        dst.setStoredClimaxTicks(src.getStoredClimaxTicks());
        dst.setChastityReleaseTicks(src.getChastityReleaseTicks());
        dst.setLiveLewdnessPoints(src.getLiveLewdnessPoints());
        dst.setLiveDildoChance(src.getLiveDildoChance());
        dst.setLiveBellChance(src.getLiveBellChance());
    }

    private static void resetLiveBodyAttachmentState(PlayerBodyAttachment att) {
        att.setEquippedBody(ItemStack.EMPTY);
        att.setExcretionActive(false);
        att.setExcretionLastDuration(0);
        att.setPrankExcretionActive(false);
        att.setPrankExcretionLastDuration(0);
        att.setClimaxCooldownTicks(-1);
        att.setPostClimaxImmunityTicks(0);
        att.setCharmClimaxActive(false);
        att.setEggClimaxSustained(false);
        att.setPostTrainWeakTicks(0);
        att.setPostTrainAfterglowTicks(0);
        att.setLewdArousal(0);
        att.setHolyWaterUnlockTicks(0);
        att.setPendingLewdnessTicks(0);
        att.setStoredClimaxTicks(0);
        att.setChastityReleaseTicks(0);
        att.setLiveLewdnessPoints(-1);
        att.setLiveDildoChance(-1);
        att.setLiveBellChance(-1);
        att.clearFixedDildo();
        att.setGoblinControlState(0);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        if (!(event.getOriginal() instanceof ServerPlayer oldPlayer)) return;

        PlayerBodyAttachment oldAtt = oldPlayer.getData(YsmBodyMod.PLAYER_BODY);
        PlayerBodyAttachment newAtt = newPlayer.getData(YsmBodyMod.PLAYER_BODY);
        newAtt.updateSafePos(oldAtt.getLastSafePos(), oldAtt.getLastSafeDim());
        newAtt.clearFixedDildo();
        newAtt.setGoblinControlState(0);

        if (oldPlayer.getPersistentData().contains("YsmLastBodyDim")) {
            newPlayer.getPersistentData().putString("YsmLastBodyDim", oldPlayer.getPersistentData().getString("YsmLastBodyDim"));
        }
        if (oldPlayer.getPersistentData().contains("YsmLastBodyPos")) {
            newPlayer.getPersistentData().putLong("YsmLastBodyPos", oldPlayer.getPersistentData().getLong("YsmLastBodyPos"));
        }

        if (!event.isWasDeath()) {
            // 末地返回传送门（击败末影龙后返回主世界）会触发非死亡 Clone：必须完整保留穿戴中的身体与所有动态状态，
            // 且不可覆盖原版 restoreFrom 已经同步好的实时背包与护甲
            if (oldAtt.hasBody()) {
                flushDynamicBodyState(oldPlayer, false);
                newAtt.setEquippedBody(oldAtt.getEquippedBody().copy());
                copyLiveBodyAttachmentState(oldAtt, newAtt);
                if (oldPlayer.getPersistentData().contains("YsmClimaxEligibleForLewdness")) {
                    newPlayer.getPersistentData().putBoolean("YsmClimaxEligibleForLewdness",
                            oldPlayer.getPersistentData().getBoolean("YsmClimaxEligibleForLewdness"));
                }
                if (oldPlayer.getPersistentData().contains("YsmAutoLewdChatTicks")) {
                    newPlayer.getPersistentData().putInt("YsmAutoLewdChatTicks",
                            oldPlayer.getPersistentData().getInt("YsmAutoLewdChatTicks"));
                }
                BodyContents contents = newAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    applyBodyVisuals(newPlayer, contents);
                }
            } else {
                resetLiveBodyAttachmentState(newAtt);
                applySlimeVisuals(newPlayer);
            }
        } else if (oldAtt.hasBody() && (hasBindingCurse(oldPlayer) || hasPostTrainBinding(oldPlayer))) {
            flushDynamicBodyState(oldPlayer, false);
            newAtt.setEquippedBody(oldAtt.getEquippedBody().copy());
            copyLiveBodyAttachmentState(oldAtt, newAtt);
            BodyContents contents = newAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                loadBodySlotsIntoPlayer(newPlayer, contents);
                applyBodyVisuals(newPlayer, contents);
            }
        } else {
            resetLiveBodyAttachmentState(newAtt);
            applySlimeVisuals(newPlayer);
        }
        syncPlayerState(newPlayer);
        syncShopState(newPlayer);
        syncPostTrainState(newPlayer);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Runnable applyAndSync = () -> {
                if (!player.isAlive() || player.hasDisconnected()) return;
                PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
                att.clearFixedDildo();
                if (att.hasBody()) {
                    BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (contents != null) {
                        applyBodyVisuals(player, contents);
                    }
                } else {
                    applySlimeVisuals(player);
                }
                syncPlayerState(player);
                syncShopState(player);
                syncPostTrainState(player);
            };
            applyAndSync.run();
            // 末地返回或重生时延后 1 tick 再同步一次，避免与其他模组（如 YSM 自身重生监听）发生时序覆盖
            player.server.execute(applyAndSync);
        }
    }
}
