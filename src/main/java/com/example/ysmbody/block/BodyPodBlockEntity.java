package com.example.ysmbody.block;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.PodSeatEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
import com.example.ysmbody.logic.LewdSpeechData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceKey;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class BodyPodBlockEntity extends BlockEntity {
    private ItemStack storedBody = ItemStack.EMPTY;
    private float doorProgress = 0.0f;
    private float prevDoorProgress = 0.0f;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED_PODS = new ConcurrentHashMap<>();

    private boolean locked = false;
    private String lockKeyId = "";
    private boolean autoStart = true;
    private boolean trainingActive = false;
    private int trainingDurationMinutes = 3; // 3..8 minutes
    private int brainwashTicks = 0;
    private int punishmentLevel = 0;
    private int struggleCount = 0;
    private int nextPunishThreshold = 6;
    private int sessionClimaxCount = 0;

    // Wave cycle: 20-35s (400-700 ticks): 0=buildup, 1=burst, 2=afterglow(40 ticks)
    private int waveTimer = 0;
    private int waveDuration = 520;
    private int wavePhase = 0;
    private int waveCycleCount = 0;
    private int storedBodyLewdnessTicks = 0;

    public BodyPodBlockEntity(BlockPos pos, BlockState state) {
        super(YsmBodyMod.BODY_POD_BE.get(), pos, state);
    }

    public static Set<BlockPos> getLoadedPods(ResourceKey<Level> dim) {
        Set<BlockPos> s = LOADED_PODS.get(dim);
        return s == null ? Collections.emptySet() : s;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide) {
            LOADED_PODS.computeIfAbsent(this.level.dimension(), k -> ConcurrentHashMap.newKeySet())
                    .add(this.worldPosition.immutable());
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide) {
            Set<BlockPos> s = LOADED_PODS.get(this.level.dimension());
            if (s != null) s.remove(this.worldPosition);
        }
        super.setRemoved();
    }

    public boolean isCabinetLocked() {
        return !isBrainwashPod() && lockKeyId != null && !lockKeyId.isEmpty();
    }

    public String getLockKeyId() {
        return lockKeyId == null ? "" : lockKeyId;
    }

    public void setLockKeyId(String keyId) {
        this.lockKeyId = keyId == null ? "" : keyId;
        syncToClients();
    }

    public boolean isBrainwashPod() {
        return getBlockState().getBlock() instanceof BodyPodBlock pod
                && pod.getPodType() == BodyPodBlock.PodType.BRAINWASH;
    }

    public int getTotalTrainingTicks() {
        return Math.max(3, Math.min(8, trainingDurationMinutes)) * 1200;
    }

    @Nullable
    public ServerPlayer getSeatedPlayer() {
        if (level == null || level.isClientSide) return null;
        List<PodSeatEntity> seats = level.getEntitiesOfClass(PodSeatEntity.class, new AABB(worldPosition).inflate(1.2));
        for (PodSeatEntity seat : seats) {
            if (!worldPosition.equals(seat.getPodPos())) continue;
            for (Entity passenger : seat.getPassengers()) {
                if (passenger instanceof ServerPlayer sp) {
                    return sp;
                }
            }
        }
        return null;
    }

    public boolean hasOccupant() {
        if (!storedBody.isEmpty()) return true;
        if (level != null) {
            List<PodSeatEntity> seats = level.getEntitiesOfClass(PodSeatEntity.class, new AABB(worldPosition).inflate(1.2));
            for (PodSeatEntity s : seats) {
                if (!worldPosition.equals(s.getPodPos())) continue;
                if (!s.getPassengers().isEmpty()) return true;
            }
        }
        return false;
    }

    public void startTraining() {
        if (!isBrainwashPod() || level == null || level.isClientSide) return;
        if (!hasOccupant()) return;
        if (getBlockState().getValue(BodyPodBlock.OPEN)) {
            BodyPodBlock.setDoorOpen(level, worldPosition, getBlockState(), false);
        }
        this.trainingActive = true;
        this.brainwashTicks = 0;
        this.punishmentLevel = 0;
        this.struggleCount = 0;
        this.nextPunishThreshold = 5 + level.random.nextInt(4); // 5~8次升级一次惩罚
        this.sessionClimaxCount = 0;
        this.waveTimer = 0;
        this.waveDuration = 400 + level.random.nextInt(301); // 20~35s
        this.wavePhase = 0;
        this.waveCycleCount = 0;
        syncToClients();
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.5f);
        level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.4f);
    }

    public void stopTraining(boolean completed) {
        if (!this.trainingActive) return;
        int finalClimaxCount = this.sessionClimaxCount;
        this.trainingActive = false;
        this.brainwashTicks = 0;
        this.waveTimer = 0;
        this.wavePhase = 0;
        this.waveCycleCount = 0;
        this.punishmentLevel = 0;
        this.struggleCount = 0;
        this.sessionClimaxCount = 0;
        flushStoredBodyLewdnessProgress();
        syncToClients();

        if (level instanceof ServerLevel srvLevel) {
            srvLevel.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.9f, 1.25f);
            if (completed) {
                ServerPlayer occupant = getSeatedPlayer();
                if (occupant != null) {
                    // 3分钟调教保底最低高潮次数为 5 次，以 5 次作为下限基准（20秒虚弱期 + 3分钟余韵期），超出 5 次才叠加额外时长
                    int extraClimax = Math.max(0, finalClimaxCount - 5);
                    int weakTicks = Math.min(3600, 400 + extraClimax * 320);
                    int afterglowTicks = Math.min(12000, 3600 + extraClimax * 840);
                    PlayerBodyAttachment att = occupant.getData(YsmBodyMod.PLAYER_BODY);
                    long nowTick = srvLevel.getGameTime();
                    if (att.hasBody()) {
                        ItemStack wornBody = att.getEquippedBody().copy();
                        BodyContents wornContents = wornBody.get(YsmBodyMod.BODY_CONTENTS.get());
                        if (wornContents != null) {
                            wornBody.set(YsmBodyMod.BODY_CONTENTS.get(), wornContents.withPostTrainTimers(nowTick + weakTicks, nowTick + afterglowTicks));
                            att.setEquippedBody(wornBody);
                            BodyLogicHandler.syncPlayerState(occupant);
                        }
                    }
                    att.setPostTrainWeakTicks(weakTicks);
                    att.setPostTrainAfterglowTicks(afterglowTicks);
                    BodyLogicHandler.syncPostTrainState(occupant);
                    occupant.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
                    occupant.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§d§l♡调教完成♡")));
                    if (occupant.getVehicle() instanceof PodSeatEntity) {
                        occupant.stopRiding();
                    }
                    // 先让玩家站立 3 tick 刷新 YSM 脱离骑乘/坐姿状态机，再进入调教后强制下蹲，彻底避免出舱卡坐姿
                    occupant.setShiftKeyDown(false);
                    occupant.setPose(net.minecraft.world.entity.Pose.STANDING);
                    occupant.getPersistentData().putInt("YsmPodDismountStandTicks", 3);
                }
                BodyPodBlock.setDoorOpen(srvLevel, worldPosition, getBlockState(), true);
                srvLevel.sendParticles(ParticleTypes.HEART,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5,
                        18, 0.45, 0.5, 0.45, 0.05);
            }
        }
    }

    public void handleStruggle(ServerPlayer player) {
        if (!trainingActive || !locked || level == null || level.isClientSide) return;
        this.struggleCount++;
        player.displayClientMessage(Component.literal("§c束缚装置已锁定，无法挣脱"), true);
        level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.0f, 0.75f);
        level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 0.6f);

        if (this.struggleCount >= this.nextPunishThreshold) {
            this.struggleCount = 0;
            this.nextPunishThreshold = 5 + level.random.nextInt(4); // 5~8次
            this.punishmentLevel = Math.min(5, this.punishmentLevel + 1);
            this.sessionClimaxCount++;
            player.sendSystemMessage(Component.literal("§d§o[洗脑舱] 检测到持续反抗，调教惩罚力度提升至 Lv." + this.punishmentLevel + "♡"));
            BodyLogicHandler.applyClimaxWithReason(player, 120, 1, false, true, true, "在洗脑舱内反抗受到惩罚");
            level.playSound(null, worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.1f, 1.3f);
            syncToClients();
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BodyPodBlockEntity be) {
        be.prevDoorProgress = be.doorProgress;
        boolean open = state.getValue(BodyPodBlock.OPEN);
        if (open && be.doorProgress < 1.0f) {
            be.doorProgress = Math.min(1.0f, be.doorProgress + 0.12f);
        } else if (!open && be.doorProgress > 0.0f) {
            be.doorProgress = Math.max(0.0f, be.doorProgress - 0.12f);
        }

        if (level.isClientSide) return;
        if (!(level instanceof ServerLevel srvLevel)) return;

        if (!be.isBrainwashPod()) {
            be.trainingActive = false;
            return;
        }

        if (open) {
            if (be.trainingActive) {
                be.stopTraining(false);
            }
            return;
        }

        boolean occupied = be.hasOccupant();
        if (!occupied) {
            if (be.trainingActive) {
                be.stopTraining(false);
            }
            return;
        }

        if (!be.trainingActive) {
            if (be.autoStart) {
                be.startTraining();
            } else {
                return;
            }
        }

        ServerPlayer preOccupant = be.getSeatedPlayer();
        int podBodyLewdLv = 0;
        if (preOccupant != null) {
            podBodyLewdLv = BodyLogicHandler.getBodyLewdnessLevel(preOccupant);
        } else if (!be.storedBody.isEmpty()) {
            BodyContents sc = be.storedBody.get(YsmBodyMod.BODY_CONTENTS.get());
            if (sc != null) podBodyLewdLv = sc.lewdnessLevel();
        }
        boolean lv5FastPod = podBodyLewdLv >= 6;
        be.brainwashTicks++;
        be.waveTimer++;
        if (lv5FastPod && be.wavePhase == 0 && be.brainwashTicks % 3 == 0) {
            be.waveTimer++;
        }

        int buildupEnd = (int) ((be.waveDuration - 40) * 0.72);
        int burstEnd = be.waveDuration - 40;
        int prevPhase = be.wavePhase;
        if (be.waveTimer < buildupEnd) {
            be.wavePhase = 0; // 蓄力期
        } else if (be.waveTimer < burstEnd) {
            be.wavePhase = 1; // 爆发期
        } else if (be.waveTimer < be.waveDuration) {
            be.wavePhase = 2; // 余韵期 (2s)
        } else {
            be.waveTimer = 0;
            be.waveCycleCount = Math.min(12, be.waveCycleCount + 1);
            // 20~35秒一次循环 (400~700 ticks)
            int maxExtra = Math.max(60, 301 - be.punishmentLevel * 25 - be.waveCycleCount * 10);
            be.waveDuration = 400 + srvLevel.random.nextInt(maxExtra);
            be.wavePhase = 0;
        }

        ServerPlayer occupant = be.getSeatedPlayer();
        Direction facing = state.getValue(BodyPodBlock.FACING);
        Direction backDir = facing.getOpposite();
        double cx = pos.getX() + 0.5 + backDir.getStepX() * 0.2;
        double cy = pos.getY() + 1.0;
        double cz = pos.getZ() + 0.5 + backDir.getStepZ() * 0.2;

        if (be.brainwashTicks % 6 == 0) {
            srvLevel.sendParticles(ParticleTypes.HEART, cx, cy + 0.4, cz, 1, 0.45, 0.55, 0.45, 0.02);
            srvLevel.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 2, 0.48, 0.65, 0.48, 0.01);
        }

        // 爆发期：潮吹水滴 + 爱心 + 高潮 + 仅自己可见的娇喘（不在公屏发出）
        if (be.wavePhase == 1) {
            if (be.brainwashTicks % 2 == 0) {
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, cx, pos.getY() + 0.65, cz, 6, 0.18, 0.06, 0.18, 0.0);
                srvLevel.sendParticles(ParticleTypes.HEART, cx, cy + 0.2, cz, 2, 0.4, 0.45, 0.4, 0.04);
            }
            if (prevPhase != 1 && occupant != null) {
                be.sessionClimaxCount++;
                boolean hollowOccupant = BodyLogicHandler.isWearingHollowBody(occupant);
                if (hollowOccupant) {
                    occupant.getPersistentData().putInt("YsmHollowPodClimaxTicks", 400);
                    BodyLogicHandler.applyClimaxWithReason(occupant, 400, 1, false, true, true, "洗脑舱对空体怪的调教");
                } else {
                    boolean level2 = be.punishmentLevel >= 2 || be.getTrainingProgress() > 0.5f || srvLevel.random.nextFloat() < (0.35f + be.punishmentLevel * 0.12f);
                    int climaxDur = Math.max(40, burstEnd - buildupEnd);
                    if (lv5FastPod) {
                        climaxDur = (int) (climaxDur * 1.45f) + 40;
                    }
                    BodyLogicHandler.applyClimaxWithReason(occupant, climaxDur, level2 ? 1 : 0, false, true, true, "洗脑舱的调教");
                }
                // 仅自己可见，不在公屏发出
                String moan = BodyLogicHandler.buildClimaxMoanText(srvLevel.random, 6 + srvLevel.random.nextInt(6));
                occupant.sendSystemMessage(Component.literal("§d§o<" + occupant.getDisplayName().getString() + "> " + moan));
            } else if (occupant == null && !be.storedBody.isEmpty()) {
                // 无人操控的空身体在洗脑舱爆发期同样累计身体淫乱度（内存计数，满200再写回BodyContents，零卡顿）
                BodyContents sc = be.storedBody.get(YsmBodyMod.BODY_CONTENTS.get());
                if (sc != null && sc.lewdnessPoints() < BodyContents.MAX_LEWDNESS_POINTS) {
                    boolean level2 = be.punishmentLevel >= 2 || be.getTrainingProgress() > 0.5f || sc.lewdnessLevel() >= 17;
                    be.storedBodyLewdnessTicks += (level2 ? 2 : 1);
                    if (be.storedBodyLewdnessTicks >= 200) {
                        int addedPts = be.storedBodyLewdnessTicks / 200;
                        be.storedBodyLewdnessTicks %= 200;
                        int newPts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, sc.lewdnessPoints() + addedPts);
                        ItemStack updated = be.storedBody.copy();
                        updated.set(YsmBodyMod.BODY_CONTENTS.get(), sc.withLewdness(newPts, be.storedBodyLewdnessTicks));
                        be.storedBody = updated;
                        be.syncToClients();
                    }
                }
            }
        } else if (be.wavePhase == 0 && occupant != null) {
            if (be.brainwashTicks % 180 == 90 && srvLevel.random.nextFloat() < 0.65f) {
                String line = srvLevel.random.nextBoolean()
                        ? LewdSpeechData.getRandomLine(srvLevel.random)
                        : BodyLogicHandler.buildClimaxMoanText(srvLevel.random, 5);
                occupant.sendSystemMessage(Component.literal("§d§o<" + occupant.getDisplayName().getString() + "> " + line));
            }
        }

        if (be.brainwashTicks % 10 == 0 || prevPhase != be.wavePhase) {
            be.syncToClients();
        }

        if (occupant != null && occupant.isAlive() && !occupant.isSpectator()) {
            int hcTicks = occupant.getPersistentData().getInt("YsmHollowPodClimaxTicks");
            if (hcTicks > 0 && BodyLogicHandler.isWearingHollowBody(occupant)) {
                if (hcTicks % 40 == 0) {
                    BodyLogicHandler.applyClimaxWithReason(occupant, Math.max(40, hcTicks), 1, false, true, true, "洗脑舱对空体怪的调教");
                }
                if (hcTicks == 1) {
                    occupant.getPersistentData().putInt("YsmHollowPodClimaxTicks", 0);
                    occupant.hurt(srvLevel.damageSources().generic(), Float.MAX_VALUE);
                } else {
                    occupant.getPersistentData().putInt("YsmHollowPodClimaxTicks", hcTicks - 1);
                }
            }
        }
        if (be.brainwashTicks >= be.getTotalTrainingTicks()) {
            be.stopTraining(true);
        }
    }

    public void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public float getDoorProgress(float partialTick) {
        return prevDoorProgress + (doorProgress - prevDoorProgress) * partialTick;
    }

    public float getTrainingProgress() {
        return Math.min(1.0f, (float) brainwashTicks / (float) getTotalTrainingTicks());
    }

    public int getBrainwashTicks() { return brainwashTicks; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; syncToClients(); }
    public boolean isAutoStart() { return autoStart; }
    public void setAutoStart(boolean autoStart) { this.autoStart = autoStart; syncToClients(); }
    public int getTrainingDurationMinutes() { return trainingDurationMinutes; }
    public void setTrainingDurationMinutes(int mins) { this.trainingDurationMinutes = Math.max(3, Math.min(8, mins)); syncToClients(); }
    public boolean isTrainingActive() { return trainingActive; }
    public int getPunishmentLevel() { return punishmentLevel; }
    public int getWavePhase() { return wavePhase; }
    public int getWaveTimer() { return waveTimer; }
    public int getWaveDuration() { return waveDuration; }
    public int getWaveCycleCount() { return waveCycleCount; }

    public ItemStack getStoredBody() {
        return storedBody;
    }

    private void flushStoredBodyLewdnessProgress() {
        if (this.storedBody.isEmpty()) {
            this.storedBodyLewdnessTicks = 0;
            return;
        }
        BodyContents sc = this.storedBody.get(YsmBodyMod.BODY_CONTENTS.get());
        if (sc == null) return;
        int addedPts = this.storedBodyLewdnessTicks / 200;
        int remTicks = this.storedBodyLewdnessTicks % 200;
        int newPts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, sc.lewdnessPoints() + addedPts);
        if (newPts != sc.lewdnessPoints() || remTicks != sc.lewdnessTickProgress()) {
            ItemStack updated = this.storedBody.copy();
            updated.set(YsmBodyMod.BODY_CONTENTS.get(), sc.withLewdness(newPts, remTicks));
            this.storedBody = updated;
            this.storedBodyLewdnessTicks = newPts >= BodyContents.MAX_LEWDNESS_POINTS ? 0 : remTicks;
        }
    }

    public void setStoredBody(ItemStack stack) {
        this.storedBody = stack == null ? ItemStack.EMPTY : stack;
        if (!this.storedBody.isEmpty()) {
            BodyContents sc = this.storedBody.get(YsmBodyMod.BODY_CONTENTS.get());
            this.storedBodyLewdnessTicks = sc != null ? Math.max(0, sc.lewdnessTickProgress()) : 0;
        } else {
            this.storedBodyLewdnessTicks = 0;
        }
        syncToClients();
    }

    public ItemStack extractStoredBody() {
        flushStoredBodyLewdnessProgress();
        ItemStack copy = this.storedBody.copy();
        this.storedBody = ItemStack.EMPTY;
        this.storedBodyLewdnessTicks = 0;
        syncToClients();
        return copy;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        flushStoredBodyLewdnessProgress();
        tag.putBoolean("HasStoredBody", !storedBody.isEmpty());
        if (!storedBody.isEmpty()) {
            tag.put("StoredBody", storedBody.save(registries));
        }
        tag.putInt("StoredBodyLewdnessTicks", storedBodyLewdnessTicks);
        tag.putBoolean("Locked", locked);
        tag.putString("LockKeyId", lockKeyId == null ? "" : lockKeyId);
        tag.putBoolean("AutoStart", autoStart);
        tag.putInt("TrainingDurationMinutes", trainingDurationMinutes);
        tag.putBoolean("TrainingActive", trainingActive);
        tag.putInt("BrainwashTicks", brainwashTicks);
        tag.putInt("PunishmentLevel", punishmentLevel);
        tag.putInt("StruggleCount", struggleCount);
        tag.putInt("NextPunishThreshold", nextPunishThreshold);
        tag.putInt("SessionClimaxCount", sessionClimaxCount);
        tag.putInt("WaveTimer", waveTimer);
        tag.putInt("WaveDuration", waveDuration);
        tag.putInt("WavePhase", wavePhase);
        tag.putInt("WaveCycleCount", waveCycleCount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.getBoolean("HasStoredBody") && tag.contains("StoredBody")) {
            this.storedBody = ItemStack.parseOptional(registries, tag.getCompound("StoredBody"));
            if (tag.contains("StoredBodyLewdnessTicks")) {
                this.storedBodyLewdnessTicks = Math.max(0, tag.getInt("StoredBodyLewdnessTicks"));
            } else {
                BodyContents sc = this.storedBody.get(YsmBodyMod.BODY_CONTENTS.get());
                this.storedBodyLewdnessTicks = sc != null ? Math.max(0, sc.lewdnessTickProgress()) : 0;
            }
        } else {
            this.storedBody = ItemStack.EMPTY;
            this.storedBodyLewdnessTicks = 0;
        }
        this.locked = tag.getBoolean("Locked");
        this.lockKeyId = tag.contains("LockKeyId") ? tag.getString("LockKeyId") : "";
        this.autoStart = !tag.contains("AutoStart") || tag.getBoolean("AutoStart");
        this.trainingDurationMinutes = tag.contains("TrainingDurationMinutes") ? Math.max(3, Math.min(8, tag.getInt("TrainingDurationMinutes"))) : 3;
        this.trainingActive = tag.getBoolean("TrainingActive");
        this.brainwashTicks = tag.getInt("BrainwashTicks");
        this.punishmentLevel = tag.getInt("PunishmentLevel");
        this.struggleCount = tag.getInt("StruggleCount");
        this.nextPunishThreshold = tag.contains("NextPunishThreshold") ? Math.max(5, tag.getInt("NextPunishThreshold")) : 6;
        this.sessionClimaxCount = tag.getInt("SessionClimaxCount");
        this.waveTimer = tag.getInt("WaveTimer");
        this.waveDuration = tag.contains("WaveDuration") ? Math.max(400, tag.getInt("WaveDuration")) : 520;
        this.wavePhase = tag.getInt("WavePhase");
        this.waveCycleCount = tag.getInt("WaveCycleCount");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
