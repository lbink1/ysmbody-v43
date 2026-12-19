package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.ChastityLockData;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ChastityLockItem;
import com.example.ysmbody.item.ClarityCharmItem;
import com.example.ysmbody.item.NippleBellClampsItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class GoblinEntity extends Monster {
    public static final int STATE_FREE = 0;
    public static final int STATE_RIDING_HOLLOW = 1;
    public static final int STATE_CLINGING_PLAYER = 2;
    public static final int STATE_CONTROLLING_PLAYER = 3;
    public static final int STATE_POSSESSED_ATTACK = 4;
    public static final int STATE_POSSESSED_FLEE = 5;

    private static final double FLEE_STOP_DISTANCE = 50.0;
    private static final double FLEE_DETECT_DISTANCE = 20.0;
    private static final double FLEE_SPEED_MODIFIER = 1.06;
    private static final DustParticleOptions PINK_CROTCH_GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.78F), 0.78F);

    private static final ResourceLocation GOBLIN_CLIMAX1_SLOW_ID =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "goblin_climax1_slow");
    private static final ResourceLocation GOBLIN_CLIMAX2_IMMOBILIZE_ID =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "goblin_climax2_immobilize");
    private static final ResourceLocation GOBLIN_CLIMAX_WEAKNESS_ID =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "goblin_climax_weakness");

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HOST_ID =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_POSSESSED_BODY =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.ITEM_STACK);
    // 0 = 无高潮, 1 = 高潮 I, 2 = 高潮 II
    private static final EntityDataAccessor<Integer> DATA_CLIMAX_LEVEL =
            SynchedEntityData.defineId(GoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FORCED_CROUCH =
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
    private int detachGraceTicks = 0;
    private double hostPrevX = Double.NaN;
    private double hostPrevZ = Double.NaN;

    // 逃跑惊吓状态：true 表示正在逃跑（离开玩家50格后停下待机），false 表示待机中（玩家进入20格且被发现时受刺激重新逃跑）
    private boolean fleeAlerted = true;
    private boolean syncingSharedHealth = false;
    private final Set<UUID> provokedSlimePlayers = new HashSet<>();
    private double lastHorizMoveDist = 0.0;

    // Climax & toy simulation state when controlling/possessing a player body
    private int climaxCountdownTicks = -1;
    private int climaxDurationTicks = 0;
    private int climaxAmp = 0;
    private int eggClimaxCooldownTicks = -1;
    private int postClimaxImmunityTicks = 0;
    private int postTrainWeakTicks = 0;
    private int postTrainAfterglowTicks = 0;
    private int lewdArousal = 0;
    private boolean charmClimaxActive = false;
    private boolean eggClimaxSustained = false;
    private int liveBellChance = -1;
    private int storedClimaxTicks = 0;
    private double prevMoveX = Double.NaN;
    private double prevMoveZ = Double.NaN;
    private double bellDistAcc = 0.0;
    private double chestMoveAcc = 0.0;
    private double heelsDistAcc = 0.0;
    private boolean heelsLeftFoot = false;
    private boolean prevOnGround = true;

    private int hostControlAttackCooldown = 0;
    private float hostWanderYaw = 0.0F;

    public GoblinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                // 略低于小僵尸 (小僵尸约 0.345，成年僵尸 0.23)
                .add(Attributes.MOVEMENT_SPEED, 0.315)
                .add(Attributes.FOLLOW_RANGE, 35.0)
                // 稍微降低后的近战伤害 (6.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    public static boolean checkGoblinSpawnRules(
            EntityType<GoblinEntity> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (!BodyLogicHandler.isVanillaMonsterSpawnAllowed(level, pos)) {
            return false;
        }
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            // 常态下仅在地下矿洞内自然生成（见不到天空、天空光照为 0、位于地下海拔）
            if (level.canSeeSky(pos)
                    || level.getBrightness(LightLayer.SKY, pos) > 0
                    || pos.getY() >= level.getSeaLevel() - 2) {
                return false;
            }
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
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, STATE_FREE);
        builder.define(DATA_HOST_ID, -1);
        builder.define(DATA_POSSESSED_BODY, ItemStack.EMPTY);
        builder.define(DATA_CLIMAX_LEVEL, 0);
        builder.define(DATA_FORCED_CROUCH, false);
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

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) {
            boolean attached = isAttachedToHost();
            this.noPhysics = attached;
            this.setNoGravity(attached);
            if (attached) {
                this.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (isAttachedToHost()) {
            Entity host = this.level().getEntity(getHostEntityId());
            if (host != null && host.isAlive()) {
                return host.getBoundingBoxForCulling().inflate(1.2);
            }
        }
        if (isPossessingBodyEntity()) {
            return this.getBoundingBox().inflate(0.7, 1.2, 0.7);
        }
        return super.getBoundingBoxForCulling();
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

    public int getClimaxLevel() {
        return this.entityData.get(DATA_CLIMAX_LEVEL);
    }

    public void setClimaxLevel(int level) {
        this.entityData.set(DATA_CLIMAX_LEVEL, Math.max(0, Math.min(2, level)));
    }

    public boolean isClimaxing() {
        return getClimaxLevel() > 0;
    }

    public boolean isClimaxLevel2() {
        return getClimaxLevel() >= 2;
    }

    public boolean isForcedCrouching() {
        return this.entityData.get(DATA_FORCED_CROUCH);
    }

    public void setForcedCrouching(boolean crouch) {
        this.entityData.set(DATA_FORCED_CROUCH, crouch);
    }

    public boolean isFleeAlerted() {
        return fleeAlerted;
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

    public void markSlimeProvoked(UUID playerUuid) {
        if (playerUuid != null) {
            this.provokedSlimePlayers.add(playerUuid);
        }
    }

    public boolean canAttackEntity(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return false;
        if (target instanceof Player p) {
            if (p.isCreative() || p.isSpectator()) return false;
            if (BodyLogicHandler.isHollowAbsorbClimaxSafe(p)) return false;
            if (this.detachGraceTicks > 0 && this.victimPlayerUuid != null
                    && this.victimPlayerUuid.equals(p.getUUID())) {
                return false;
            }
            // 哥布林不再主动攻击史莱姆玩家，除非该史莱姆玩家先攻击了哥布林
            if (!p.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                    && !this.provokedSlimePlayers.contains(p.getUUID())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !canAttackEntity(target)) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    public void syncSharedHealthFromHollow(float newHealth, @Nullable DamageSource source) {
        if (this.syncingSharedHealth || getGoblinState() != STATE_RIDING_HOLLOW || !this.isAlive()) return;
        this.syncingSharedHealth = true;
        try {
            if (newHealth <= 0.0F) {
                DamageSource killSrc = source != null ? source : this.damageSources().genericKill();
                this.invulnerableTime = 0;
                super.hurt(killSrc, Math.max(this.getMaxHealth() * 10.0F, 999.0F));
                if (this.isAlive()) {
                    this.setHealth(0.0F);
                    this.die(killSrc);
                }
            } else {
                this.setHealth(Math.max(0.5F, Math.min(this.getMaxHealth(), newHealth)));
                this.hurtTime = 10;
                this.hurtDuration = 10;
            }
        } finally {
            this.syncingSharedHealth = false;
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GoblinFleeWithBodyGoal(this));
        this.goalSelector.addGoal(2, new GoblinSeekDroppedBodyGoal(this));
        this.goalSelector.addGoal(3, new GoblinMeleeGoal(this));
        this.goalSelector.addGoal(4, new GoblinFreeStrollGoal(this, 0.85));
        this.goalSelector.addGoal(5, new GoblinLookAtPlayerGoal(this, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                Player.class,
                2,
                true,
                false,
                target -> target instanceof LivingEntity le && this.canAttackEntity(le)
        ));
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
        this.hostPrevX = player.getX();
        this.hostPrevZ = player.getZ();
        this.climaxCountdownTicks = -1;
        this.climaxDurationTicks = 0;
        this.climaxAmp = 0;
        this.setClimaxLevel(0);
        this.setForcedCrouching(false);
        this.getNavigation().stop();
        this.setTarget(null);

        this.setPersistenceRequired();
        BodyLogicHandler.syncPostTrainState(player);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.0F, 0.75F);
    }

    public void onHostJump(ServerPlayer player) {
        if (getGoblinState() != STATE_CLINGING_PLAYER) return;
        if (hostUuid == null || !hostUuid.equals(player.getUUID())) return;
        float add = player.isSprinting() ? 20.0F : 9.0F;
        this.shakeProgress = Math.min(100.0F, this.shakeProgress + add);
    }

    public void shakeOffFromPlayer(ServerPlayer player) {
        this.hostUuid = null;
        this.setHostEntityId(-1);
        this.setGoblinState(STATE_FREE);
        this.clingTicksRemaining = 0;
        this.shakeProgress = 0.0F;
        this.stunTicks = 60; // 3.0s 眩晕
        this.clingCooldownTicks = 140; // 7s 内不会再次抱背
        this.setClimaxLevel(0);
        this.setForcedCrouching(false);
        this.climaxDurationTicks = 0;
        this.climaxAmp = 0;
        clearClimaxAttributeModifiers();

        float yawRad = (float) Math.toRadians(player.getYRot());
        double bx = Math.sin(yawRad);
        double bz = -Math.cos(yawRad);
        this.moveTo(player.getX() + bx * 1.1, player.getY() + 0.15, player.getZ() + bz * 1.1, player.getYRot(), 0.0F);
        this.setDeltaMovement(bx * 0.65, 0.35, bz * 0.65);
        this.hurtMarked = true;

        BodyLogicHandler.syncPostTrainState(player);
        player.displayClientMessage(Component.empty(), true);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 1.15F);
    }

    private void clearClimaxAttributeModifiers() {
        AttributeInstance moveAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveAttr != null) {
            moveAttr.removeModifier(GOBLIN_CLIMAX1_SLOW_ID);
            moveAttr.removeModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID);
        }
        AttributeInstance atkAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr != null) {
            atkAttr.removeModifier(GOBLIN_CLIMAX_WEAKNESS_ID);
        }
    }

    private void updateClimaxAttributeModifiers(int climaxLv) {
        AttributeInstance moveAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveAttr != null) {
            if (climaxLv >= 2) {
                if (moveAttr.hasModifier(GOBLIN_CLIMAX1_SLOW_ID)) {
                    moveAttr.removeModifier(GOBLIN_CLIMAX1_SLOW_ID);
                }
                if (!moveAttr.hasModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID)) {
                    moveAttr.addTransientModifier(new AttributeModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (climaxLv == 1) {
                if (moveAttr.hasModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID)) {
                    moveAttr.removeModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID);
                }
                if (!moveAttr.hasModifier(GOBLIN_CLIMAX1_SLOW_ID)) {
                    // 高潮 I：与玩家完全一致，移速 -45%（缓慢 III 移速）
                    moveAttr.addTransientModifier(new AttributeModifier(GOBLIN_CLIMAX1_SLOW_ID, -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else {
                if (moveAttr.hasModifier(GOBLIN_CLIMAX1_SLOW_ID)) {
                    moveAttr.removeModifier(GOBLIN_CLIMAX1_SLOW_ID);
                }
                if (moveAttr.hasModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID)) {
                    moveAttr.removeModifier(GOBLIN_CLIMAX2_IMMOBILIZE_ID);
                }
            }
        }

        AttributeInstance atkAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr != null) {
            if (climaxLv > 0) {
                if (!atkAttr.hasModifier(GOBLIN_CLIMAX_WEAKNESS_ID)) {
                    // 高潮期间等效虚弱 V（攻击力大幅削弱，与玩家一致）
                    atkAttr.addTransientModifier(new AttributeModifier(GOBLIN_CLIMAX_WEAKNESS_ID, -20.0, AttributeModifier.Operation.ADD_VALUE));
                }
            } else if (atkAttr.hasModifier(GOBLIN_CLIMAX_WEAKNESS_ID)) {
                atkAttr.removeModifier(GOBLIN_CLIMAX_WEAKNESS_ID);
            }
        }
    }

    /**
     * 玩家在被哥布林接管控制权期间主动脱离身体，或空体哥布林分离后夺舍地上玩家身体。
     * 完整继承身体当时的高潮、缓慢、调教虚弱/余韵状态，并按与玩家完全一致的入体规则触发高潮 I/II (5-15秒)。
     */
    public void takeOverDetachedPlayerBody(ItemStack bodyStack, ItemStack weaponStack, ServerPlayer victim, int targetState) {
        this.hostUuid = null;
        this.setHostEntityId(-1);
        this.victimPlayerUuid = victim != null ? victim.getUUID() : this.victimPlayerUuid;
        this.setPossessedBodyStack(bodyStack);
        this.stolenWeapon = (weaponStack == null || weaponStack.isEmpty()) ? ItemStack.EMPTY : weaponStack.copy();
        this.setGoblinState(targetState);
        this.clingTicksRemaining = 0;
        this.shakeProgress = 0.0F;
        this.seekBodyTicks = 0;
        this.fleeAlerted = (targetState == STATE_POSSESSED_FLEE);

        // 若尚未拿到武器或身体内藏有更强武器，主动从身体内部背包取出最强近战武器装备上
        pullBestWeaponFromPossessedBody();
        this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        applyBodyArmorToSelf(bodyStack);

        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        int lewdLv = contents != null ? contents.lewdnessLevel() : 0;
        this.climaxCountdownTicks = lewdLv > 0 ? rollNextClimaxIntervalTicks(lewdLv, contents) : -1;
        this.climaxDurationTicks = 0;
        this.climaxAmp = 0;
        this.eggClimaxCooldownTicks = -1;
        this.postClimaxImmunityTicks = 0;
        this.postTrainWeakTicks = 0;
        this.postTrainAfterglowTicks = 0;
        this.lewdArousal = 0;
        this.charmClimaxActive = false;
        this.eggClimaxSustained = false;
        this.liveBellChance = (contents != null && !contents.nippleSlot().isEmpty() && contents.nippleSlot().getItem() instanceof NippleBellClampsItem)
                ? NippleBellClampsItem.getCurrentChance(contents.nippleSlot()) : -1;
        this.storedClimaxTicks = (contents != null && !contents.chastitySlot().isEmpty() && contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get()))
                ? ChastityLockItem.getData(contents.chastitySlot()).storedClimaxTicks() : 0;
        this.setClimaxLevel(0);
        this.setForcedCrouching(false);

        if (this.level() instanceof ServerLevel srvLevel) {
            WildBodySavedData.get(srvLevel).trackGoblinBody(srvLevel, this);

            if (contents != null) {
                long nowTick = srvLevel.getGameTime();
                // 1. 继承身体当时残留的调教虚弱/余韵、缓慢与高潮时间（与 BodyLogicHandler.enterBody 一致）
                this.postTrainWeakTicks = (int) Math.max(0L, Math.min(3600L, contents.postTrainWeakUntil() - nowTick));
                this.postTrainAfterglowTicks = (int) Math.max(0L, Math.min(12000L, contents.postTrainAfterglowUntil() - nowTick));

                if (contents.slowUntil() > nowTick) {
                    int remSlow = (int) Math.min(72000L, contents.slowUntil() - nowTick);
                    this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, remSlow, contents.slowAmp(), true, false, false));
                }
                if (contents.climaxUntil() > nowTick) {
                    int remClimax = (int) Math.min(72000L, contents.climaxUntil() - nowTick);
                    triggerPossessedClimax(srvLevel, remClimax, contents.climaxAmp(), false, "身体残留的高潮");
                }

                // 2. 入体自动高潮（与玩家入体规则完全一致：Lv.10 → 10s 高潮 I，Lv.22 → 15s 高潮 I；Lv.17+ / 洗脑员下装自动升级为高潮 II）
                if (lewdLv >= 22) {
                    triggerPossessedClimax(srvLevel, 300, 0, true, "身体极度敏感");
                } else if (lewdLv >= 10) {
                    triggerPossessedClimax(srvLevel, 200, 0, true, "身体过于敏感");
                }
            }
        }

        // 抱着玩家身体后设为持久化，永不因距离或刷怪上限而刷新消失
        this.setPersistenceRequired();

        if (targetState == STATE_POSSESSED_ATTACK) {
            this.detachGraceTicks = 20; // 刚脱离身体 1 秒内不会被哥布林攻击
            this.setTarget(null);
            this.getNavigation().stop();
        } else {
            this.detachGraceTicks = 0;
            this.setTarget(null);
        }

        if (victim != null) {
            BodyLogicHandler.syncPostTrainState(victim);
        }
    }

    /**
     * 主动从被控制的身体内部背包 (storedSlots 0..26) 取出最强的近战武器并拿在手上进行攻击。
     */
    private void pullBestWeaponFromPossessedBody() {
        ItemStack body = getPossessedBodyStack();
        if (body.isEmpty()) return;
        BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return;
        List<ItemStack> stored = contents.storedSlots();
        int limit = Math.min(27, stored.size());
        int bestIdx = -1;
        double bestScore = BodyLogicHandler.scoreWeaponStack(this.stolenWeapon);
        for (int i = 0; i < limit; i++) {
            ItemStack st = stored.get(i);
            double sc = BodyLogicHandler.scoreWeaponStack(st);
            if (sc > bestScore) {
                bestScore = sc;
                bestIdx = i;
            }
        }
        if (bestIdx >= 0) {
            List<ItemStack> updatedSlots = new java.util.ArrayList<>(stored.size());
            for (ItemStack s : stored) {
                updatedSlots.add(s.copy());
            }
            ItemStack chosen = updatedSlots.get(bestIdx);
            ItemStack taken = chosen.copyWithCount(1);
            chosen.shrink(1);
            if (chosen.isEmpty()) {
                // 若此前手里已拿着较弱武器，放回身体空位避免丢失
                updatedSlots.set(bestIdx, this.stolenWeapon.isEmpty() ? ItemStack.EMPTY : this.stolenWeapon.copy());
            } else if (!this.stolenWeapon.isEmpty()) {
                for (int i = 0; i < limit; i++) {
                    if (updatedSlots.get(i).isEmpty()) {
                        updatedSlots.set(i, this.stolenWeapon.copy());
                        break;
                    }
                }
            }
            this.stolenWeapon = taken;
            this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            ItemStack updatedBody = body.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withStoredSlots(updatedSlots));
            setPossessedBodyStack(updatedBody);
        }
    }

    private void equipBestWeaponOnControlledPlayer(ServerPlayer player) {
        // 仅切换已有快捷栏格，绝不移动或抢走快捷栏 (0..8) 中的任何物品
        if (BodyLogicHandler.scoreWeaponStack(player.getMainHandItem()) > 0.0) return;
        var inv = player.getInventory();
        int bestHotbar = -1;
        double bestScore = 0.0;
        for (int i = 0; i < 9; i++) {
            double sc = BodyLogicHandler.scoreWeaponStack(inv.getItem(i));
            if (sc > bestScore) {
                bestScore = sc;
                bestHotbar = i;
            }
        }
        if (bestHotbar >= 0) {
            inv.selected = bestHotbar;
            player.inventoryMenu.broadcastChanges();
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

    private void flushDynamicToyStateIntoBodyStack() {
        ItemStack body = getPossessedBodyStack();
        if (body.isEmpty()) return;
        BodyContents bc = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (bc == null) return;
        boolean changed = false;
        BodyContents cur = bc;

        if (this.liveBellChance >= 0 && !cur.nippleSlot().isEmpty() && cur.nippleSlot().getItem() instanceof NippleBellClampsItem) {
            if (NippleBellClampsItem.getCurrentChance(cur.nippleSlot()) != this.liveBellChance) {
                ItemStack copy = cur.nippleSlot().copy();
                NippleBellClampsItem.setCurrentChance(copy, this.liveBellChance);
                cur = cur.withNippleSlot(copy);
                changed = true;
            }
        }
        if (!cur.chastitySlot().isEmpty() && cur.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) {
            ChastityLockData ld = ChastityLockItem.getData(cur.chastitySlot());
            if (ld.storedClimaxTicks() != this.storedClimaxTicks) {
                ItemStack copy = cur.chastitySlot().copy();
                ChastityLockItem.setData(copy, ld.withStoredTicks(this.storedClimaxTicks));
                cur = cur.withChastitySlot(copy);
                changed = true;
            }
        }
        if (this.level() instanceof ServerLevel srvLevel) {
            long now = srvLevel.getGameTime();
            long savedWeakUntil = this.postTrainWeakTicks > 0 ? now + this.postTrainWeakTicks : 0L;
            long savedAfterglowUntil = this.postTrainAfterglowTicks > 0 ? now + this.postTrainAfterglowTicks : 0L;
            boolean purelySustained = this.charmClimaxActive || this.eggClimaxSustained;
            long savedClimaxUntil = (!purelySustained && this.climaxDurationTicks > 1) ? now + this.climaxDurationTicks : 0L;
            int savedClimaxAmp = savedClimaxUntil > 0L ? this.climaxAmp : 0;
            cur = cur.withPostTrainTimers(savedWeakUntil, savedAfterglowUntil)
                    .withBodyEffects(savedClimaxUntil, savedClimaxAmp, cur.slowUntil(), cur.slowAmp());
            changed = true;
        }
        if (changed) {
            ItemStack updated = body.copy();
            updated.set(YsmBodyMod.BODY_CONTENTS.get(), cur);
            setPossessedBodyStack(updated);
        }
    }

    @Nullable
    private static RemoteEggData getActiveToyData(@Nullable BodyContents contents) {
        if (contents == null) return null;
        RemoteEggData specialData = null;
        ItemStack special = contents.specialSlot();
        if (!special.isEmpty()) {
            if (special.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                specialData = new RemoteEggData("", true, false, 2, false);
            } else if (special.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || special.is(YsmBodyMod.VIBRATING_DILDO.get())) {
                RemoteEggData d = special.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                if (d != null && d.enabled()) {
                    specialData = d;
                }
            }
        }
        RemoteEggData nippleData = null;
        ItemStack nipple = contents.nippleSlot();
        if (!nipple.isEmpty() && nipple.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
            RemoteEggData d = nipple.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (d != null && d.enabled()) {
                nippleData = d;
            }
        }
        if (specialData == null) return nippleData;
        if (nippleData == null) return specialData;
        if (nippleData.aphrodisiac() && !specialData.aphrodisiac()) return nippleData;
        if (specialData.aphrodisiac() && !nippleData.aphrodisiac()) return specialData;
        return nippleData.clampedGear() > specialData.clampedGear() ? nippleData : specialData;
    }

    private static int getEquippedCharmLevel(@Nullable BodyContents contents) {
        if (contents == null) return 0;
        if (!contents.charmSlot().isEmpty() && contents.charmSlot().getItem() instanceof AphrodisiacCharmItem charm) {
            return charm.getClimaxLevel();
        }
        if (!contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof AphrodisiacCharmItem charm) {
            return charm.getClimaxLevel();
        }
        return 0;
    }

    private static boolean hasClimaxClarityCharm(@Nullable BodyContents contents) {
        if (contents == null) return false;
        return (!contents.charmSlot().isEmpty() && contents.charmSlot().getItem() instanceof ClarityCharmItem)
                || (!contents.specialSlot().isEmpty() && contents.specialSlot().getItem() instanceof ClarityCharmItem);
    }

    public void onRemoteToyUpdated(RemoteEggData updatedData) {
        BodyContents bc = getCurrentControlledBodyContents(null);
        RemoteEggData active = getActiveToyData(bc);
        if (!updatedData.enabled() && active == null) {
            this.eggClimaxCooldownTicks = -1;
            if (this.eggClimaxSustained) {
                this.eggClimaxSustained = false;
                if (getEquippedCharmLevel(bc) == 0) {
                    this.climaxDurationTicks = 0;
                    this.climaxAmp = 0;
                    setClimaxLevel(0);
                    updateClimaxAttributeModifiers(0);
                }
            }
        } else if (updatedData.enabled() && updatedData.aphrodisiac() && this.level() instanceof ServerLevel srvLevel) {
            this.eggClimaxSustained = true;
            triggerPossessedClimax(srvLevel, 400, 1, true, "远程玩具的催情模式");
        }
    }

    private void applyAmbientMobBuff(Holder<MobEffect> effect, int amp) {
        MobEffectInstance cur = this.getEffect(effect);
        if (cur == null || cur.getAmplifier() < amp || (cur.getAmplifier() == amp && cur.getDuration() <= 10)) {
            this.addEffect(new MobEffectInstance(effect, 40, amp, true, false, false));
        }
    }

    private void tryTriggerChestplateClimax(ServerLevel srvLevel, float chance, String reason) {
        if (!HollowBodyEntity.isBrainwashChestplate(this.getItemBySlot(EquipmentSlot.CHEST))) return;
        if (this.postClimaxImmunityTicks > 0) return;
        if (this.climaxDurationTicks > 0 && this.climaxAmp >= 1) return;
        if (this.random.nextFloat() < chance) {
            if (this.climaxDurationTicks <= 0) {
                triggerPossessedClimax(srvLevel, 240, 0, true, reason);
            } else {
                triggerPossessedClimax(srvLevel, Math.max(1, this.climaxDurationTicks), 1, true, reason);
            }
        }
    }

    private boolean isWearingChestOrLegArmor() {
        return !this.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !this.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
    }

    private void addPossessedLewdArousal(ServerLevel srvLevel, int lewdLv, int amount) {
        if (lewdLv < 19 || !isWearingChestOrLegArmor()) return;
        if (this.postClimaxImmunityTicks > 0 || this.climaxDurationTicks > 0) return;
        int next = Math.min(100, this.lewdArousal + amount);
        if (next >= 100) {
            this.lewdArousal = 0;
            triggerPossessedClimax(srvLevel, 200, 0, true, "穿戴护甲激烈运动导致发情");
        } else {
            this.lewdArousal = next;
        }
    }

    private void triggerPossessedClimax(ServerLevel srvLevel, int rawDuration, int rawAmp, boolean respectChastity, String reason) {
        if (rawDuration <= 0) return;
        BodyContents bc = getCurrentControlledBodyContents(null);
        int lewdLv = bc != null ? bc.lewdnessLevel() : 0;

        int finalAmp = rawAmp;
        if (finalAmp == 0 && (lewdLv >= 17 || HollowBodyEntity.isBrainwashLeggings(this.getItemBySlot(EquipmentSlot.LEGS)))) {
            finalAmp = 1;
        }
        int finalDur = rawDuration;

        // 粉色贞操带拦截/储存逻辑（与正常玩家一致）
        if (respectChastity && bc != null && !bc.chastitySlot().isEmpty() && bc.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get())) {
            int maxStored = lewdLv >= 23 ? ChastityLockData.MAX_STORED_TICKS_ENHANCED : ChastityLockData.MAX_STORED_TICKS;
            if (finalAmp <= 0) {
                int newStored = this.storedClimaxTicks + finalDur;
                if (newStored > maxStored) {
                    this.storedClimaxTicks = 0;
                    finalDur = 300;
                    finalAmp = 1;
                } else {
                    this.storedClimaxTicks = newStored;
                    return;
                }
            } else {
                int half = Math.max(1, finalDur / 2);
                int newStored = this.storedClimaxTicks + Math.max(1, finalDur - half);
                if (newStored > maxStored) {
                    this.storedClimaxTicks = 0;
                    finalDur = 300;
                    finalAmp = 1;
                } else {
                    this.storedClimaxTicks = newStored;
                    finalDur = half;
                    finalAmp = 0;
                }
            }
        }

        int prevLevel = this.climaxDurationTicks > 0 ? (this.climaxAmp >= 1 ? 2 : 1) : 0;
        this.climaxDurationTicks = Math.max(this.climaxDurationTicks, finalDur);
        this.climaxAmp = Math.max(this.climaxAmp, finalAmp);
        int newLevel = this.climaxAmp >= 1 ? 2 : 1;
        setClimaxLevel(newLevel);
        setForcedCrouching(!hasClimaxClarityCharm(bc));
        updateClimaxAttributeModifiers(newLevel);
        if (newLevel >= 2) {
            this.getNavigation().stop();
        }

        if (prevLevel == 0 || newLevel > prevLevel) {
            srvLevel.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.5, this.getZ(),
                    newLevel >= 2 ? 8 : 4, 0.42, 0.32, 0.42, 0.04);
        }
    }

    /**
     * 淫乱度决定哥布林操控玩家身体时的高潮冷却间隔：
     * 身体越淫乱越容易高潮（时间从 1 分钟 60s=1200t 到 2 分钟 120s=2400t 不等）。
     */
    public int rollNextClimaxIntervalTicks(int lewdLv, @Nullable BodyContents contents) {
        float frac = Mth.clamp(lewdLv / (float) BodyContents.MAX_LEWDNESS_LEVEL, 0.0F, 1.0F);
        float baseTicks = Mth.lerp(frac, 2400.0F, 1200.0F);
        if (contents != null && !contents.charmSlot().isEmpty()
                && contents.charmSlot().getItem() instanceof AphrodisiacCharmItem) {
            baseTicks *= 0.80F;
        }
        float jitter = 0.92F + this.random.nextFloat() * 0.16F;
        return Mth.clamp(Math.round(baseTicks * jitter), 1200, 2400);
    }

    /**
     * 淫乱度决定高潮持续时间（对齐在身体里的玩家：5秒=100t 到 15秒=300t）：
     * 低淫乱度 ~5 秒（高潮 I），随淫乱度提升至 ~15 秒（Lv.17+ 升级为高潮 II）。
     */
    public int rollClimaxDurationTicks(int lewdLv) {
        float frac = Mth.clamp(lewdLv / (float) BodyContents.MAX_LEWDNESS_LEVEL, 0.0F, 1.0F);
        float baseTicks = Mth.lerp(frac, 100.0F, 300.0F);
        float jitter = 0.92F + this.random.nextFloat() * 0.16F;
        return Mth.clamp(Math.round(baseTicks * jitter), 100, 300);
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

    private void tickPossessedBodyToysAndClimax(ServerLevel srvLevel) {
        BodyContents bc = getCurrentControlledBodyContents(null);
        int lewdLv = bc != null ? bc.lewdnessLevel() : 0;
        RemoteEggData activeEgg = getActiveToyData(bc);
        int charmLevel = getEquippedCharmLevel(bc);
        boolean hasClarity = hasClimaxClarityCharm(bc);

        // 吸收外部施加在哥布林身上的催情药水 / 催情之箭高潮效果（与在身体里的玩家一致）
        MobEffectInstance externalClimax = this.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (externalClimax != null) {
            int extDur = externalClimax.getDuration();
            int extAmp = externalClimax.getAmplifier();
            this.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            if (this.postClimaxImmunityTicks <= 0) {
                triggerPossessedClimax(srvLevel, extDur, extAmp, true, "催情药水");
            }
        }

        // 水平位移与跳跃检测（用于乳夹铃铛、高跟鞋、洗脑员战斗服与 Lv.19 发情累计）
        double moveDist = 0.0;
        if (!Double.isNaN(this.prevMoveX) && !Double.isNaN(this.prevMoveZ)) {
            double dx = this.getX() - this.prevMoveX;
            double dz = this.getZ() - this.prevMoveZ;
            moveDist = Math.sqrt(dx * dx + dz * dz);
            if (moveDist > 1.5) moveDist = 0.0;
        }
        this.lastHorizMoveDist = moveDist;
        this.prevMoveX = this.getX();
        this.prevMoveZ = this.getZ();

        boolean nowOnGround = this.onGround();
        boolean jumpedThisTick = this.prevOnGround && !nowOnGround && this.getDeltaMovement().y > 0.12;
        boolean landedThisTick = !this.prevOnGround && nowOnGround;
        this.prevOnGround = nowOnGround;

        // 0. 继承自洗脑舱的调教后虚弱期 & 余韵期（与玩家一致）
        if (this.postTrainWeakTicks > 0) {
            this.postTrainWeakTicks--;
            MobEffectInstance slow = this.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getDuration() <= 10) {
                this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false, false));
            }
        }
        if (this.postTrainAfterglowTicks > 0) {
            this.postTrainAfterglowTicks--;
            if (moveDist > 0.04 && this.tickCount % 12 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        this.getX(), this.getY() + 0.4, this.getZ(), 1, 0.25, 0.15, 0.25, 0.02);
            }
            if (this.tickCount % 22 == 0) {
                double cy = this.getY() + (isForcedCrouching() ? 0.56 : 0.72);
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        this.getX(), cy, this.getZ(), 1, 0.06, 0.01, 0.06, 0.0);
                if (this.tickCount % 44 == 0) {
                    srvLevel.playSound(null, this.getX(), cy, this.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.35F, 1.05F);
                }
            }
        }

        // 洗脑员高跟鞋（缓慢 II / 体内有跳蛋且 <Lv.8 时缓慢 III + 脚步声）
        boolean wearingHeels = HollowBodyEntity.isBrainwashBoots(this.getItemBySlot(EquipmentSlot.FEET));
        if (wearingHeels) {
            int heelsSlowAmp = (activeEgg != null && lewdLv < 8) ? 2 : 1;
            MobEffectInstance slow = this.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getAmplifier() < heelsSlowAmp || slow.getDuration() <= 10) {
                this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, heelsSlowAmp, true, false, false));
            }
            if (nowOnGround && moveDist > 0.005) {
                this.heelsDistAcc += moveDist;
                double stepThreshold = moveDist > 0.14 ? 1.05 : 1.55;
                if (this.heelsDistAcc >= stepThreshold) {
                    this.heelsDistAcc = this.heelsDistAcc % stepThreshold;
                    this.heelsLeftFoot = !this.heelsLeftFoot;
                    srvLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                            YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.50F, this.heelsLeftFoot ? 0.96F : 1.02F);
                }
            } else if (jumpedThisTick) {
                srvLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.42F, 1.05F);
            } else if (landedThisTick) {
                srvLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.56F, 0.92F);
            }
        }

        // 1. 高潮不应期倒计时（默认 10s，Lv.5+ 减半为 5s）
        if (this.postClimaxImmunityTicks > 0) {
            this.postClimaxImmunityTicks--;
            if (this.climaxDurationTicks > 0) {
                this.climaxDurationTicks = 0;
                this.climaxAmp = 0;
                setClimaxLevel(0);
            }
        } else if (this.postClimaxImmunityTicks == -1 && this.climaxDurationTicks <= 0) {
            this.postClimaxImmunityTicks = (lewdLv >= 5) ? 100 : 200;
        }
        boolean inPostClimaxCooldown = this.postClimaxImmunityTicks > 0;

        // 2. 催情符 / 强制催情符：持续触发高潮（与正常玩家一致）
        if (charmLevel > 0 && !inPostClimaxCooldown) {
            this.charmClimaxActive = true;
            if (this.climaxDurationTicks <= 40) {
                int targetAmp = charmLevel - 1;
                boolean isForced = bc != null && ((bc.charmSlot().getItem() instanceof AphrodisiacCharmItem ac && ac.isForced())
                        || (bc.specialSlot().getItem() instanceof AphrodisiacCharmItem ac2 && ac2.isForced()));
                triggerPossessedClimax(srvLevel, 400, targetAmp, true, isForced ? "强制催情符" : "催情符");
            }
        } else if (this.charmClimaxActive) {
            this.charmClimaxActive = false;
            if (this.climaxDurationTicks > 0 && !this.eggClimaxSustained) {
                this.climaxDurationTicks = 0;
                this.climaxAmp = 0;
                setClimaxLevel(0);
            }
        }

        // 3. 远程玩具 3档 / 催情模式 持续维持高潮
        if (activeEgg != null && activeEgg.aphrodisiac() && this.climaxDurationTicks > 0) {
            this.eggClimaxSustained = true;
            if (this.climaxDurationTicks <= 40) {
                this.climaxDurationTicks = 400;
                this.climaxAmp = 1;
                setClimaxLevel(2);
            }
        } else if (activeEgg != null && activeEgg.clampedGear() == 3 && this.climaxDurationTicks > 0) {
            this.eggClimaxSustained = true;
            if (this.climaxDurationTicks <= 40) {
                this.climaxDurationTicks = 400;
            }
        } else if (this.eggClimaxSustained) {
            this.eggClimaxSustained = false;
            if (this.climaxDurationTicks > 0 && charmLevel == 0) {
                this.climaxDurationTicks = 0;
                this.climaxAmp = 0;
                setClimaxLevel(0);
            }
        }

        // 洗脑员战斗服：走路 4%/s、快跑 8%/s、跳跃 15% 触发 12s 高潮 I；高潮 I 期间再次触发升级高潮 II
        if (HollowBodyEntity.isBrainwashChestplate(this.getItemBySlot(EquipmentSlot.CHEST))) {
            this.chestMoveAcc += moveDist;
            if (this.tickCount % 20 == 0) {
                double acc = this.chestMoveAcc;
                this.chestMoveAcc = 0.0;
                if (acc > 0.12) {
                    boolean fast = acc > 2.4;
                    tryTriggerChestplateClimax(srvLevel, fast ? 0.08F : 0.04F, fast ? "穿着洗脑员战斗服奔跑" : "穿着洗脑员战斗服走动");
                }
            }
            if (jumpedThisTick) {
                tryTriggerChestplateClimax(srvLevel, 0.15F, "穿着洗脑员战斗服跳跃");
            }
        }

        // Lv.19: 穿戴胸甲或裤子激烈运动累计发情高潮
        if (lewdLv >= 19) {
            if (jumpedThisTick) {
                addPossessedLewdArousal(srvLevel, lewdLv, 12);
            }
            if (this.tickCount % 20 == 0) {
                if (isWearingChestOrLegArmor() && moveDist > 0.08 && this.climaxDurationTicks <= 0) {
                    addPossessedLewdArousal(srvLevel, lewdLv, 6);
                } else if (this.lewdArousal > 0 && this.climaxDurationTicks <= 0) {
                    this.lewdArousal = Math.max(0, this.lewdArousal - 3);
                }
            }
        } else {
            this.lewdArousal = 0;
        }

        // 4. 乳夹铃铛 / 震动乳夹铃铛：奔跑与跳跃触发铃铛声与跳跃高潮判定
        if (bc != null && !bc.nippleSlot().isEmpty() && bc.nippleSlot().getItem() instanceof NippleBellClampsItem) {
            if (nowOnGround && moveDist > 0.10) {
                this.bellDistAcc += moveDist;
                if (this.bellDistAcc >= 3.6) {
                    this.bellDistAcc = this.bellDistAcc % 3.6;
                    playGoblinNippleBellSound(srvLevel, 0.80F);
                }
            }
            if (jumpedThisTick) {
                playGoblinNippleBellSound(srvLevel, 1.0F);
                if (this.climaxDurationTicks <= 0 && !inPostClimaxCooldown) {
                    int curBell = this.liveBellChance >= 0
                            ? this.liveBellChance
                            : NippleBellClampsItem.getCurrentChance(bc.nippleSlot());
                    curBell = Math.max(NippleBellClampsItem.INITIAL_CHANCE, Math.min(NippleBellClampsItem.MAX_CHANCE, curBell));
                    if (srvLevel.random.nextInt(100) < curBell) {
                        this.liveBellChance = NippleBellClampsItem.INITIAL_CHANCE;
                        String reason = bc.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())
                                ? "胸前的震动乳夹铃铛" : "胸前的乳夹铃铛";
                        int dur = 240 + BodyLogicHandler.getToyClimaxBonusTicks(lewdLv);
                        triggerPossessedClimax(srvLevel, dur, 0, true, reason);
                    } else {
                        this.liveBellChance = Math.min(NippleBellClampsItem.MAX_CHANCE, curBell + 2);
                    }
                }
            }
        }

        // 5. 激活的跳蛋 / 远程跳蛋 / 震动假阴茎 / 震动乳夹铃铛：缓慢、嗡鸣、滴水与定时高潮
        double crotchY = this.getY() + (isForcedCrouching() ? 0.56 : 0.72);
        if (activeEgg != null) {
            int gear = activeEgg.clampedGear();
            if (lewdLv < 8) {
                int slowAmp = Math.max(gear - 1, wearingHeels ? 2 : 0);
                MobEffectInstance slow = this.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow == null || slow.getAmplifier() != slowAmp || slow.getDuration() <= 10) {
                    if (slow != null && slow.getAmplifier() != slowAmp) {
                        this.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    }
                    this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, false));
                }
            }

            if (this.tickCount % 14 == 0) {
                float wearerVol = BodyLogicHandler.getWearerBuzzVolume(gear);
                double maxHearDist = 6.5;
                long seed = srvLevel.random.nextLong();
                for (ServerPlayer listener : srvLevel.players()) {
                    double dist = listener.distanceTo(this);
                    if (dist <= maxHearDist) {
                        float proximity = Math.max(0.18F, 1.0F - (float) (dist / maxHearDist));
                        float base3dVol = switch (gear) {
                            case 1 -> 0.16F;
                            case 3 -> 0.42F;
                            default -> 0.28F;
                        };
                        float nearbyVol = Math.min(wearerVol * 0.95F, Math.max(base3dVol * proximity, wearerVol * 0.55F * proximity));
                        listener.connection.send(new ClientboundSoundPacket(
                                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BEE_LOOP),
                                SoundSource.PLAYERS,
                                this.getX(), crotchY, this.getZ(),
                                nearbyVol, 0.45F, seed
                        ));
                    }
                }
            }

            if (this.climaxDurationTicks <= 0) {
                int dripParticleInterval = (gear == 1) ? 16 : (gear == 3 ? 5 : 10);
                int dripSoundInterval = (gear == 1) ? 42 : (gear == 3 ? 16 : 28);
                float dripSoundVol = (gear == 1) ? 0.24F : (gear == 3 ? 0.45F : 0.32F);
                if (this.tickCount % dripParticleInterval == 0) {
                    srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                            this.getX(), crotchY, this.getZ(), 1, 0.05, 0.01, 0.05, 0.0);
                }
                if (this.tickCount % dripSoundInterval == 0) {
                    srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS,
                            dripSoundVol, 1.05F + srvLevel.random.nextFloat() * 0.2F);
                }
            }

            if (!inPostClimaxCooldown && this.climaxDurationTicks <= 0) {
                int baseMaxCd = (gear == 1) ? 6000 : (gear == 3 ? 600 : 3600);
                int maxCd = lewdLv >= 1 ? (int) (baseMaxCd * 0.90F) : baseMaxCd;
                if (this.eggClimaxCooldownTicks < 0 || this.eggClimaxCooldownTicks > maxCd) {
                    this.eggClimaxCooldownTicks = BodyLogicHandler.getRandomCooldownForGear(srvLevel, gear, lewdLv);
                } else if (this.eggClimaxCooldownTicks == 0) {
                    int amp = activeEgg.aphrodisiac() ? 1 : 0;
                    boolean sustained = activeEgg.aphrodisiac() || gear == 3;
                    int dur = sustained ? 400 : (200 + BodyLogicHandler.getToyClimaxBonusTicks(lewdLv));
                    this.eggClimaxSustained = sustained;
                    String toyReason = "体内的跳蛋";
                    if (bc != null) {
                        if (bc.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get())) {
                            toyReason = "体内的震动假阴茎";
                        } else if (bc.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                            toyReason = "体内的远程跳蛋";
                        } else if (!bc.nippleSlot().isEmpty() && bc.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())
                                && bc.specialSlot().isEmpty()) {
                            toyReason = "胸前的震动乳夹铃铛";
                        }
                    }
                    triggerPossessedClimax(srvLevel, dur, amp, true, toyReason);
                    this.eggClimaxCooldownTicks = BodyLogicHandler.getRandomCooldownForGear(srvLevel, gear, lewdLv);
                } else {
                    this.eggClimaxCooldownTicks--;
                }
            }
        } else {
            this.eggClimaxCooldownTicks = -1;
        }

        // 6. Lv.6 玩具增益（力量/速度）与被动淫乱度表现（Lv.2滴水、Lv.3啾啾声、Lv.11粉色荧光、Lv.14未塞玩具虚弱 I）
        if (bc != null && lewdLv >= 6) {
            ItemStack spSlot = bc.specialSlot();
            if (!spSlot.isEmpty()) {
                if (spSlot.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                    applyAmbientMobBuff(MobEffects.DAMAGE_BOOST, 1);
                } else if (spSlot.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                    RemoteEggData d = spSlot.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                    if (d != null && d.enabled()) applyAmbientMobBuff(MobEffects.DAMAGE_BOOST, d.clampedGear() - 1);
                } else if (spSlot.is(YsmBodyMod.VIBRATING_DILDO.get())) {
                    RemoteEggData d = spSlot.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                    if (d != null && d.enabled()) applyAmbientMobBuff(MobEffects.MOVEMENT_SPEED, d.clampedGear() - 1);
                }
            }
        }
        if (lewdLv >= 14 && activeEgg == null) {
            MobEffectInstance w = this.getEffect(MobEffects.WEAKNESS);
            if (w == null || w.getDuration() <= 10) {
                this.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, false));
            }
        }
        if (lewdLv >= 2 && activeEgg == null && this.climaxDurationTicks <= 0) {
            if (this.tickCount % 32 == 0) {
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        this.getX(), crotchY, this.getZ(), 1, 0.05, 0.01, 0.05, 0.0);
            }
            if (this.tickCount % 64 == 0) {
                srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.26F, 1.08F);
            }
        }
        if (lewdLv >= 3 && nowOnGround && moveDist > 0.06 && srvLevel.random.nextInt(28) == 0) {
            srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                    SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.38F, 1.55F + srvLevel.random.nextFloat() * 0.25F);
            srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                    SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.25F, 1.30F);
        }
        if (lewdLv >= 11 && this.tickCount % 6 == 0) {
            srvLevel.sendParticles(PINK_CROTCH_GLOW, this.getX(), crotchY, this.getZ(), 2, 0.09, 0.05, 0.09, 0.0);
        }

        // 7. 高潮状态处理（完全区分高潮 I 与高潮 II，与在身体里的玩家一致）
        if (this.climaxDurationTicks > 0) {
            this.postClimaxImmunityTicks = -1;
            this.climaxDurationTicks--;
            int curLv = this.climaxAmp >= 1 ? 2 : 1;
            if (getClimaxLevel() != curLv) setClimaxLevel(curLv);
            setForcedCrouching(!hasClarity || this.postTrainWeakTicks > 0);
            updateClimaxAttributeModifiers(curLv);

            boolean isLevel2 = curLv >= 2;
            if (isLevel2) {
                // 高潮 II：完全无法移动和攻击
                this.getNavigation().stop();
                Vec3 v = this.getDeltaMovement();
                if (v.x != 0.0 || v.z != 0.0) {
                    this.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
                    this.hurtMarked = true;
                }
            }

            // 粒子与潮吹滴水声（严格对齐玩家的高潮 I / 高潮 II 强度）
            int dropCount = isLevel2 ? 4 : 2;
            int dripSoundInterval = isLevel2 ? 2 : 3;
            float dripSoundVol = isLevel2 ? 1.0F : 0.75F;
            if (this.tickCount % 2 == 0) {
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        this.getX(), crotchY, this.getZ(), dropCount, 0.16, 0.02, 0.16, 0.0);
            }
            if (this.tickCount % dripSoundInterval == 0) {
                srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS,
                        dripSoundVol, (isLevel2 ? 1.00F : 0.95F) + srvLevel.random.nextFloat() * 0.28F);
            }
            if (isLevel2 && this.tickCount % 3 == 1) {
                srvLevel.playSound(null, this.getX(), crotchY, this.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS,
                        0.85F, 1.08F + srvLevel.random.nextFloat() * 0.30F);
            }
            if (isLevel2 && this.tickCount % 3 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        this.getX(), this.getY() + 1.85, this.getZ(), 2, 0.42, 0.25, 0.42, 0.03);
            } else if (!isLevel2 && this.tickCount % 5 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        this.getX(), this.getY() + 1.85, this.getZ(), 1, 0.28, 0.18, 0.28, 0.02);
            }

            if (this.climaxDurationTicks == 0) {
                this.climaxAmp = 0;
                setClimaxLevel(0);
                setForcedCrouching(this.postTrainWeakTicks > 0);
                updateClimaxAttributeModifiers(0);
                this.climaxCountdownTicks = lewdLv > 0 ? rollNextClimaxIntervalTicks(lewdLv, bc) : -1;
            }
            return;
        }

        if (getClimaxLevel() != 0) {
            setClimaxLevel(0);
        }
        setForcedCrouching(this.postTrainWeakTicks > 0);
        updateClimaxAttributeModifiers(0);

        // 身体有淫乱度（Lv.1+）时，哥布林操控期间会按身体敏感度周期触发 5~15 秒高潮 I/II
        if (lewdLv > 0 && !inPostClimaxCooldown) {
            if (this.climaxCountdownTicks < 0) {
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            } else if (this.climaxCountdownTicks == 0) {
                int dur = rollClimaxDurationTicks(lewdLv);
                triggerPossessedClimax(srvLevel, dur, lewdLv >= 17 ? 1 : 0, true, "身体极度敏感");
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            } else {
                this.climaxCountdownTicks--;
            }
        }
    }

    private void playGoblinNippleBellSound(ServerLevel level, float volScale) {
        double chestY = this.getY() + 1.12;
        float pitch = 0.93F + level.random.nextFloat() * 0.15F;
        level.playSound(null, this.getX(), chestY, this.getZ(),
                YsmBodyMod.NIPPLE_BELL_SOUND.get(), SoundSource.PLAYERS, 0.65F * volScale, pitch);
    }

    private void tickClimaxBehaviorOnHostPlayer(ServerLevel srvLevel, ServerPlayer hostPlayer) {
        int lewdLv = getCurrentControlledBodyLewdness(hostPlayer);
        BodyContents bc = getCurrentControlledBodyContents(hostPlayer);

        // 同步宿主玩家的真实高潮等级（高潮 I / 高潮 II）
        MobEffectInstance hostClimax = hostPlayer.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (hostClimax != null) {
            int lv = hostClimax.getAmplifier() >= 1 ? 2 : 1;
            if (this.climaxDurationTicks < hostClimax.getDuration()) {
                this.climaxDurationTicks = hostClimax.getDuration();
            }
            this.climaxAmp = hostClimax.getAmplifier();
            if (getClimaxLevel() != lv) setClimaxLevel(lv);
            return;
        }

        if (this.climaxDurationTicks > 0) {
            this.climaxDurationTicks--;
            int lv = this.climaxAmp >= 1 ? 2 : 1;
            if (getClimaxLevel() != lv) setClimaxLevel(lv);
            if (this.climaxDurationTicks == 0) {
                this.climaxAmp = 0;
                setClimaxLevel(0);
                this.climaxCountdownTicks = lewdLv > 0 ? rollNextClimaxIntervalTicks(lewdLv, bc) : -1;
            }
            return;
        }

        if (getClimaxLevel() != 0) setClimaxLevel(0);
        if (lewdLv > 0) {
            if (this.climaxCountdownTicks < 0) {
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            } else if (this.climaxCountdownTicks == 0) {
                int dur = rollClimaxDurationTicks(lewdLv);
                int amp = lewdLv >= 17 ? 1 : 0;
                this.climaxDurationTicks = dur;
                this.climaxAmp = amp;
                setClimaxLevel(amp >= 1 ? 2 : 1);
                BodyLogicHandler.applyClimaxWithReason(hostPlayer, dur, amp, false, true, true, "哥布林操控这具身体时高潮");
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            } else {
                this.climaxCountdownTicks--;
            }
        }
    }

    @Nullable
    private ServerPlayer findNearestSurvivalPlayer(ServerLevel srvLevel, double maxDist) {
        double bestDistSq = maxDist * maxDist;
        ServerPlayer best = null;
        for (ServerPlayer p : srvLevel.players()) {
            if (!p.isAlive() || p.isCreative() || p.isSpectator()) continue;
            double dSq = p.distanceToSqr(this);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                best = p;
            }
        }
        return best;
    }

    private boolean isPlayerDiscoveredByGoblin(ServerPlayer player) {
        if (!this.hasLineOfSight(player)) return false;
        double dSq = player.distanceToSqr(this);
        if (dSq <= 100.0) return true;
        Vec3 toPlayer = player.position().subtract(this.position());
        double horiz = Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z);
        if (horiz < 1e-4) return true;
        double lookRad = Math.toRadians(this.yHeadRot);
        double lookX = -Math.sin(lookRad);
        double lookZ = Math.cos(lookRad);
        double dot = (toPlayer.x * lookX + toPlayer.z * lookZ) / horiz;
        return dot >= -0.42;
    }

    private void tickFleeAlertState(ServerLevel srvLevel) {
        if (isClimaxLevel2()) return;
        if (this.fleeAlerted) {
            if (this.onGround() && this.lastHorizMoveDist > 0.05 && this.tickCount % 2 == 0) {
                BlockPos belowPos = this.getBlockPosBelowThatAffectsMyMovement();
                BlockState groundState = srvLevel.getBlockState(belowPos);
                if (groundState.isAir()) {
                    groundState = Blocks.COBBLESTONE.defaultBlockState();
                }
                srvLevel.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                        this.getX(), this.getY() + 0.08, this.getZ(),
                        2, 0.16, 0.04, 0.16, 0.05
                );
            }
            ServerPlayer within50 = findNearestSurvivalPlayer(srvLevel, FLEE_STOP_DISTANCE);
            if (within50 == null) {
                this.fleeAlerted = false;
                this.getNavigation().stop();
            }
        } else {
            if (this.tickCount % 5 == 0) {
                for (ServerPlayer p : srvLevel.players()) {
                    if (!p.isAlive() || p.isCreative() || p.isSpectator()) continue;
                    if (p.distanceToSqr(this) <= FLEE_DETECT_DISTANCE * FLEE_DETECT_DISTANCE && isPlayerDiscoveredByGoblin(p)) {
                        this.fleeAlerted = true;
                        Vec3 vel = this.getDeltaMovement();
                        this.setDeltaMovement(vel.x, Math.max(vel.y, 0.24), vel.z);
                        this.hurtMarked = true;
                        srvLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                                this.getX(), this.getY() + 1.85, this.getZ(),
                                5, 0.35, 0.2, 0.35, 0.04);
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (isAttachedToHost()) {
                this.noPhysics = true;
                this.setNoGravity(true);
                Entity host = this.level().getEntity(getHostEntityId());
                if (host instanceof LivingEntity livingHost && livingHost.isAlive()) {
                    float yaw = livingHost.yBodyRot;
                    double rad = Math.toRadians(yaw);
                    double tx = livingHost.getX() + Math.sin(rad) * 0.28;
                    double ty = livingHost.getY();
                    double tz = livingHost.getZ() - Math.cos(rad) * 0.28;
                    this.setPosRaw(tx, ty, tz);
                    this.xo = tx;
                    this.yo = ty;
                    this.zo = tz;
                    this.xOld = tx;
                    this.yOld = ty;
                    this.zOld = tz;
                    this.yBodyRot = yaw;
                    this.yBodyRotO = yaw;
                    this.yHeadRot = yaw;
                    this.yHeadRotO = yaw;
                    this.setDeltaMovement(Vec3.ZERO);
                    this.fallDistance = 0.0F;
                }
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel srvLevel)) {
            return;
        }

        if (this.clingCooldownTicks > 0) this.clingCooldownTicks--;
        if (this.detachGraceTicks > 0) this.detachGraceTicks--;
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
                tickPossessedBodyToysAndClimax(srvLevel);
                if (state == STATE_POSSESSED_FLEE) {
                    tickFleeAlertState(srvLevel);
                } else if (this.detachGraceTicks > 0) {
                    if (this.getTarget() instanceof Player tp && victimPlayerUuid != null && victimPlayerUuid.equals(tp.getUUID())) {
                        this.setTarget(null);
                    }
                    this.getNavigation().stop();
                } else if (!isClimaxLevel2()) {
                    LivingEntity curT = this.getTarget();
                    boolean curValid = curT != null && curT.level() == srvLevel && canAttackEntity(curT);
                    if (!curValid) {
                        this.setTarget(null);
                        ServerPlayer fallback = null;
                        if (victimPlayerUuid != null) {
                            ServerPlayer v = srvLevel.getServer().getPlayerList().getPlayer(victimPlayerUuid);
                            if (v != null && v.level() == srvLevel && canAttackEntity(v)) {
                                fallback = v;
                            }
                        }
                        if (fallback == null) {
                            double bestDistSq = 32.0 * 32.0;
                            for (ServerPlayer cand : srvLevel.players()) {
                                if (!canAttackEntity(cand)) continue;
                                double dSq = cand.distanceToSqr(this);
                                if (dSq <= bestDistSq) {
                                    bestDistSq = dSq;
                                    fallback = cand;
                                }
                            }
                        }
                        if (fallback != null) {
                            this.setTarget(fallback);
                        }
                    }
                }
                if (this.tickCount % 40 == 10 && !getPossessedBodyStack().isEmpty()) {
                    WildBodySavedData.get(srvLevel).trackGoblinBody(srvLevel, this);
                }
            }
            default -> {
                if (getClimaxLevel() != 0) setClimaxLevel(0);
                if (isForcedCrouching()) setForcedCrouching(false);
                clearClimaxAttributeModifiers();
                // 避免自由哥布林发呆：主动索敌附近可见且允许攻击的生存玩家（排除未激怒的史莱姆玩家）
                LivingEntity curT = this.getTarget();
                boolean curValid = curT != null && curT.level() == srvLevel && canAttackEntity(curT);
                if (!curValid) {
                    if (curT != null) this.setTarget(null);
                    if (this.tickCount % 5 == 0) {
                        ServerPlayer bestNear = null;
                        double bestDistSq = 28.0 * 28.0;
                        for (ServerPlayer cand : srvLevel.players()) {
                            if (!canAttackEntity(cand)) continue;
                            double dSq = cand.distanceToSqr(this);
                            if (dSq <= bestDistSq && (this.hasLineOfSight(cand) || dSq <= 144.0)) {
                                bestDistSq = dSq;
                                bestNear = cand;
                            }
                        }
                        if (bestNear != null) {
                            this.setTarget(bestNear);
                            curT = bestNear;
                        }
                    }
                }
                // 凑近半血以下玩家时直接抱住，不再先攻击一下再抱
                if (curT instanceof ServerPlayer sp && canDirectlyClingTo(sp)
                        && this.distanceToSqr(sp) <= 4.0 && this.hasLineOfSight(sp)) {
                    startClingingToPlayer(sp);
                }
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
        float yaw = hollow.yBodyRot;
        double rad = Math.toRadians(yaw);
        double bx = Math.sin(rad) * 0.32;
        double bz = -Math.cos(rad) * 0.32;
        this.moveTo(hollow.getX() + bx, hollow.getY(), hollow.getZ() + bz, yaw, 0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        // 共享血条实时对齐
        if (!this.syncingSharedHealth && Math.abs(this.getHealth() - hollow.getHealth()) > 0.01F) {
            float synced = Math.min(this.getHealth(), hollow.getHealth());
            this.setHealth(synced);
            hollow.setHealth(synced);
        }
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
            if (host instanceof ServerPlayer sp) {
                BodyLogicHandler.syncPostTrainState(sp);
                sp.displayClientMessage(Component.empty(), true);
            }
            return;
        }
        if (getHostEntityId() != player.getId()) {
            setHostEntityId(player.getId());
        }
        followBehindHost(player);

        MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() <= 10) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false, true));
        }

        double hostMoveDist = 0.0;
        if (!Double.isNaN(this.hostPrevX) && !Double.isNaN(this.hostPrevZ)) {
            hostMoveDist = Math.hypot(player.getX() - this.hostPrevX, player.getZ() - this.hostPrevZ);
            if (hostMoveDist > 2.0) hostMoveDist = 0.0;
        }
        this.hostPrevX = player.getX();
        this.hostPrevZ = player.getZ();

        if (player.isSprinting() && hostMoveDist > 0.10) {
            // 疾跑期间挣脱进度略微放缓上涨
            this.shakeProgress = Math.min(100.0F, this.shakeProgress + 0.55F);
        } else if (hostMoveDist > 0.03) {
            // 未疾跑仅慢走时较快下降
            this.shakeProgress = Math.max(0.0F, this.shakeProgress - 0.65F);
        } else {
            // 停止移动时挣脱进度快速下降
            this.shakeProgress = Math.max(0.0F, this.shakeProgress - 1.35F);
        }

        if (this.shakeProgress >= 100.0F) {
            shakeOffFromPlayer(player);
            return;
        }

        this.clingTicksRemaining--;

        // 显示脱离哥布林的实时挣脱进度条（仅保留挣脱进度，不显示其他提示）
        if (this.tickCount % 2 == 0) {
            int pct = Math.min(99, (int) this.shakeProgress);
            int filled = pct / 10;
            String bar = "§a" + "■".repeat(filled) + "§8" + "■".repeat(10 - filled);
            float sec = Math.max(0.0F, this.clingTicksRemaining / 20.0F);
            player.displayClientMessage(Component.literal(
                    String.format("§e挣脱进度 %s §f%d%% §7(%.1fs)", bar, pct, sec)
            ), true);
        }

        if (this.clingTicksRemaining <= 0) {
            this.setGoblinState(STATE_CONTROLLING_PLAYER);
            this.setPersistenceRequired();
            BodyContents bc = getCurrentControlledBodyContents(player);
            int lewdLv = getCurrentControlledBodyLewdness(player);
            this.climaxCountdownTicks = lewdLv > 0 ? rollNextClimaxIntervalTicks(lewdLv, bc) : -1;
            this.climaxDurationTicks = 0;
            this.climaxAmp = 0;
            this.hostWanderYaw = player.getYRot();
            BodyLogicHandler.syncPostTrainState(player);
            player.displayClientMessage(Component.empty(), true);
            srvLevel.playSound(null, player.blockPosition(),
                    SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.7F, 1.35F);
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
            this.setClimaxLevel(0);
            if (host instanceof ServerPlayer sp) BodyLogicHandler.syncPostTrainState(sp);
            return;
        }
        if (getHostEntityId() != player.getId()) {
            setHostEntityId(player.getId());
        }
        followBehindHost(player);
        tickClimaxBehaviorOnHostPlayer(srvLevel, player);



        if (isClimaxLevel2()) {
            player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
            player.hurtMarked = true;
            return;
        }

        double speedScale = isClimaxing() ? 0.55 : 1.0;

        ServerPlayer nearbyTarget = null;
        double bestDistSq = 144.0;
        for (ServerPlayer other : srvLevel.players()) {
            if (other != player && canAttackEntity(other)) {
                double dSq = other.distanceToSqr(player);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearbyTarget = other;
                }
            }
        }

        if (nearbyTarget != null) {
            equipBestWeaponOnControlledPlayer(player);
            Vec3 diff = nearbyTarget.position().subtract(player.position());
            double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
            float targetYaw = (float) (Math.toDegrees(Math.atan2(-diff.x, diff.z)));
            player.setYRot(targetYaw);
            player.setYHeadRot(targetYaw);
            player.yBodyRot = targetYaw;
            if (horiz > 1.8) {
                double spd = 0.24 * speedScale;
                player.setDeltaMovement((diff.x / horiz) * spd, player.getDeltaMovement().y, (diff.z / horiz) * spd);
                player.hurtMarked = true;
            }
            if (bestDistSq <= 6.25 && this.hostControlAttackCooldown <= 0) {
                this.hostControlAttackCooldown = 24;
                player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                player.attack(nearbyTarget);
            }
        } else {
            if (this.tickCount % 50 == 0) {
                this.hostWanderYaw = (this.hostWanderYaw + (this.random.nextFloat() - 0.5F) * 140.0F) % 360.0F;
            }
            double rad = Math.toRadians(this.hostWanderYaw);
            double fx = -Math.sin(rad) * 0.14 * speedScale;
            double fz = Math.cos(rad) * 0.14 * speedScale;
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

    private boolean canDirectlyClingTo(@Nullable ServerPlayer sp) {
        return getGoblinState() == STATE_FREE
                && this.clingCooldownTicks <= 0
                && this.stunTicks <= 0
                && !isClimaxing()
                && sp != null
                && sp.isAlive()
                && !sp.isCreative()
                && !sp.isSpectator()
                && sp.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                && !BodyLogicHandler.isInTrainingPod(sp)
                && !BodyLogicHandler.isHollowAbsorbClimaxSafe(sp)
                && sp.getHealth() <= sp.getMaxHealth() * 0.5F
                && BodyLogicHandler.findGoblinOnPlayer(sp) == null;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isClimaxLevel2() || isAttachedToHost() || getGoblinState() == STATE_POSSESSED_FLEE) {
            return false;
        }
        if (target instanceof LivingEntity le && !canAttackEntity(le)) {
            return false;
        }
        // 若目标已处于半血以下且可抱背，直接抱住而不先攻击一次
        if (!this.level().isClientSide && target instanceof ServerPlayer sp && canDirectlyClingTo(sp)) {
            startClingingToPlayer(sp);
            return false;
        }
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            if (isPossessingBodyEntity()) {
                tryTriggerChestplateClimax(srvLevel, 0.10F, "穿着洗脑员战斗服攻击");
                addPossessedLewdArousal(srvLevel, getCurrentControlledBodyLewdness(null), 10);
            }
            if (target instanceof ServerPlayer sp && canDirectlyClingTo(sp)) {
                startClingingToPlayer(sp);
            }
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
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
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            LivingEntity attacker = (source.getEntity() instanceof LivingEntity le && le.isAlive()) ? le : null;
            // 若史莱姆玩家攻击了哥布林，记录激怒状态以允许反击
            if (attacker instanceof Player attackerPlayer && !attackerPlayer.isCreative() && !attackerPlayer.isSpectator()
                    && !attackerPlayer.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
                this.provokedSlimePlayers.add(attackerPlayer.getUUID());
            }
            // 与被抱着的空体怪共享血条
            if (!this.syncingSharedHealth && getGoblinState() == STATE_RIDING_HOLLOW) {
                Entity host = resolveHostEntity(srvLevel);
                if (host instanceof HollowBodyEntity hollow && hollow.isAlive()) {
                    if (attacker instanceof Player ap && !ap.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
                        hollow.markSlimeProvoked(ap.getUUID());
                    }
                    this.syncingSharedHealth = true;
                    try {
                        hollow.syncSharedHealthFromGoblin(this.getHealth(), source);
                    } finally {
                        this.syncingSharedHealth = false;
                    }
                }
            }
            if (this.isAlive() && attacker != null) {
                if (getGoblinState() == STATE_POSSESSED_FLEE) {
                    // 逃跑中的哥布林被攻击一次后，立刻停止逃跑并操控身体反击
                    this.fleeAlerted = false;
                    this.detachGraceTicks = 0;
                    this.setGoblinState(STATE_POSSESSED_ATTACK);
                    pullBestWeaponFromPossessedBody();
                    this.getNavigation().stop();
                    if (canAttackEntity(attacker)) {
                        this.setTarget(attacker);
                    }
                } else if (getGoblinState() == STATE_FREE || getGoblinState() == STATE_POSSESSED_ATTACK) {
                    if (canAttackEntity(attacker)) {
                        this.setTarget(attacker);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            boolean wasOnBody = isPossessingBodyEntity() || isAttachedToHost();
            float knockYaw = this.yBodyRot;

            WildBodySavedData.get(srvLevel).removeEntity(this.getUUID());
            flushDynamicToyStateIntoBodyStack();

            if (getGoblinState() == STATE_CLINGING_PLAYER || getGoblinState() == STATE_CONTROLLING_PLAYER) {
                Entity host = resolveHostEntity(srvLevel);
                if (host instanceof LivingEntity lh) {
                    knockYaw = lh.yBodyRot;
                }
                this.hostUuid = null;
                this.setHostEntityId(-1);
                if (host instanceof ServerPlayer sp) {
                    BodyLogicHandler.syncPostTrainState(sp);
                }
            }
            if (getGoblinState() == STATE_RIDING_HOLLOW) {
                Entity host = resolveHostEntity(srvLevel);
                if (host instanceof HollowBodyEntity hollow && hollow.isAlive()) {
                    knockYaw = hollow.yBodyRot;
                    if (!this.syncingSharedHealth) {
                        this.syncingSharedHealth = true;
                        try {
                            hollow.syncSharedHealthFromGoblin(0.0F, damageSource);
                        } finally {
                            this.syncingSharedHealth = false;
                        }
                    }
                }
                this.hostUuid = null;
                this.setHostEntityId(-1);
            }

            ItemStack possessed = getPossessedBodyStack();
            if (!possessed.isEmpty()) {
                BodyEntity droppedBody = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), srvLevel);
                droppedBody.moveTo(this.getX(), this.getY(), this.getZ(), this.yBodyRot, 0.0F);
                droppedBody.setBodyStack(possessed.copyWithCount(1));
                if (this.victimPlayerUuid != null) {
                    droppedBody.setOwnerUUID(this.victimPlayerUuid);
                }
                srvLevel.addFreshEntity(droppedBody);
                WildBodySavedData.get(srvLevel).trackBodyEntity(srvLevel, droppedBody);
                setPossessedBodyStack(ItemStack.EMPTY);


            }
            if (!this.stolenWeapon.isEmpty()) {
                ItemEntity dropWep = new ItemEntity(srvLevel, this.getX(), this.getY() + 0.5, this.getZ(), this.stolenWeapon.copy());
                dropWep.setDefaultPickUpDelay();
                srvLevel.addFreshEntity(dropWep);
                this.stolenWeapon = ItemStack.EMPTY;
            }

            // 切回纯哥布林形态并清空穿戴的玩家装备，避免死亡动画渲染成默认皮肤
            this.setGoblinState(STATE_FREE);
            this.setClimaxLevel(0);
            this.setForcedCrouching(false);
            clearClimaxAttributeModifiers();
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
                this.setItemSlot(slot, ItemStack.EMPTY);
            }

            // 在身体上被打死时，将哥布林从背后打落并向后摔倒在地
            if (wasOnBody) {
                double rad = Math.toRadians(knockYaw);
                double backX = Math.sin(rad);
                double backZ = -Math.cos(rad);
                this.setPos(this.getX() + backX * 0.45, this.getY() + 0.12, this.getZ() + backZ * 0.45);
                this.setDeltaMovement(backX * 0.38, 0.28, backZ * 0.38);
                this.hurtMarked = true;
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

    private boolean isProtectingPlayerBody() {
        return !getPossessedBodyStack().isEmpty()
                || getGoblinState() == STATE_CLINGING_PLAYER
                || getGoblinState() == STATE_CONTROLLING_PLAYER;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (isProtectingPlayerBody() || isAttachedToHost()) {
            return false;
        }
        return super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        if (isProtectingPlayerBody()) {
            return false;
        }
        return super.shouldDespawnInPeaceful();
    }

    @Override
    public void checkDespawn() {
        if (isProtectingPlayerBody()) {
            this.noActionTime = 0;
            return;
        }
        super.checkDespawn();
    }

    @Override
    public boolean isPushable() {
        return !isAttachedToHost();
    }

    @Override
    public int getAmbientSoundInterval() {
        // 约每 18 秒低频发出一次短促哥布林咯咯笑
        return 360;
    }

    @Override
    protected float getSoundVolume() {
        return 0.52F;
    }

    @Override
    public float getVoicePitch() {
        return 0.94F + this.random.nextFloat() * 0.14F;
    }

    @Override
    public void playAmbientSound() {
        if (isClimaxing()) return;
        super.playAmbientSound();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return YsmBodyMod.GOBLIN_LAUGH_SOUND.get();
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
        flushDynamicToyStateIntoBodyStack();
        super.addAdditionalSaveData(tag);
        tag.putInt("GoblinState", getGoblinState());
        tag.putInt("ClimaxLevel", getClimaxLevel());
        tag.putBoolean("ForcedCrouch", isForcedCrouching());
        tag.putBoolean("FleeAlerted", fleeAlerted);
        tag.putInt("ClimaxCountdown", climaxCountdownTicks);
        tag.putInt("ClimaxDuration", climaxDurationTicks);
        tag.putInt("ClimaxAmp", climaxAmp);
        tag.putInt("EggClimaxCooldown", eggClimaxCooldownTicks);
        tag.putInt("PostClimaxImmunity", postClimaxImmunityTicks);
        tag.putInt("PostTrainWeakTicks", postTrainWeakTicks);
        tag.putInt("PostTrainAfterglowTicks", postTrainAfterglowTicks);
        tag.putInt("LewdArousal", lewdArousal);
        tag.putBoolean("CharmClimaxActive", charmClimaxActive);
        tag.putBoolean("EggClimaxSustained", eggClimaxSustained);
        tag.putInt("LiveBellChance", liveBellChance);
        tag.putInt("StoredClimaxTicks", storedClimaxTicks);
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
            st = STATE_FREE;
        }
        setGoblinState(st);
        if (tag.contains("ClimaxLevel")) {
            setClimaxLevel(tag.getInt("ClimaxLevel"));
        } else if (tag.getBoolean("Climaxing")) {
            setClimaxLevel(tag.getInt("ClimaxAmp") >= 1 ? 2 : 1);
        }
        setForcedCrouching(tag.getBoolean("ForcedCrouch"));
        this.fleeAlerted = !tag.contains("FleeAlerted") || tag.getBoolean("FleeAlerted");
        this.climaxCountdownTicks = tag.contains("ClimaxCountdown") ? tag.getInt("ClimaxCountdown") : -1;
        this.climaxDurationTicks = tag.getInt("ClimaxDuration");
        this.climaxAmp = tag.getInt("ClimaxAmp");
        this.eggClimaxCooldownTicks = tag.contains("EggClimaxCooldown") ? tag.getInt("EggClimaxCooldown") : -1;
        this.postClimaxImmunityTicks = tag.getInt("PostClimaxImmunity");
        this.postTrainWeakTicks = Math.max(0, tag.getInt("PostTrainWeakTicks"));
        this.postTrainAfterglowTicks = Math.max(0, tag.getInt("PostTrainAfterglowTicks"));
        this.lewdArousal = Math.max(0, Math.min(100, tag.getInt("LewdArousal")));
        this.charmClimaxActive = tag.getBoolean("CharmClimaxActive");
        this.eggClimaxSustained = tag.getBoolean("EggClimaxSustained");
        this.liveBellChance = tag.contains("LiveBellChance") ? tag.getInt("LiveBellChance") : -1;
        this.storedClimaxTicks = Math.max(0, tag.getInt("StoredClimaxTicks"));
        this.clingTicksRemaining = tag.getInt("ClingTicks");
        this.shakeProgress = tag.getFloat("ShakeProgress");
        this.seekBodyTicks = tag.getInt("SeekBodyTicks");
        if (tag.hasUUID("HostUuid")) this.hostUuid = tag.getUUID("HostUuid");
        if (tag.hasUUID("VictimPlayerUuid")) this.victimPlayerUuid = tag.getUUID("VictimPlayerUuid");
        if (tag.contains("PossessedBody")) {
            setPossessedBodyStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("PossessedBody")));
            applyBodyArmorToSelf(getPossessedBodyStack());
            if (!getPossessedBodyStack().isEmpty()) {
                this.setPersistenceRequired();
            }
        }
        if (tag.contains("StolenWeapon")) {
            this.stolenWeapon = ItemStack.parseOptional(this.registryAccess(), tag.getCompound("StolenWeapon"));
            this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    // ==================== AI Goals ====================

    private static class GoblinFreeStrollGoal extends WaterAvoidingRandomStrollGoal {
        private final GoblinEntity goblin;

        public GoblinFreeStrollGoal(GoblinEntity goblin, double speedModifier) {
            super(goblin, speedModifier);
            this.goblin = goblin;
        }

        @Override
        public boolean canUse() {
            return goblin.getGoblinState() == STATE_FREE && !goblin.isClimaxLevel2() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_FREE && !goblin.isClimaxLevel2() && super.canContinueToUse();
        }
    }

    private static class GoblinLookAtPlayerGoal extends LookAtPlayerGoal {
        private final GoblinEntity goblin;

        public GoblinLookAtPlayerGoal(GoblinEntity goblin, float range) {
            super(goblin, Player.class, range);
            this.goblin = goblin;
        }

        @Override
        public boolean canUse() {
            // 有战斗目标、逃跑中、眩晕或非自由状态时不再发呆盯人
            if (goblin.getGoblinState() != STATE_FREE) return false;
            if (goblin.getTarget() != null || goblin.stunTicks > 0 || goblin.detachGraceTicks > 0) return false;
            return !goblin.isClimaxLevel2() && super.canUse();
        }
    }

    /**
     * 自定义无卡顿近战追击 AI：避免原版 MeleeAttackGoal 20 tick 冷却与寻路失败导致站着呆看玩家的问题。
     */
    private static class GoblinMeleeGoal extends Goal {
        private final GoblinEntity goblin;
        private int repathTicks = 0;
        private int attackCooldown = 0;

        public GoblinMeleeGoal(GoblinEntity goblin) {
            this.goblin = goblin;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isTargetAttackable(@Nullable LivingEntity target) {
            return goblin.canAttackEntity(target);
        }

        @Override
        public boolean canUse() {
            int st = goblin.getGoblinState();
            if (goblin.isClimaxLevel2() || goblin.stunTicks > 0 || goblin.detachGraceTicks > 0) return false;
            if (st != STATE_FREE && st != STATE_POSSESSED_ATTACK) return false;
            return isTargetAttackable(goblin.getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            this.repathTicks = 0;
            this.goblin.setAggressive(true);
        }

        @Override
        public void stop() {
            this.goblin.setAggressive(false);
            this.goblin.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = goblin.getTarget();
            if (!isTargetAttackable(target)) {
                goblin.setTarget(null);
                return;
            }

            goblin.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double speed = (goblin.getGoblinState() == STATE_POSSESSED_ATTACK) ? 1.08 : 1.05;
            double distSq = goblin.distanceToSqr(target);

            if (this.attackCooldown > 0) {
                this.attackCooldown--;
            }

            // 凑近半血以下玩家直接抱背，不先攻击
            if (target instanceof ServerPlayer sp && goblin.canDirectlyClingTo(sp)
                    && distSq <= 4.2 && goblin.hasLineOfSight(sp)) {
                goblin.startClingingToPlayer(sp);
                return;
            }

            // 持续追踪，寻路失败或近距离卡住时直接用 MoveControl 前推，绝不站着发呆
            if (this.repathTicks <= 0 || goblin.getNavigation().isDone()) {
                this.repathTicks = 4;
                boolean moved = goblin.getNavigation().moveTo(target, speed);
                if (!moved && distSq <= 49.0) {
                    goblin.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), speed);
                }
            } else {
                this.repathTicks--;
            }

            double reach = Math.max(2.15, (goblin.getBbWidth() + target.getBbWidth()) * 0.5 + 1.25);
            double dy = Math.abs(target.getY() - goblin.getY());
            if (this.attackCooldown <= 0 && distSq <= reach * reach && dy <= 1.9 && goblin.hasLineOfSight(target)) {
                this.attackCooldown = 26;
                goblin.swing(InteractionHand.MAIN_HAND);
                goblin.doHurtTarget(target);
            }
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
            if (goblin.getGoblinState() != STATE_FREE || goblin.seekBodyTicks <= 0 || goblin.isClimaxLevel2()) {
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
                    && !goblin.isClimaxLevel2()
                    && targetBody != null
                    && targetBody.isAlive();
        }

        @Override
        public void tick() {
            if (targetBody == null || !targetBody.isAlive()) return;
            goblin.getLookControl().setLookAt(targetBody, 30.0F, 30.0F);
            goblin.getNavigation().moveTo(targetBody, 1.2);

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
            return goblin.getGoblinState() == STATE_POSSESSED_FLEE
                    && goblin.fleeAlerted
                    && !goblin.isClimaxLevel2();
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_POSSESSED_FLEE
                    && goblin.fleeAlerted
                    && !goblin.isClimaxLevel2();
        }

        @Override
        public void stop() {
            goblin.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (goblin.isClimaxLevel2() || !goblin.fleeAlerted) {
                goblin.getNavigation().stop();
                return;
            }
            if (recalcTicks > 0) {
                recalcTicks--;
                if (!goblin.getNavigation().isDone()) return;
            }
            recalcTicks = 8;

            ServerPlayer nearest = (goblin.level() instanceof ServerLevel srvLevel)
                    ? goblin.findNearestSurvivalPlayer(srvLevel, FLEE_STOP_DISTANCE)
                    : null;
            if (nearest == null) {
                goblin.fleeAlerted = false;
                goblin.getNavigation().stop();
                return;
            }
            Vec3 awayFrom = nearest.position();
            Vec3 fleePos = DefaultRandomPos.getPosAway(goblin, 16, 7, awayFrom);
            if (fleePos == null) {
                fleePos = DefaultRandomPos.getPosAway(goblin, 10, 6, awayFrom);
            }
            if (fleePos == null) {
                Vec3 dir = goblin.position().subtract(awayFrom);
                double len = Math.hypot(dir.x, dir.z);
                if (len > 1e-3) {
                    fleePos = new Vec3(goblin.getX() + (dir.x / len) * 8.0, goblin.getY(), goblin.getZ() + (dir.z / len) * 8.0);
                } else {
                    fleePos = DefaultRandomPos.getPos(goblin, 10, 5);
                }
            }
            if (fleePos != null) {
                goblin.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, FLEE_SPEED_MODIFIER);
            }
        }
    }
}
