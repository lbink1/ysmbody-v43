package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.ChastityLockData;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ChastityLockItem;
import com.example.ysmbody.item.NippleBellClampsItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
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
import net.minecraft.world.effect.MobEffect;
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
import org.joml.Vector3f;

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

    private static final double FLEE_STOP_DISTANCE = 50.0;
    private static final double FLEE_DETECT_DISTANCE = 20.0;
    private static final double FLEE_SPEED_MODIFIER = 0.78;
    private static final DustParticleOptions PINK_CROTCH_GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.78F), 0.78F);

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

    // 逃跑惊吓状态：true 表示正在逃跑（离开玩家50格后停下待机），false 表示待机中（玩家进入20格且被发现时受刺激重新逃跑）
    private boolean fleeAlerted = true;

    // Climax & toy simulation state when controlling/possessing a player body
    private int climaxCountdownTicks = -1;
    private int climaxDurationTicks = 0;
    private int climaxAmp = 0;
    private int eggClimaxCooldownTicks = -1;
    private int postClimaxImmunityTicks = 0;
    private boolean charmClimaxActive = false;
    private boolean eggClimaxSustained = false;
    private int liveBellChance = -1;
    private int storedClimaxTicks = 0;
    private double prevMoveX = Double.NaN;
    private double prevMoveZ = Double.NaN;
    private double bellDistAcc = 0.0;
    private boolean prevOnGround = true;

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

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GoblinFleeWithBodyGoal(this));
        this.goalSelector.addGoal(2, new GoblinSeekDroppedBodyGoal(this));
        this.goalSelector.addGoal(3, new GoblinMeleeGoal(this));
        this.goalSelector.addGoal(4, new GoblinFreeStrollGoal(this, 0.85));
        this.goalSelector.addGoal(5, new GoblinLookAtPlayerGoal(this, 16.0F));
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
     * 玩家在被哥布林接管控制权期间主动脱离身体，或空体哥布林分离后夺舍地上玩家身体。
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

        // 装备玩家武器和身体盔甲（dropChance = 0，死亡时统一由 die() 安全返还）
        this.setItemSlot(EquipmentSlot.MAINHAND, this.stolenWeapon.copy());
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        applyBodyArmorToSelf(bodyStack);

        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        int lewdLv = contents != null ? contents.lewdnessLevel() : 0;
        this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, contents);
        this.climaxDurationTicks = 0;
        this.climaxAmp = 0;
        this.eggClimaxCooldownTicks = -1;
        this.postClimaxImmunityTicks = 0;
        this.charmClimaxActive = false;
        this.eggClimaxSustained = false;
        this.liveBellChance = (contents != null && !contents.nippleSlot().isEmpty() && contents.nippleSlot().getItem() instanceof NippleBellClampsItem)
                ? NippleBellClampsItem.getCurrentChance(contents.nippleSlot()) : -1;
        this.storedClimaxTicks = (contents != null && !contents.chastitySlot().isEmpty() && contents.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get()))
                ? ChastityLockItem.getData(contents.chastitySlot()).storedClimaxTicks() : 0;
        this.setClimaxing(false);

        if (this.level() instanceof ServerLevel srvLevel) {
            WildBodySavedData.get(srvLevel).trackGoblinBody(srvLevel, this);
        }

        if (victim != null) {
            BodyLogicHandler.syncPostTrainState(victim);
            if (targetState == STATE_POSSESSED_ATTACK) {
                this.setTarget(victim);
                victim.sendSystemMessage(Component.literal("§c§l哥布林已完全接管你的身体，正拿着你的武器向你袭来！击败它夺回身体！"));
            } else {
                this.setTarget(null);
                victim.sendSystemMessage(Component.literal("§c§l你的身体被哥布林夺舍并带跑了！快追击它或用身体搜寻器定位夺回！"));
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

    public void onRemoteToyUpdated(RemoteEggData updatedData) {
        BodyContents bc = getCurrentControlledBodyContents(null);
        RemoteEggData active = getActiveToyData(bc);
        if (!updatedData.enabled() && active == null) {
            this.eggClimaxCooldownTicks = -1;
            if (this.eggClimaxSustained) {
                this.eggClimaxSustained = false;
                if (getEquippedCharmLevel(bc) == 0) {
                    this.climaxDurationTicks = 0;
                    setClimaxing(false);
                }
            }
        } else if (updatedData.enabled() && updatedData.aphrodisiac() && this.level() instanceof ServerLevel srvLevel) {
            // 遥控器打开催情模式时立即触发持续高潮 II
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

        boolean wasClimaxing = this.climaxDurationTicks > 0;
        this.climaxDurationTicks = Math.max(this.climaxDurationTicks, finalDur);
        this.climaxAmp = Math.max(this.climaxAmp, finalAmp);
        setClimaxing(true);
        this.getNavigation().stop();

        if (!wasClimaxing) {
            if (victimPlayerUuid != null) {
                ServerPlayer vp = srvLevel.getServer().getPlayerList().getPlayer(victimPlayerUuid);
                if (vp != null && vp.level() == srvLevel && vp.distanceToSqr(this) <= 4096.0) {
                    vp.displayClientMessage(Component.literal(
                            "§d§l哥布林在你的身体里因为" + reason + "高潮失能了(" + (this.climaxDurationTicks / 20) + "秒)！快趁现在反击！"
                    ), true);
                }
            }
            srvLevel.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.5, this.getZ(),
                    8, 0.45, 0.35, 0.45, 0.04);
        }
    }

    /**
     * 淫乱度决定哥布林操控玩家身体时的高潮间隔：
     * 身体越淫乱越容易高潮（时间从半分钟 30s=600t 到 3分钟 180s=3600t 不等）。
     */
    public int rollNextClimaxIntervalTicks(int lewdLv, @Nullable BodyContents contents) {
        float frac = Mth.clamp(lewdLv / (float) BodyContents.MAX_LEWDNESS_LEVEL, 0.0F, 1.0F);
        float baseTicks = Mth.lerp(frac, 3600.0F, 600.0F);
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

    private void tickPossessedBodyToysAndClimax(ServerLevel srvLevel) {
        BodyContents bc = getCurrentControlledBodyContents(null);
        int lewdLv = bc != null ? bc.lewdnessLevel() : 0;
        RemoteEggData activeEgg = getActiveToyData(bc);
        int charmLevel = getEquippedCharmLevel(bc);

        // 水平位移与跳跃检测（用于乳夹铃铛音效与跳跃高潮触发）
        double moveDist = 0.0;
        if (!Double.isNaN(this.prevMoveX) && !Double.isNaN(this.prevMoveZ)) {
            double dx = this.getX() - this.prevMoveX;
            double dz = this.getZ() - this.prevMoveZ;
            moveDist = Math.sqrt(dx * dx + dz * dz);
            if (moveDist > 1.5) moveDist = 0.0;
        }
        this.prevMoveX = this.getX();
        this.prevMoveZ = this.getZ();

        boolean nowOnGround = this.onGround();
        boolean jumpedThisTick = this.prevOnGround && !nowOnGround && this.getDeltaMovement().y > 0.12;
        this.prevOnGround = nowOnGround;

        // 1. 高潮不应期倒计时（默认 10s，Lv.5+ 减半为 5s）
        if (this.postClimaxImmunityTicks > 0) {
            this.postClimaxImmunityTicks--;
            if (this.climaxDurationTicks > 0) {
                this.climaxDurationTicks = 0;
                this.climaxAmp = 0;
                setClimaxing(false);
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
                setClimaxing(false);
            }
        }

        // 3. 远程玩具 3档 / 催情模式 持续维持高潮
        if (activeEgg != null && activeEgg.aphrodisiac() && this.climaxDurationTicks > 0) {
            this.eggClimaxSustained = true;
            if (this.climaxDurationTicks <= 40) {
                this.climaxDurationTicks = 400;
                this.climaxAmp = 1;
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
                setClimaxing(false);
            }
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
        double crotchY = this.getY() + (this.climaxDurationTicks > 0 ? 0.56 : 0.72);
        if (activeEgg != null) {
            int gear = activeEgg.clampedGear();
            // Lv.8 之前附加对应档位缓慢
            if (lewdLv < 8) {
                int slowAmp = gear - 1;
                MobEffectInstance slow = this.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow == null || slow.getAmplifier() != slowAmp || slow.getDuration() <= 10) {
                    if (slow != null && slow.getAmplifier() != slowAmp) {
                        this.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    }
                    this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, false));
                }
            }

            // 6.5 格内玩家可听到 3D 嗡鸣声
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

            // 非高潮时按档位滴水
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

            // 玩具高潮计时器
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

        // 6. Lv.6 玩具增益（力量/速度）与被动淫乱度视觉表现（Lv.2滴水、Lv.3啾啾声、Lv.11粉色荧光）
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

        // 7. 哥布林自身基于身体淫乱度的周期性高潮倒计时 + 高潮期间完全失能
        if (this.climaxDurationTicks > 0) {
            this.postClimaxImmunityTicks = -1;
            this.climaxDurationTicks--;
            if (!isClimaxing()) setClimaxing(true);
            this.getNavigation().stop();
            Vec3 v = this.getDeltaMovement();
            if (v.x != 0.0 || v.z != 0.0) {
                this.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
                this.hurtMarked = true;
            }
            if (lewdLv >= 15) {
                int regenAmp = this.climaxAmp >= 1 ? 1 : 0;
                MobEffectInstance regen = this.getEffect(MobEffects.REGENERATION);
                if (regen == null || regen.getAmplifier() < regenAmp || regen.getDuration() <= 5) {
                    this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, regenAmp, true, false, false));
                }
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
                this.climaxAmp = 0;
                setClimaxing(false);
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            }
            return;
        }

        if (isClimaxing()) {
            setClimaxing(false);
        }
        if (!inPostClimaxCooldown) {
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

        // 若宿主玩家因体内小玩具/药水触发了高潮，同步让哥布林进入失能状态！
        MobEffectInstance hostClimax = hostPlayer.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (hostClimax != null) {
            if (this.climaxDurationTicks < hostClimax.getDuration()) {
                this.climaxDurationTicks = hostClimax.getDuration();
            }
            if (!isClimaxing()) setClimaxing(true);
            return;
        }

        if (this.climaxDurationTicks > 0) {
            this.climaxDurationTicks--;
            if (!isClimaxing()) setClimaxing(true);
            if (this.climaxDurationTicks == 0) {
                setClimaxing(false);
                this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
            }
            return;
        }

        if (isClimaxing()) setClimaxing(false);
        if (this.climaxCountdownTicks < 0) {
            this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
        } else if (this.climaxCountdownTicks == 0) {
            int dur = rollClimaxDurationTicks(lewdLv);
            this.climaxDurationTicks = dur;
            setClimaxing(true);
            BodyLogicHandler.applyClimaxWithReason(hostPlayer, dur, lewdLv >= 17 ? 1 : 0, false, true, true, "哥布林操控这具身体时高潮");
            this.climaxCountdownTicks = rollNextClimaxIntervalTicks(lewdLv, bc);
        } else {
            this.climaxCountdownTicks--;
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
        // 走进 10 格且有视线直接察觉；10~20 格内需在哥布林视线前方约 230° 视野扇区内发现
        if (dSq <= 100.0) return true;
        Vec3 toPlayer = player.position().subtract(this.position());
        double horiz = Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z);
        if (horiz < 1e-4) return true;
        double lookRad = Math.toRadians(this.yHeadRot);
        double lookX = -Math.sin(lookRad);
        double lookZ = Math.cos(lookRad);
        double dot = (toPlayer.x * lookX + toPlayer.z * lookZ) / horiz;
        return dot >= -0.42; // ~115 degrees half-angle (230 deg cone)
    }

    private void tickFleeAlertState(ServerLevel srvLevel) {
        if (isClimaxing()) return;
        if (this.fleeAlerted) {
            // 离所有生存玩家均超过 50 格时停下待机不再逃跑
            ServerPlayer within50 = findNearestSurvivalPlayer(srvLevel, FLEE_STOP_DISTANCE);
            if (within50 == null) {
                this.fleeAlerted = false;
                this.getNavigation().stop();
            }
        } else {
            // 待机状态：若玩家走进 20 格范围且被哥布林发现，受刺激开始逃跑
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
                        p.displayClientMessage(Component.literal("§c§l你被哥布林发现了！它受惊带着身体开始逃跑！"), true);
                        break;
                    }
                }
            }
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
                tickPossessedBodyToysAndClimax(srvLevel);
                if (state == STATE_POSSESSED_FLEE) {
                    tickFleeAlertState(srvLevel);
                } else if (!isClimaxing() && victimPlayerUuid != null) {
                    ServerPlayer victim = srvLevel.getServer().getPlayerList().getPlayer(victimPlayerUuid);
                    if (victim != null && victim.isAlive() && !victim.isCreative() && !victim.isSpectator()
                            && victim.level() == srvLevel) {
                        this.setTarget(victim);
                    }
                }
                if (this.tickCount % 40 == 10 && !getPossessedBodyStack().isEmpty()) {
                    WildBodySavedData.get(srvLevel).trackGoblinBody(srvLevel, this);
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

        MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() <= 10) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false, true));
        }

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
        tickClimaxBehaviorOnHostPlayer(srvLevel, player);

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
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide
                && getGoblinState() == STATE_POSSESSED_FLEE
                && !isClimaxing()) {
            // 待机时遭到攻击立即受惊逃跑
            this.fleeAlerted = true;
        }
        return result;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            WildBodySavedData.get(srvLevel).removeEntity(this.getUUID());
            flushDynamicToyStateIntoBodyStack();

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
            // 3. 若正夺舍着玩家身体，完好无损地把身体实体和抢走的武器掉落在原地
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
        flushDynamicToyStateIntoBodyStack();
        super.addAdditionalSaveData(tag);
        tag.putInt("GoblinState", getGoblinState());
        tag.putBoolean("Climaxing", isClimaxing());
        tag.putBoolean("FleeAlerted", fleeAlerted);
        tag.putInt("ClimaxCountdown", climaxCountdownTicks);
        tag.putInt("ClimaxDuration", climaxDurationTicks);
        tag.putInt("ClimaxAmp", climaxAmp);
        tag.putInt("EggClimaxCooldown", eggClimaxCooldownTicks);
        tag.putInt("PostClimaxImmunity", postClimaxImmunityTicks);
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
        setClimaxing(tag.getBoolean("Climaxing"));
        this.fleeAlerted = !tag.contains("FleeAlerted") || tag.getBoolean("FleeAlerted");
        this.climaxCountdownTicks = tag.contains("ClimaxCountdown") ? tag.getInt("ClimaxCountdown") : -1;
        this.climaxDurationTicks = tag.getInt("ClimaxDuration");
        this.climaxAmp = tag.getInt("ClimaxAmp");
        this.eggClimaxCooldownTicks = tag.contains("EggClimaxCooldown") ? tag.getInt("EggClimaxCooldown") : -1;
        this.postClimaxImmunityTicks = tag.getInt("PostClimaxImmunity");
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
            return goblin.getGoblinState() == STATE_FREE && !goblin.isClimaxing() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_FREE && !goblin.isClimaxing() && super.canContinueToUse();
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
            // 逃跑待机时不要自动转头锁定玩家，保持自然随机张望，等玩家真正进入视野才被发现
            if (goblin.getGoblinState() == STATE_POSSESSED_FLEE) return false;
            return !goblin.isClimaxing() && super.canUse();
        }
    }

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
                    && !goblin.isClimaxing();
        }

        @Override
        public boolean canContinueToUse() {
            return goblin.getGoblinState() == STATE_POSSESSED_FLEE
                    && goblin.fleeAlerted
                    && !goblin.isClimaxing();
        }

        @Override
        public void stop() {
            goblin.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (goblin.isClimaxing() || !goblin.fleeAlerted) {
                goblin.getNavigation().stop();
                return;
            }
            if (recalcTicks > 0) {
                recalcTicks--;
                if (!goblin.getNavigation().isDone()) return;
            }
            recalcTicks = 14;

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
            if (fleePos != null) {
                goblin.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, FLEE_SPEED_MODIFIER);
            }
        }
    }
}
