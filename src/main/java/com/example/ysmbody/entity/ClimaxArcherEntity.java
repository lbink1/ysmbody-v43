package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

public class ClimaxArcherEntity extends AbstractSkeleton {
    private static final EntityDataAccessor<Integer> DATA_CLIMAX_TIER =
            SynchedEntityData.defineId(ClimaxArcherEntity.class, EntityDataSerializers.INT);

    private boolean tierInitialized = false;

    public ClimaxArcherEntity(EntityType<? extends AbstractSkeleton> type, Level level) {
        super(type, level);
        this.setCanPickUpLoot(false);
    }

    public static boolean checkClimaxArcherSpawnRules(
            EntityType<ClimaxArcherEntity> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (level.getBiome(pos).is(net.neoforged.neoforge.common.Tags.Biomes.IS_MUSHROOM)
                || level.getBiome(pos).is(net.minecraft.world.level.biome.Biomes.MUSHROOM_FIELDS)) {
            return false;
        }
        return net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // 允许高潮射手在水中浮起游泳
        this.goalSelector.addGoal(1, new FloatGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMAX_TIER, 1);
    }

    public int getClimaxTier() {
        return this.entityData.get(DATA_CLIMAX_TIER);
    }

    public void setClimaxTier(int tier) {
        int clamped = tier >= 2 ? 2 : 1;
        this.entityData.set(DATA_CLIMAX_TIER, clamped);
        this.tierInitialized = true;
    }

    private void ensureTierAssigned(RandomSource random) {
        if (!this.tierInitialized) {
            // 65% 高潮 I 射手（仅戴洗脑头盔），35% 高潮 II 射手（穿戴洗脑全套）
            setClimaxTier(random.nextFloat() < 0.35F ? 2 : 1);
        }
    }

    private void applyTierEquipment() {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        // 改用粉色骷髅贴图区分等级（高潮 II 为红爱心眼），不再穿戴洗脑员套装
        this.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        this.setDropChance(EquipmentSlot.LEGS, 0.0F);
        this.setDropChance(EquipmentSlot.FEET, 0.0F);
        this.setCanPickUpLoot(false);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        ensureTierAssigned(random);
        applyTierEquipment();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        ensureTierAssigned(level.getRandom());
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        applyTierEquipment();
        this.reassessWeaponGoal();
        return data;
    }

    @Override
    protected AbstractArrow getArrow(ItemStack arrow, float velocity, @Nullable ItemStack weapon) {
        int tier = getClimaxTier();
        // 使用普通箭矢作为基底，仅通过 addEffect 附加精确的 8 秒 (160 ticks) 高潮效果，
        // 避免药水箭自带的 potion/8 (3.75秒) 先触发并拦截 8 秒自定义效果
        AbstractArrow abstractArrow = super.getArrow(new ItemStack(Items.ARROW), velocity, weapon);
        if (abstractArrow instanceof Arrow arrowEntity) {
            arrowEntity.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 160, tier >= 2 ? 1 : 0));
        }
        // 标记为高潮射手射出的箭矢，命中已处于高潮状态的玩家时不刷新/叠加时间
        abstractArrow.getPersistentData().putBoolean("YsmClimaxArcherArrow", true);
        return abstractArrow;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if ((recentlyHit || damageSource.getEntity() instanceof Player) && this.random.nextFloat() < 0.50F) {
            ItemStack climaxArrow = PotionContents.createItemStack(
                    Items.TIPPED_ARROW,
                    getClimaxTier() >= 2 ? YsmBodyMod.APHRODISIAC_POTION_2 : YsmBodyMod.APHRODISIAC_POTION_1
            );
            climaxArrow.setCount(1 + this.random.nextInt(2));
            this.spawnAtLocation(climaxArrow);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // 高潮 II 射手偶尔飘出小爱心粒子，远处也能一眼分辨
        if (this.level().isClientSide && this.getClimaxTier() >= 2 && this.tickCount % 22 == 0) {
            double px = this.getX() + (this.random.nextDouble() - 0.5) * 0.6;
            double py = this.getY() + 1.5 + this.random.nextDouble() * 0.4;
            double pz = this.getZ() + (this.random.nextDouble() - 0.5) * 0.6;
            this.level().addParticle(ParticleTypes.HEART, px, py, pz, 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected SoundEvent getStepSound() {
        return SoundEvents.SKELETON_STEP;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ClimaxTier", getClimaxTier());
        tag.putBoolean("ClimaxTierInit", this.tierInitialized);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ClimaxTier")) {
            setClimaxTier(tag.getInt("ClimaxTier"));
        }
        if (tag.contains("ClimaxTierInit")) {
            this.tierInitialized = tag.getBoolean("ClimaxTierInit");
        }
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        this.setDropChance(EquipmentSlot.LEGS, 0.0F);
        this.setDropChance(EquipmentSlot.FEET, 0.0F);
        this.setCanPickUpLoot(false);
    }
}
