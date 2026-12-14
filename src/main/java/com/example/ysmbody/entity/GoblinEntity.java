package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class GoblinEntity extends Monster {
    public static final int STATE_FREE = 0;
    public static final int STATE_RIDING_HOLLOW = 1;
    public static final int STATE_CLINGING_PLAYER = 2;
    public static final int STATE_CONTROLLING_PLAYER = 3;
    public static final int STATE_POSSESSED_ATTACK = 4;
    public static final int STATE_POSSESSED_FLEE = 5;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HOST_ID =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_POSSESSED_BODY =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_CLIMAXING =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean forceSpawnWithHollow = false;
    private boolean forceSpawnNormal = false;

    @Nullable
    private UUID hostUuid = null;
    @Nullable
    private UUID victimPlayerUuid = null;
    private ItemStack stolenWeapon = ItemStack.EMPTY;

    private int clingTicksRemaining = 0;
    private float shakeProgress = 0.0F;
    private int clingCooldownTicks = 0;
    private int stunTicks = 0;
    private int seekBodyTicks = 0;

    // Climax state when controlling/possessing a player body
    private int climaxCountdownTicks = -1;
    private int climaxDurationTicks = 0;
    private int hostControlAttackCooldown = 0;
    private float hostWanderYaw = 0.0F;

    public GoblinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setCanPickUpLoot(false);
        this.setSilent(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                // 略低于小僵尸 (小僵尸约 0.345，成年僵尸 0.23)
                .add(Attributes.MOVEMENT_SPEED, 0.315)
                .add(Attributes.FOLLOW_RANGE, 35.0)
                // 拿石剑的僵尸伤害 (~8.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    public static boolean checkGoblinSpawnRules(
            EntityType<GoblinEntity> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (level.getBiome(pos).is(net.neoforged.neoforge.common.Tags.Biomes.IS_MUSHROOM)
                || level.getBiome(pos).is(net.minecraft.world.level.biome.Biomes.MUSHROOM_FIELDS)) {
            return false;
        }
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            int chunkMinX = (pos.getX() >> 4) << 4;
            int chunkMinZ = (pos.getZ() >> 4) << 4;
            AABB chunkBox = new AABB(
                    chunkMinX, level.getMinBuildHeight(), chunkMinZ,
                    chunkMinX + 16, level.getMaxBuildHeight(), chunkMinZ + 16
            );
            if (!level.getEntitiesOfClass(GoblinEntity.class, chunkBox).isEmpty()) {
                return false;
            }
        }
        return Monster.isDarkEnoughToSpawn(level, pos, random)
                && checkMobSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, STATE_FREE);
        builder.define(DATA_HOST_ID, -1);
        builder.define(DATA_POSSESSED_BODY, ItemStack.EMPTY);
        builder.define(DATA_CLIMAXING, false);
    }

    public int getGoblinState() {
        return this.entityData.get(DATA_STATE);
    }

    public void setGoblinState(int state) {
        this.entityData.set(DATA_STATE, state);
        boolean attached = (state == STATE_RIDING_HOLLOW || state == STATE_CLINGING_PLAYER || state == STATE_CONTROLLING_PLAYER);
        this.noPhysics = attached;
        this.setNoGravity(attached);
    }

    public int getHostEntityId() {
        return this.entityData.get(DATA_HOST_ID);
    }

    public void setHostEntityId(int id) {
        this.entityData.set(DATA_HOST_ID, id);
    }

    public ItemStack getPossessedBodyStack() {
        return this.entityData.get(DATA_POSSESSED_BODY);
    }

    public void setPossessedBodyStack(ItemStack stack) {
        this.entityData.set(DATA_POSSESSED_BODY, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public boolean isClimaxing() {
        return this.entityData.get(DATA_CLIMAXING);
    }

    public void setClimaxing(boolean climaxing) {
        this.entityData.set(DATA_CLIMAXING, climaxing);
    }

    public boolean isAttachedToHost() {
        int st = getGoblinState();
        return st == STATE_RIDING_HOLLOW || st == STATE_CLINGING_PLAYER || st == STATE_CONTROLLING_PLAYER;
    }

    public boolean isPossessingBodyEntity() {
        int st = getGoblinState();
        return st == STATE_POSSESSED_ATTACK || st == STATE_POSSESSED_FLEE;
    }

    public boolean shouldHideGoblinWeapons() {
        return getGoblinState() != STATE_FREE;
    }

    @Nullable
    public UUID getVictimPlayerUuid() {
        return victimPlayerUuid;
    }

    public void setForceSpawnWithHollow(boolean force) {
        this.forceSpawnWithHollow = force;
    }

    public void setForceSpawnNormal(boolean force) {
        this.forceSpawnNormal = force;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GoblinFleeWithBodyGoal(this));
        this.goalSelector.addGoal(2, new GoblinSeekDroppedBodyGoal(this));
        this.goalSelector.addGoal(3, new GoblinMeleeGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnData
    ) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (level instanceof ServerLevel srvLevel) {
            boolean shouldRideHollow;
            if (this.forceSpawnWithHollow) {
                shouldRideHollow = true;
            } else if (this.forceSpawnNormal) {
                shouldRideHollow = false;
            } else if (spawnType == MobSpawnType.SPAWN_EGG) {
                shouldRideHollow = false;
            } else {
                // 自然生成：45% 抱着空体怪形态，55% 普通哥布林形态
                shouldRideHollow = srvLevel.random.nextFloat() < 0.45F;
            }
            if (shouldRideHollow) {
                spawnAndAttachHollowBody(srvLevel, difficulty);
            }
        }
        return data;
    }

    private void spawnAndAttachHollowBody(ServerLevel srvLevel, DifficultyInstance difficulty) {
        HollowBodyEntity hollow = YsmBodyMod.HOLLOW_BODY_ENTITY.get().create(srvLevel);
        if (hollow == null) return;
        hollow.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
        hollow.finalizeSpawn(srvLevel, difficulty, MobSpawnType.MOB_SUMMONED, null);
        hollow.bindGoblinController(this);
        srvLevel.addFreshEntity(hollow);
        attachToHollow(hollow);
    }

    public void attachToHollow(HollowBodyEntity hollow) {
        this.hostUuid = hollow.getUUID();
        this.setHostEntityId(hollow.getId());
        this.setGoblinState(STATE_RIDING_HOLLOW);
        this.getNavigation().stop();
        this.setTarget(null);
    }

    public void detachFromHollowAndSeekBody(@Nullable ServerPlayer victim) {
        this.hostUuid = null;
        this.setHostEntityId(-1);
        this.setGoblinState(STATE_FREE);
        this.seekBodyTicks = 420; // 21 秒内优先搜寻并夺舍地上掉落的玩家身体
        this.clingCooldownTicks = 80;
        if (victim != null) {
            this.victimPlayerUuid = victim.getUUID();
            this.setTarget(victim);
        }
        // 微微后跳脱离空体怪
        float yawRad = (float) Math.toRadians(this.getYRot());
        this.setDeltaMovement(Math.sin(yawRad) * 0.32, 0.26, -Math.cos(yawRad) * 0.32);
        this.hurtMarked = true;
    }

    public void startClingingToPlayer(ServerPlayer player) {
        if (player == null || !player.isAlive()) return;
        this.hostUuid = player.getUUID();
        this.victimPlayerUuid = player.getUUID();
        this.setHostEntityId(player.getId());
        this.setGoblinState(STATE_CLINGING_PLAYER);
        this.clingTicksRemaining = 100; // 5 seconds
        this.shakeProgress = 0.0F;
        this.climaxCountdownTicks = -1;
        this.climaxDurationTicks = 0;
        this.setClimaxing(false);
        this.getNavigation().stop();
        this.setTarget(null);

        BodyLogicHandler.syncPostTrainState(player);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.0F, 0.75F);
        player.displayClientMessage(Component.literal("§c§l哥布林抱住了你的背后！快疾跑跳跃把它甩下来！(5.0s)"), true);
    }

    public void onHostJump(ServerPlayer player) {
        if (getGoblinState() != STATE_CLINGING_PLAYER) return;
        if (hostUuid == null || !hostUuid.equals(player.getUUID())) return;
        float add = player.isSprinting() ? 11.0F : 5.0F;
        this.shakeProgress = Math.min(100.0F, this.shakeProgress + add);
    }

    public void shakeOffFromPlayer(ServerPlayer player) {
        this.hostUuid = null;
        this.setHostEntityId(-1);
        this.setGoblinState(STATE_FREE);
        this.clingTicksRemaining = 0;
        this.shakeProgress = 0.0F;
        this.stunTicks = 50; // 2.5s 眩晕
        this.clingCooldownTicks = 140; // 7s 内不会再次抱背
        this.setClimaxing(false);
        this.climaxDurationTicks = 0;

        float yawRad = (float) Math.toRadians(player.getYRot());
        double bx = Math.sin(yawRad);
        double bz = -Math.cos(yawRad);
        this.moveTo(player.getX() + bx * 1.1, player.getY() + 0.15, player.getZ() + bz * 1.1, player.getYRot(), 0.0F);
        this.setDeltaMovement(bx * 0.65, 0.35, bz * 0.65);
        this.hurtMarked = true;

        BodyLogicHandler.syncPostTrainState(player);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 1.15F);
        player.displayClientMessage(Component.literal("§a成功将背后的哥布林甩了下来！"), true);
    }

    /**
     * 玩家在被哥布林接管控制权期间主动脱离身体 -> 哥布林接管这具脱离的玩家身体与玩家武器，反过来攻击史莱姆玩家！
     */
    public void takeOverDetachedPlayerBody(ItemStack bodyStack, ItemStack weaponStack, ServerPlayer victim, int targetState) {
        this.hostUuid = null;
        this.setHostEntityId(-1);
        this.victimPlayerUuid = victim != null ? victim.getUUID() : null;
        this.setPossessedBodyStack(bodyStack);
        this.stolenWeapon = (weaponStack == null || weaponStack.isEmpty()) ? ItemStack.EMPTY : weaponStack.copy();
        this.setGoblinState(targetState);
        this.clingTicksRemaining = 0;
        this.shakeProgress = 0.0F;
        this.seekBodyTicks = 0;

        // 装备玩家武器和身体盔甲（dropChance = 0，死亡时统一由 onDeath 安全返还，避免重复刷装备或丢失）
        this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        applyBodyArmorToSelf(bodyStack);

        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        int lewdLv = contents != null ? contents.lewdnessLevel() : 0;
        this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, contents);
        this.climaxDurationTicks = 0;
        this.setClimaxing(false);

        if (victim != null) {
            BodyLogicHandler.syncPostTrainState(victim);
            if (targetState == STATE_POSSESSED_ATTACK) {
                this.setTarget(victim);
                victim.sendSystemMessage(Component.literal("§c§l哥布林已完全接管你的身体，正拿着你的武器向你袭来！击败它夺回身体！"));
            } else {
                this.setTarget(null);
                victim.sendSystemMessage(Component.literal("§c§l你的身体被哥布林夺舍并带跑了！快追击它或等它高潮停下夺回身体！"));
            }
        }
    }

    private void applyBodyArmorToSelf(ItemStack bodyStack) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            this.setItemSlot(slot, ItemStack.EMPTY);
            this.setDropChance(slot, 0.0F);
        }
        if (bodyStack == null || bodyStack.isEmpty()) return;
        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return;
        List<ItemStack> stored = contents.storedSlots();
        if (stored.size() > 30) {
            this.setItemSlot(EquipmentSlot.FEET, stored.get(27).copy());
            this.setItemSlot(EquipmentSlot.LEGS, stored.get(28).copy());
            this.setItemSlot(EquipmentSlot.CHEST, stored.get(29).copy());
            this.setItemSlot(EquipmentSlot.HEAD, stored.get(30).copy());
        }
    }

    /**
     * 淫乱度决定哥布林操控玩家身体时的高潮间隔：
     * 身体越淫乱越容易高潮（时间从半分钟 30s=600t 到 3分钟 180s=3600t 不等）。
     */
    public int rollNextClimaxIntervalTicks(int lewdLv, @Nullable BodyContents contents) {
        float frac = Mth.clamp(lewdLv / (float) BodyContents.MAX_LEWDNESS_LEVEL, 0.0F, 1.0F);
        float baseTicks = Mth.lerp(frac, 3600.0F, 600.0F);
        // 若身体带有催情符，高潮更频繁（但仍保持在 30s~180s 区间内）
        if (contents != null && !contents.charmSlot().isEmpty()
                && contents.charmSlot().getItem() instanceof AphrodisiacCharmItem) {
            baseTicks *= 0.65F;
        }
        float jitter = 0.90F + this.random.nextFloat() * 0.20F;
        return Mth.clamp(Math.round(baseTicks * jitter), 600, 3600);
    }

    /**
     * 淫乱度决定高潮持续时间：
     * 身体越淫乱高潮时间越久（时间从 15秒=300t 到 45秒=900t 不等）。
     */
    public int rollClimaxDurationTicks(int lewdLv) {
        float frac = Mth.clamp(lewdLv / (float) BodyContents.MAX_LEWDNESS_LEVEL, 0.0F, 1.0F);
        float baseTicks = Mth.lerp(frac, 300.0F, 900.0F);
        float jitter = 0.94F + this.random.nextFloat() * 0.12F;
        return Mth.clamp(Math.round(baseTicks * jitter), 300, 900);
    }

    public int getCurrentControlledBodyLewdness(@Nullable ServerPlayer hostPlayer) {
        if (hostPlayer != null) {
            return BodyLogicHandler.getBodyLewdnessLevel(hostPlayer);
        }
        ItemStack body = getPossessedBodyStack();
        if (!body.isEmpty()) {
            BodyContents c = body.get(YsmBodyMod.BODY_CONTENTS.get());
            if (c != null) return c.lewdnessLevel();
        }
        return 0;
    }

    @Nullable
    public BodyContents getCurrentControlledBodyContents(@Nullable ServerPlayer hostPlayer) {
        if (hostPlayer != null) {
            PlayerBodyAttachment att = hostPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                return att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            }
        }
        ItemStack body = getPossessedBodyStack();
        if (!body.isEmpty()) {
            return body.get(YsmBodyMod.BODY_CONTENTS.get());
        }
        return null;
    }

    private void tickClimaxBehavior(ServerLevel srvLevel, @Nullable ServerPlayer hostPlayer) {
        int lewdLv = getCurrentControlledBodyLewdness(hostPlayer);
        BodyContents bc = getCurrentControlledBodyContents(hostPlayer);

        if (this.climaxDurationTicks > 0) {
            this.climaxDurationTicks--;
            if (!isClimaxing()) setClimaxing(true);
            this.getNavigation().stop();
            Vec3 v = this.getDeltaMovement();
            if (v.x != 0.0 || v.z != 0.0) {
                this.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
                this.hurtMarked = true;
            }
            if (this.tickCount % 3 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        this.getX(), this.getY() + 1.5, this.getZ(),
                        2, 0.38, 0.25, 0.38, 0.03);
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        this.getX(), this.getY() + 0.65, this.getZ(),
                        3, 0.16, 0.04, 0.16, 0.0);
            }
            if (this.tickCount % 4 == 0) {
                srvLevel.playSound(null, this.getX(), this.getY() + 0.65, this.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.HOSTILE,
                        0.75F, 1.0F + srvLevel.random.nextFloat() * 0.25F);
            }
            if (this.climaxDurationTicks == 0) {
                setClimaxing(false);
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            }
            return;
        }

        if (isClimaxing()) {
            setClimaxing(false);
        }
        if (this.climaxCountdownTicks < 0) {
            this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
        } else if (this.climaxCountdownTicks == 0) {
            int dur = rollClimaxDurationTicks(lewdLv);
            this.climaxDurationTicks = dur;
            setClimaxing(true);
            this.getNavigation().stop();
            if (hostPlayer != null) {
                BodyLogicHandler.applyClimaxWithReason(hostPlayer, dur, lewdLv >= 17 ? 1 : 0, false, true, true, "哥布林操控这具身体时高潮");
            }
            if (victimPlayerUuid != null) {
                ServerPlayer vp = srvLevel.getServer().getPlayerList().getPlayer(victimPlayerUuid);
                if (vp != null && vp.level() == srvLevel && vp.distanceToSqr(this) <= 4096.0) {
                    vp.displayClientMessage(Component.literal("§d§l哥布林在你的身体里高潮失能了(" + (dur / 20) + "秒)！快趁现在反击！"), true);
                }
            }
            srvLevel.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.5, this.getZ(),
                    8, 0.45, 0.35, 0.45, 0.04);
        } else {
            this.climaxCountdownTicks--;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !(this.level() instanceof ServerLevel srvLevel)) {
            return;
        }

        if (this.clingCooldownTicks > 0) this.clingCooldownTicks--;
        if (this.stunTicks > 0) {
            this.stunTicks--;
            this.getNavigation().stop();
            return;
        }
        if (this.seekBodyTicks > 0) this.seekBodyTicks--;
        if (this.hostControlAttackCooldown > 0) this.hostControlAttackCooldown--;

        int state = getGoblinState();
        switch (state) {
            case STATE_RIDING_HOLLOW -> tickRidingHollow(srvLevel);
            case STATE_CLINGING_PLAYER -> tickClingingPlayer(srvLevel);
            case STATE_CONTROLLING_PLAYER -> tickControllingPlayer(srvLevel);
            case STATE_POSSESSED_ATTACK, STATE_POSSESSED_FLEE -> {
                tickClimaxBehavior(srvLevel, null);
                if (state == STATE_POSSESSED_ATTACK && !isClimaxing() && victimPlayerUuid != null) {
                    ServerPlayer victim = srvLevel.getServer().getPlayerList().getPlayer(victimPlayerUuid);
                    if (victim != null && victim.isAlive() && !victim.isCreative() && !victim.isSpectator()
                            && victim.level() == srvLevel) {
                        this.setTarget(victim);
                    }
                }
            }
            default -> {
                if (isClimaxing()) setClimaxing(false);
            }
        }
    }

    private void tickRidingHollow(ServerLevel srvLevel) {
        Entity host = resolveHostEntity(srvLevel);
        if (!(host instanceof HollowBodyEntity hollow) || !hollow.isAlive()) {
            this.hostUuid = null;
            this.setHostEntityId(-1);
            this.setGoblinState(STATE_FREE);
            return;
        }
        if (getHostEntityId() != hollow.getId()) {
            setHostEntityId(hollow.getId());
        }
        // 紧贴在空体怪背后（位置同步，避免碰撞推挤）
        float yaw = hollow.yBodyRot;
        double rad = Math.toRadians(yaw);
        double bx = Math.sin(rad) * 0.32;
        double bz = -Math.cos(rad) * 0.32;
        this.moveTo(hollow.getX() + bx, hollow.getY(), hollow.getZ() + bz, yaw, 0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
    }

    private void tickClingingPlayer(ServerLevel srvLevel) {
        Entity host = resolveHostEntity(srvLevel);
        if (!(host instanceof ServerPlayer player) || !player.isAlive()
                || player.isCreative() || player.isSpectator()
                || !player.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                || BodyLogicHandler.isInTrainingPod(player)) {
            this.hostUuid = null;
            this.setHostEntityId(-1);
            this.setGoblinState(STATE_FREE);
            if (host instanceof ServerPlayer sp) BodyLogicHandler.syncPostTrainState(sp);
            return;
        }
        if (getHostEntityId() != player.getId()) {
            setHostEntityId(player.getId());
        }
        followBehindHost(player);

        // 抱在背后期间给予轻微缓慢感
        MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() <= 10) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false, true));
        }

        // 挣脱进度计算（自然衰减，只有立刻全力疾跑+连续跳跃才有可能甩掉）
        this.shakeProgress = Math.max(0.0F, this.shakeProgress - 0.25F);
        if (player.isSprinting() && player.getDeltaMovement().horizontalDistanceSqr() > 0.015) {
            this.shakeProgress = Math.min(100.0F, this.shakeProgress + 0.35F);
        }

        if (this.shakeProgress >= 100.0F) {
            shakeOffFromPlayer(player);
            return;
        }

        this.clingTicksRemaining--;
        if (this.tickCount % 4 == 0) {
            int pct = Math.min(99, (int) this.shakeProgress);
            float sec = Math.max(0.0F, this.clingTicksRemaining / 20.0F);
            player.displayClientMessage(Component.literal(
                    String.format("§c§l哥布林抱住了你的背后！疾跑跳跃甩脱: §e%d%% §7(剩余 %.1fs)", pct, sec)
            ), true);
        }

        if (this.clingTicksRemaining <= 0) {
            this.setGoblinState(STATE_CONTROLLING_PLAYER);
            BodyContents bc = getCurrentControlledBodyContents(player);
            int lewdLv = getCurrentControlledBodyLewdness(player);
            this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            this.climaxDurationTicks = 0;
            this.hostWanderYaw = player.getYRot();
            BodyLogicHandler.syncPostTrainState(player);
            srvLevel.playSound(null, player.blockPosition(),
                    SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.7F, 1.35F);
            player.sendSystemMessage(Component.literal("§c§l哥布林已接管你的身体控制权！你无法操作身体，请按 B 键脱离身体并击败哥布林！"));
        }
    }

    private void tickControllingPlayer(ServerLevel srvLevel) {
        Entity host = resolveHostEntity(srvLevel);
        if (!(host instanceof ServerPlayer player) || !player.isAlive()
                || player.isCreative() || player.isSpectator()
                || !player.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
            this.hostUuid = null;
            this.setHostEntityId(-1);
            this.setGoblinState(STATE_FREE);
            this.setClimaxing(false);
            if (host instanceof ServerPlayer sp) BodyLogicHandler.syncPostTrainState(sp);
            return;
        }
        if (getHostEntityId() != player.getId()) {
            setHostEntityId(player.getId());
        }
        followBehindHost(player);
        tickClimaxBehavior(srvLevel, player);

        if (this.tickCount % 20 == 0) {
            if (isClimaxing()) {
                player.displayClientMessage(Component.literal("§d§l哥布林在你的身体里高潮失能了！按 B 键脱离身体反击！"), true);
            } else {
                player.displayClientMessage(Component.literal("§c§l哥布林已接管身体控制权！按 B 键脱离身体反击！"), true);
            }
        }

        if (isClimaxing()) {
            player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
            player.hurtMarked = true;
            return;
        }

        // 哥布林接管玩家身体行动：寻找附近其他玩家主动攻击，否则操纵玩家四处走动
        ServerPlayer nearbyTarget = null;
        double bestDistSq = 144.0;
        for (ServerPlayer other : srvLevel.players()) {
            if (other != player && other.isAlive() && !other.isCreative() && !other.isSpectator()) {
                double dSq = other.distanceToSqr(player);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearbyTarget = other;
                }
            }
        }

        if (nearbyTarget != null) {
            Vec3 diff = nearbyTarget.position().subtract(player.position());
            double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
            float targetYaw = (float) (Math.toDegrees(Math.atan2(-diff.x, diff.z)));
            player.setYRot(targetYaw);
            player.setYHeadRot(targetYaw);
            player.yBodyRot = targetYaw;
            if (horiz > 1.8) {
                double spd = 0.24;
                player.setDeltaMovement((diff.x / horiz) * spd, player.getDeltaMovement().y, (diff.z / horiz) * spd);
                player.hurtMarked = true;
            }
            if (bestDistSq <= 6.25 && this.hostControlAttackCooldown <= 0) {
                this.hostControlAttackCooldown = 16;
                player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                player.attack(nearbyTarget);
            }
        } else {
            if (this.tickCount % 50 == 0) {
                this.hostWanderYaw = (this.hostWanderYaw + (this.random.nextFloat() - 0.5F) * 140.0F) % 360.0F;
            }
            double rad = Math.toRadians(this.hostWanderYaw);
            double fx = -Math.sin(rad) * 0.14;
            double fz = Math.cos(rad) * 0.14;
            player.setYRot(this.hostWanderYaw);
            player.setYHeadRot(this.hostWanderYaw);
            player.yBodyRot = this.hostWanderYaw;
            player.setDeltaMovement(fx, player.getDeltaMovement().y, fz);
            player.hurtMarked = true;
        }
    }

    private void followBehindHost(LivingEntity host) {
        float yaw = host.yBodyRot;
        double rad = Math.toRadians(yaw);
        double bx = Math.sin(rad) * 0.34;
        double bz = -Math.cos(rad) * 0.34;
        this.moveTo(host.getX() + bx, host.getY(), host.getZ() + bz, yaw, 0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
    }

    @Nullable
    private Entity resolveHostEntity(ServerLevel srvLevel) {
        int id = getHostEntityId();
        if (id >= 0) {
            Entity byId = srvLevel.getEntity(id);
            if (byId != null && byId.isAlive()) return byId;
        }
        if (this.hostUuid != null) {
            Entity byUuid = srvLevel.getEntity(this.hostUuid);
            if (byUuid != null && byUuid.isAlive()) return byUuid;
            ServerPlayer p = srvLevel.getServer().getPlayerList().getPlayer(this.hostUuid);
            if (p != null && p.level() == srvLevel && p.isAlive()) return p;
        }
        return null;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isClimaxing() || isAttachedToHost() || getGoblinState() == STATE_POSSESSED_FLEE) {
            return false;
        }
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide
                && getGoblinState() == STATE_FREE
                && this.clingCooldownTicks <= 0
                && target instanceof ServerPlayer sp
                && sp.isAlive()
                && !sp.isCreative()
                && !sp.isSpectator()
                && sp.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                && !BodyLogicHandler.isInTrainingPod(sp)
                && sp.getHealth() <= sp.getMaxHealth() * 0.5F
                && BodyLogicHandler.findGoblinOnPlayer(sp) == null) {
            startClingingToPlayer(sp);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 普通哥布林形态（非高潮）格挡所有远程攻击（箭矢/三叉戟/投掷物）
        if (!this.level().isClientSide
                && getGoblinState() == STATE_FREE
                && !isClimaxing()
                && source.is(DamageTypeTags.IS_PROJECTILE)) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 1.15F);
            if (this.level() instanceof ServerLevel srvLevel) {
                srvLevel.sendParticles(ParticleTypes.CRIT,
                        this.getX(), this.getY() + 0.9, this.getZ(),
                        6, 0.25, 0.25, 0.25, 0.08);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            // 1. 若正在抱住/控制玩家，立即释放玩家控制状态
            if (getGoblinState() == STATE_CLINGING_PLAYER || getGoblinState() == STATE_CONTROLLING_PLAYER) {
                Entity host = resolveHostEntity(srvLevel);
                this.hostUuid = null;
                this.setHostEntityId(-1);
                this.setGoblinState(STATE_FREE);
                if (host instanceof ServerPlayer sp) {
                    BodyLogicHandler.syncPostTrainState(sp);
                }
            }
            // 2. 若正在抱着空体怪，恢复空体怪为普通形态
            if (getGoblinState() == STATE_RIDING_HOLLOW) {
                Entity host = resolveHostEntity(srvLevel);
                if (host instanceof HollowBodyEntity hollow && hollow.isAlive()) {
                    hollow.releaseGoblinController();
                }
            }
            // 3. 若正夺舍着玩家身体，完好无损地把身体实体和抢走的武器掉落在原地！
            ItemStack possessed = getPossessedBodyStack();
            if (!possessed.isEmpty()) {
                BodyEntity droppedBody = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), srvLevel);
                droppedBody.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
                droppedBody.setBodyStack(possessed.copyWithCount(1));
                if (this.victimPlayerUuid != null) {
                    droppedBody.setOwnerUUID(this.victimPlayerUuid);
                }
                srvLevel.addFreshEntity(droppedBody);
                WildBodySavedData.get(srvLevel).trackBodyEntity(srvLevel, droppedBody);
                setPossessedBodyStack(ItemStack.EMPTY);

                if (this.victimPlayerUuid != null) {
                    ServerPlayer owner = srvLevel.getServer().getPlayerList().getPlayer(this.victimPlayerUuid);
                    if (owner != null) {
                        owner.sendSystemMessage(Component.literal(
                                "§a哥布林已被击败！你的身体已掉落在 (" + this.blockPosition().getX() + ", "
                                        + this.blockPosition().getY() + ", " + this.blockPosition().getZ() + ")！"
                        ));
                    }
                }
            }
            if (!this.stolenWeapon.isEmpty()) {
                ItemEntity dropWep = new ItemEntity(srvLevel, this.getX(), this.getY() + 0.5, this.getZ(), this.stolenWeapon.copy());
                dropWep.setDefaultPickUpDelay();
                srvLevel.addFreshEntity(dropWep);
                this.stolenWeapon = ItemStack.EMPTY;
            }
        }
        super.die(damageSource);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (recentlyHit || damageSource.getEntity() instanceof Player) {
            this.spawnAtLocation(new ItemStack(Items.EMERALD, 1 + this.random.nextInt(3)));
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // 携带玩家身体或控制玩家时绝不刷没，防止玩家身体永久丢失
        if (!getPossessedBodyStack().isEmpty() || isAttachedToHost()) {
            return false;
        }
        return super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public boolean isPushable() {
        return !isAttachedToHost();
    }

    @Override
    public boolean isSilent() {
        return true;
    }

    @Override
    public void playAmbientSound() {
        // 哥布林不发出任何叫声
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GoblinState", getGoblinState());
        tag.putBoolean("Climaxing", isClimaxing());
        tag.putInt("ClimaxCountdown", climaxCountdownTicks);
        tag.putInt("ClimaxDuration", climaxDurationTicks);
        tag.putInt("ClingTicks", clingTicksRemaining);
        tag.putFloat("ShakeProgress", shakeProgress);
        tag.putInt("SeekBodyTicks", seekBodyTicks);
        if (hostUuid != null) tag.putUUID("HostUuid", hostUuid);
        if (victimPlayerUuid != null) tag.putUUID("VictimPlayerUuid", victimPlayerUuid);
        ItemStack possessed = getPossessedBodyStack();
        if (!possessed.isEmpty()) {
            tag.put("PossessedBody", possessed.save(this.registryAccess()));
        }
        if (!stolenWeapon.isEmpty()) {
            tag.put("StolenWeapon", stolenWeapon.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int st = tag.getInt("GoblinState");
        if (st == STATE_CLINGING_PLAYER || st == STATE_CONTROLLING_PLAYER) {
            // 防止重载世界后卡在玩家身上，安全恢复为自由状态
            st = STATE_FREE;
        }
        setGoblinState(st);
        setClimaxing(tag.getBoolean("Climaxing"));
        this.climaxCountdownTicks = tag.contains("ClimaxCountdown") ? tag.getInt("ClimaxCountdown") : -1;
        this.climaxDurationTicks = tag.getInt("ClimaxDuration");
        this.clingTicksRemaining = tag.getInt("ClingTicks");
        this.shakeProgress = tag.getFloat("ShakeProgress");
        this.seekBodyTicks = tag.getInt("SeekBodyTicks");
        if (tag.hasUUID("HostUuid")) this.hostUuid = tag.getUUID("HostUuid");
        if (tag.hasUUID("VictimPlayerUuid")) this.victimPlayerUuid = tag.getUUID("VictimPlayerUuid");
        if (tag.contains("PossessedBody")) {
            setPossessedBodyStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("PossessedBody")));
            applyBodyArmorToSelf(getPossessedBodyStack());
        }
        if (tag.contains("StolenWeapon")) {
            this.stolenWeapon = ItemStack.parseOptional(this.registryAccess(), tag.getCompound("StolenWeapon"));
            this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    // ==================== AI Goals ====================

    private static class GoblinMeleeGoal extends MeleeAttackGoal {
        private final GoblinEntity goblin;

        public GoblinMeleeGoal(GoblinEntity goblin) {
            super(goblin, 1.05, true);
            this.goblin = goblin;
        }

        @Override
        public boolean canUse() {
            int st = goblin.getGoblinState();
            if (goblin.isClimaxing() || goblin.stunTicks > 0) return false;
            if (st != STATE_FREE && st != STATE_POSSESSED_ATTACK) return false;
            return super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            int st = goblin.getGoblinState();
            if (goblin.isClimaxing() || goblin.stunTicks > 0) return false;
            if (st != STATE_FREE && st != STATE_POSSESSED_ATTACK) return false;
            return super.canContinueToUse();
        }
    }

    private static class GoblinSeekDroppedBodyGoal extends Goal {
        private final GoblinEntity goblin;
        @Nullable
        private BodyEntity targetBody;

        public GoblinSeekDroppedBodyGoal(GoblinEntity goblin) {
            this.goblin = goblin;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (goblin.getGoblinState() != STATE_FREE || goblin.seekBodyTicks <= 0 || goblin.isClimaxing()) {
                return false;
            }
            if (!(goblin.level() instanceof ServerLevel srvLevel)) return false;
            List<BodyEntity> bodies = srvLevel.getEntitiesOfClass(
                    BodyEntity.class,
                    goblin.getBoundingBox().inflate(28.0),
                    b -> b.isAlive() && !b.getBodyStack().isEmpty()
            );
            if (bodies.isEmpty()) return false;
            BodyEntity best = null;
            double bestDistSq = Double.MAX_VALUE;
            for (BodyEntity b : bodies) {
                BodyContents c = b.getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && c.hollowBody()) continue;
                boolean matchesVictim = goblin.victimPlayerUuid != null && goblin.victimPlayerUuid.equals(b.getOwnerUUID());
                double dSq = b.distanceToSqr(goblin);
                double score = matchesVictim ? dSq * 0.25 : dSq;
                if (score < bestDistSq) {
                    bestDistSq = score;
                    best = b;
                }
            }
            this.targetBody = best;
            return this.targetBody != null;
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_FREE
                    && goblin.seekBodyTicks > 0
                    && !goblin.isClimaxing()
                    && targetBody != null
                    && targetBody.isAlive();
        }

        @Override
        public void tick() {
            if (targetBody == null || !targetBody.isAlive()) return;
            goblin.getLookControl().setLookAt(targetBody, 30.0F, 30.0F);
            goblin.getNavigation().moveTo(targetBody, 1.25);

            if (goblin.distanceToSqr(targetBody) <= 3.2) {
                ItemStack bodyStack = targetBody.getBodyStack().copy();
                UUID ownerUuid = targetBody.getOwnerUUID();
                if (goblin.level() instanceof ServerLevel srvLevel) {
                    WildBodySavedData.get(srvLevel).removeEntity(targetBody.getUUID());
                }
                targetBody.discard();
                targetBody = null;

                ServerPlayer ownerPlayer = null;
                if (goblin.level() instanceof ServerLevel srvLevel) {
                    UUID lookup = ownerUuid != null ? ownerUuid : goblin.victimPlayerUuid;
                    if (lookup != null) {
                        ownerPlayer = srvLevel.getServer().getPlayerList().getPlayer(lookup);
                    }
                }
                if (ownerUuid != null) {
                    goblin.victimPlayerUuid = ownerUuid;
                }
                goblin.takeOverDetachedPlayerBody(bodyStack, ItemStack.EMPTY, ownerPlayer, STATE_POSSESSED_FLEE);
            }
        }
    }

    private static class GoblinFleeWithBodyGoal extends Goal {
        private final GoblinEntity goblin;
        private int recalcTicks = 0;

        public GoblinFleeWithBodyGoal(GoblinEntity goblin) {
            this.goblin = goblin;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return goblin.getGoblinState() == STATE_POSSESSED_FLEE && !goblin.isClimaxing();
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_POSSESSED_FLEE && !goblin.isClimaxing();
        }

        @Override
        public void tick() {
            if (goblin.isClimaxing()) {
                goblin.getNavigation().stop();
                return;
            }
            if (recalcTicks > 0) {
                recalcTicks--;
                if (!goblin.getNavigation().isDone()) return;
            }
            recalcTicks = 12;

            Player nearest = goblin.level().getNearestPlayer(goblin, 40.0);
            Vec3 awayFrom = nearest != null ? nearest.position() : goblin.position().add(1, 0, 0);
            Vec3 fleePos = DefaultRandomPos.getPosAway(goblin, 18, 7, awayFrom);
            if (fleePos != null) {
                goblin.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, 1.18);
            }
        }
    }
}
