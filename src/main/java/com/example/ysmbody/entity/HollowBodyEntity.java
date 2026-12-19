package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.YsmModelCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class HollowBodyEntity extends Monster {
    private static final EntityDataAccessor<ItemStack> DATA_BODY_STACK =
            SynchedEntityData.defineId(HollowBodyEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_BLACK_HOLE =
            SynchedEntityData.defineId(HollowBodyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GOBLIN_CONTROLLED =
            SynchedEntityData.defineId(HollowBodyEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID goblinControllerUuid = null;
    private boolean syncingSharedHealth = false;
    private final Set<UUID> provokedSlimePlayers = new HashSet<>();

    public HollowBodyEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                // ~0.7x player walking speed
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                // Same detection range as Zombie (35.0 blocks)
                .add(Attributes.FOLLOW_RANGE, 35.0)
                .add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    public static boolean checkHollowSpawnRules(
            EntityType<HollowBodyEntity> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (!com.example.ysmbody.logic.BodyLogicHandler.isVanillaMonsterSpawnAllowed(level, pos)) {
            return false;
        }
        // 限制每个区块（16x16）最多自然生成 1 个空体怪
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            int chunkMinX = (pos.getX() >> 4) << 4;
            int chunkMinZ = (pos.getZ() >> 4) << 4;
            AABB chunkBox = new AABB(
                    chunkMinX, level.getMinBuildHeight(), chunkMinZ,
                    chunkMinX + 16, level.getMaxBuildHeight(), chunkMinZ + 16
            );
            if (!level.getEntitiesOfClass(HollowBodyEntity.class, chunkBox).isEmpty()) {
                return false;
            }
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BODY_STACK, ItemStack.EMPTY);
        builder.define(DATA_BLACK_HOLE, true);
        builder.define(DATA_GOBLIN_CONTROLLED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HollowGoblinMeleeGoal(this));
        this.goalSelector.addGoal(2, new HollowApproachAndThrowGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(
                this,
                Player.class,
                10,
                true,
                false,
                target -> {
                    if (!(target instanceof Player p)) return false;
                    if (com.example.ysmbody.logic.BodyLogicHandler.isWearingHollowBody(p)) return false;
                    if (this.isGoblinControlled() && !p.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                            && !this.provokedSlimePlayers.contains(p.getUUID())) {
                        return false;
                    }
                    return true;
                }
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
            ensureInitializedBody(srvLevel);
        }
        return data;
    }

    public void ensureInitializedBody(ServerLevel srvLevel) {
        if (!getBodyStack().isEmpty()) return;
        YsmModelCatalog.ModelEntry entry = YsmModelCatalog.pickRandomModel(srvLevel);
        String modelId = entry.modelId();
        String texId = entry.textureId();
        String displayName = formatModelDisplayName(modelId);
        BodyContents contents = BodyContents.createFresh(modelId, texId, displayName, "空体怪")
                .withBlackHoleMode(1)
                .withHollowBody(true);

        // Populate 1-2 random loot items into storedSlots (main inventory 0..26)
        List<ItemStack> slots = new ArrayList<>(contents.storedSlots());
        int lootCount = 1 + srvLevel.random.nextInt(2);
        for (int i = 0; i < lootCount; i++) {
            int slotIdx = srvLevel.random.nextInt(27);
            slots.set(slotIdx, rollRandomLoot(srvLevel.random));
        }

        // Equip 1-4 unique brainwash chainmail pieces (Binding Curse + Vanishing Curse)
        List<EquipmentSlot> armorSlots = new ArrayList<>(List.of(
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        ));
        java.util.Collections.shuffle(armorSlots, new java.util.Random(srvLevel.random.nextLong()));
        boolean hasBrainwashLegs = false;
        // 装备概率：20%不穿，40%穿1件，25%穿2件，10%穿3件，5%穿4件
        float armorRoll = srvLevel.random.nextFloat();
        int armorCount;
        if (armorRoll < 0.20F) {
            armorCount = 0;
        } else if (armorRoll < 0.60F) {
            armorCount = 1;
        } else if (armorRoll < 0.85F) {
            armorCount = 2;
        } else if (armorRoll < 0.95F) {
            armorCount = 3;
        } else {
            armorCount = 4;
        }
        for (int i = 0; i < armorCount; i++) {
            EquipmentSlot eqSlot = armorSlots.get(i);
            if (eqSlot == EquipmentSlot.LEGS) {
                hasBrainwashLegs = true;
            }
            ItemStack piece = createBrainwashArmor(srvLevel, eqSlot);
            this.setItemSlot(eqSlot, piece.copy());
            this.setDropChance(eqSlot, 0.0F);
            int storedIdx = switch (eqSlot) {
                case FEET -> 27;
                case LEGS -> 28;
                case CHEST -> 29;
                case HEAD -> 30;
                default -> -1;
            };
            if (storedIdx >= 0 && storedIdx < slots.size()) {
                slots.set(storedIdx, piece);
            }
        }

        contents = contents
                .withStoredSlots(slots)
                .withSpecialSlot(hasBrainwashLegs ? new ItemStack(YsmBodyMod.VIBRATOR_EGG.get()) : ItemStack.EMPTY);

        ItemStack bodyItem = new ItemStack(YsmBodyMod.BODY_SHELL.get());
        bodyItem.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
        setBodyStack(bodyItem);
        setBlackHoleActive(true);
    }


    public static final String BRAINWASH_HELMET_NAME = "洗脑头盔";
    public static final String BRAINWASH_CHESTPLATE_NAME = "洗脑员战斗服";
    public static final String BRAINWASH_LEGGINGS_NAME = "洗脑员下装";
    public static final String BRAINWASH_BOOTS_NAME = "洗脑员高跟鞋";

    public static ItemStack createBrainwashArmor(ServerLevel level, EquipmentSlot slot) {
        return createBrainwashArmor(level.registryAccess(), slot);
    }

    public static ItemStack createBrainwashArmor(HolderLookup.Provider registries, EquipmentSlot slot) {
        ItemStack stack = switch (slot) {
            case HEAD -> new ItemStack(YsmBodyMod.BRAINWASH_HELMET.get());
            case CHEST -> new ItemStack(YsmBodyMod.BRAINWASH_CHESTPLATE.get());
            case LEGS -> new ItemStack(YsmBodyMod.BRAINWASH_LEGGINGS.get());
            case FEET -> new ItemStack(YsmBodyMod.BRAINWASH_BOOTS.get());
            default -> ItemStack.EMPTY;
        };
        if (stack.isEmpty()) return stack;
        var enchRegistry = registries.lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> binding = enchRegistry.getOrThrow(Enchantments.BINDING_CURSE);
        Holder<Enchantment> vanishing = enchRegistry.getOrThrow(Enchantments.VANISHING_CURSE);
        stack.enchant(binding, 1);
        stack.enchant(vanishing, 1);
        return stack;
    }

    public static boolean isBrainwashHelmet(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(YsmBodyMod.BRAINWASH_HELMET.get())
                || (stack.is(Items.CHAINMAIL_HELMET) && BRAINWASH_HELMET_NAME.equals(stack.getHoverName().getString())));
    }

    public static boolean isBrainwashChestplate(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(YsmBodyMod.BRAINWASH_CHESTPLATE.get())
                || (stack.is(Items.CHAINMAIL_CHESTPLATE) && BRAINWASH_CHESTPLATE_NAME.equals(stack.getHoverName().getString())));
    }

    public static boolean isBrainwashLeggings(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(YsmBodyMod.BRAINWASH_LEGGINGS.get())
                || (stack.is(Items.CHAINMAIL_LEGGINGS) && BRAINWASH_LEGGINGS_NAME.equals(stack.getHoverName().getString())));
    }

    public static boolean isBrainwashBoots(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(YsmBodyMod.BRAINWASH_BOOTS.get())
                || (stack.is(Items.CHAINMAIL_BOOTS) && BRAINWASH_BOOTS_NAME.equals(stack.getHoverName().getString())));
    }

    public static boolean isBrainwashArmor(ItemStack stack) {
        return isBrainwashHelmet(stack) || isBrainwashChestplate(stack)
                || isBrainwashLeggings(stack) || isBrainwashBoots(stack);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (recentlyHit || damageSource.getEntity() instanceof Player) {
            int count = 1 + this.random.nextInt(3);
            this.spawnAtLocation(new ItemStack(Items.EMERALD, count));
        }
    }

    private static String formatModelDisplayName(String rawId) {
        if (rawId == null || rawId.isEmpty()) return "空体怪";
        int idx = rawId.lastIndexOf('/');
        if (idx < 0) idx = rawId.lastIndexOf(':');
        return idx >= 0 ? rawId.substring(idx + 1) : rawId;
    }

    private static ItemStack rollRandomLoot(RandomSource rand) {
        return switch (rand.nextInt(10)) {
            case 0 -> new ItemStack(Items.IRON_INGOT, 1 + rand.nextInt(3));
            case 1 -> new ItemStack(Items.GOLD_INGOT, 1 + rand.nextInt(2));
            case 2 -> new ItemStack(Items.EMERALD, 1 + rand.nextInt(2));
            case 3 -> new ItemStack(Items.DIAMOND, 1);
            case 4 -> new ItemStack(Items.ENDER_PEARL, 1);
            case 5 -> new ItemStack(Items.AMETHYST_SHARD, 1 + rand.nextInt(3));
            case 6 -> new ItemStack(Items.GOLDEN_APPLE, 1);
            case 7 -> new ItemStack(Items.EXPERIENCE_BOTTLE, 1 + rand.nextInt(3));
            case 8 -> new ItemStack(Items.GLOWSTONE_DUST, 2 + rand.nextInt(3));
            default -> new ItemStack(Items.SLIME_BALL, 1 + rand.nextInt(2));
        };
    }

    public ItemStack getBodyStack() {
        return this.entityData.get(DATA_BODY_STACK);
    }

    public void setBodyStack(ItemStack stack) {
        this.entityData.set(DATA_BODY_STACK, stack == null ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public boolean isBlackHoleActive() {
        return this.entityData.get(DATA_BLACK_HOLE);
    }

    public void setBlackHoleActive(boolean active) {
        this.entityData.set(DATA_BLACK_HOLE, active);
    }

    public boolean isGoblinControlled() {
        return this.entityData.get(DATA_GOBLIN_CONTROLLED);
    }

    public void setGoblinControlled(boolean controlled) {
        this.entityData.set(DATA_GOBLIN_CONTROLLED, controlled);
    }

    public void bindGoblinController(GoblinEntity goblin) {
        this.goblinControllerUuid = goblin.getUUID();
        this.setGoblinControlled(true);
        this.setBlackHoleActive(false);
        // 随机拿着剑或斧头（除了钻石和下界合金外所有材质：木、石、铁、金）
        ItemStack[] weapons = {
                new ItemStack(Items.WOODEN_SWORD),
                new ItemStack(Items.STONE_SWORD),
                new ItemStack(Items.IRON_SWORD),
                new ItemStack(Items.GOLDEN_SWORD),
                new ItemStack(Items.WOODEN_AXE),
                new ItemStack(Items.STONE_AXE),
                new ItemStack(Items.IRON_AXE),
                new ItemStack(Items.GOLDEN_AXE)
        };
        ItemStack picked = weapons[this.random.nextInt(weapons.length)];
        this.setItemSlot(EquipmentSlot.MAINHAND, picked);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Nullable
    public GoblinEntity getLinkedGoblin(ServerLevel srvLevel) {
        if (this.goblinControllerUuid == null) return null;
        Entity e = srvLevel.getEntity(this.goblinControllerUuid);
        return (e instanceof GoblinEntity g) ? g : null;
    }

    public void markSlimeProvoked(UUID playerUuid) {
        if (playerUuid != null) {
            this.provokedSlimePlayers.add(playerUuid);
        }
    }

    public void syncSharedHealthFromGoblin(float newHealth, @Nullable DamageSource source) {
        if (this.syncingSharedHealth || !isGoblinControlled() || !this.isAlive()) return;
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
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            if (source.getEntity() instanceof Player attackerPlayer && !attackerPlayer.isCreative() && !attackerPlayer.isSpectator()
                    && !attackerPlayer.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
                this.provokedSlimePlayers.add(attackerPlayer.getUUID());
                GoblinEntity linked = getLinkedGoblin(srvLevel);
                if (linked != null && linked.isAlive()) {
                    linked.markSlimeProvoked(attackerPlayer.getUUID());
                }
            }
            if (!this.syncingSharedHealth && isGoblinControlled()) {
                GoblinEntity linked = getLinkedGoblin(srvLevel);
                if (linked != null && linked.isAlive() && linked.getGoblinState() == GoblinEntity.STATE_RIDING_HOLLOW) {
                    this.syncingSharedHealth = true;
                    try {
                        linked.syncSharedHealthFromHollow(this.getHealth(), source);
                    } finally {
                        this.syncingSharedHealth = false;
                    }
                }
            }
        }
        return result;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && !this.syncingSharedHealth && isGoblinControlled()
                && this.level() instanceof ServerLevel srvLevel) {
            GoblinEntity linked = getLinkedGoblin(srvLevel);
            if (linked != null && linked.isAlive() && linked.getGoblinState() == GoblinEntity.STATE_RIDING_HOLLOW) {
                this.syncingSharedHealth = true;
                try {
                    linked.syncSharedHealthFromHollow(0.0F, damageSource);
                } finally {
                    this.syncingSharedHealth = false;
                }
            }
        }
        super.die(damageSource);
    }

    public void releaseGoblinController() {
        this.goblinControllerUuid = null;
        this.setGoblinControlled(false);
        this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        this.setBlackHoleActive(true);
    }

    private void separateFromGoblin(ServerPlayer victim) {
        GoblinEntity controller = null;
        if (this.level() instanceof ServerLevel srvLevel && this.goblinControllerUuid != null) {
            Entity e = srvLevel.getEntity(this.goblinControllerUuid);
            if (e instanceof GoblinEntity g && g.isAlive()) {
                controller = g;
            }
        }
        releaseGoblinController();
        // 立刻变成普通空体怪并朝玩家扔排泄药水，同时开启黑洞吸人
        if (victim != null && victim.isAlive()) {
            this.throwPrankPotionAt(victim);
        }
        // 哥布林脱离空体怪，准备夺舍地上玩家的身体并逃跑
        if (controller != null) {
            controller.detachFromHollowAndSeekBody(victim);
        }
    }

    public boolean isHalfHealthPlayerWithBody(@Nullable LivingEntity target) {
        return target instanceof ServerPlayer sp
                && sp.isAlive()
                && !sp.isCreative()
                && !sp.isSpectator()
                && sp.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                && !com.example.ysmbody.logic.BodyLogicHandler.isWearingHollowBody(sp)
                && !com.example.ysmbody.logic.BodyLogicHandler.isHollowAbsorbClimaxSafe(sp)
                && sp.getHealth() <= sp.getMaxHealth() * 0.5F;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!isGoblinControlled()) return false;
        // 目标已是半血以下的穿体玩家时不再进行近战攻击，直接脱离并投掷药水
        if (!this.level().isClientSide && target instanceof ServerPlayer sp && isHalfHealthPlayerWithBody(sp)) {
            separateFromGoblin(sp);
            return false;
        }
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide
                && target instanceof ServerPlayer sp
                && isHalfHealthPlayerWithBody(sp)) {
            separateFromGoblin(sp);
        }
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            if (this.getTarget() instanceof Player tp && com.example.ysmbody.logic.BodyLogicHandler.isWearingHollowBody(tp)) {
                this.setTarget(null);
            }
            if (isGoblinControlled() && this.tickCount % 10 == 0) {
                Entity ctrl = this.goblinControllerUuid != null ? srvLevel.getEntity(this.goblinControllerUuid) : null;
                if (!(ctrl instanceof GoblinEntity g) || !g.isAlive() || g.getGoblinState() != GoblinEntity.STATE_RIDING_HOLLOW) {
                    releaseGoblinController();
                }
            }
            if (getBodyStack().isEmpty()) {
                ensureInitializedBody(srvLevel);
            } else if (this.tickCount % 40 == 5) {
                BodyContents c = getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && ("default".equals(c.modelId())
                        || YsmModelCatalog.isHollowExcludedModel(c.modelId(), c.modelDisplayName())
                        || !YsmModelCatalog.isRuntimeVerifiedIfAvailable(c.modelId()))) {
                    YsmModelCatalog.ModelEntry entry = YsmModelCatalog.pickRandomModel(srvLevel);
                    if (!"default".equals(entry.modelId())) {
                        String dName = formatModelDisplayName(entry.modelId());
                        BodyContents upgraded = BodyContents.createFresh(entry.modelId(), entry.textureId(), dName, "空体怪")
                                .withStoredSlots(c.storedSlots())
                                .withSpecialSlot(c.specialSlot())
                                .withBlackHoleMode(c.blackHoleMode())
                                .withHollowBody(true);
                        ItemStack updatedStack = getBodyStack().copy();
                        updatedStack.set(YsmBodyMod.BODY_CONTENTS.get(), upgraded);
                        setBodyStack(updatedStack);
                    }
                }
            }
        }
    }

    public void throwPrankPotionAt(LivingEntity target) {
        if (this.level().isClientSide) return;
        // High-accuracy lead prediction aiming at target's lower-torso/feet for guaranteed splash hit
        Vec3 targetDelta = target.getDeltaMovement();
        double dist = this.distanceTo(target);
        double travelTicks = dist / 1.05;
        double predX = target.getX() + targetDelta.x * travelTicks * 0.85;
        double predY = target.getY() + target.getBbHeight() * 0.35;
        double predZ = target.getZ() + targetDelta.z * travelTicks * 0.85;

        double dx = predX - this.getX();
        double dz = predZ - this.getZ();
        double horizDist = Math.sqrt(dx * dx + dz * dz);
        // Gravity compensation for ThrownPotion (gravity = 0.05/tick, speed = 1.05)
        double dy = (predY - (this.getEyeY() - 0.1)) + 0.025 * horizDist * horizDist;

        ItemStack potionStack = PotionContents.createItemStack(Items.SPLASH_POTION, YsmBodyMod.PRANK_EXCRETION_POTION);
        ThrownPotion thrown = new ThrownPotion(this.level(), this);
        thrown.setItem(potionStack);
        // Zero inaccuracy spread (0.0F) and fast throw velocity (1.05F) for pinpoint accuracy
        thrown.shoot(dx, dy, dz, 1.05F, 0.0F);
        this.level().addFreshEntity(thrown);
    }

    @Override
    public int getAmbientSoundInterval() {
        // 约每 18 秒低频发出一次空体怪淫靡喘息，不吵闹
        return 360;
    }

    @Override
    protected float getSoundVolume() {
        return 0.55F;
    }

    @Override
    public float getVoicePitch() {
        return 0.94F + this.random.nextFloat() * 0.14F;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return YsmBodyMod.HOLLOW_AMBIENT_SOUND.get();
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
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Silent
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ItemStack stack = getBodyStack();
        if (!stack.isEmpty()) {
            tag.put("BodyStack", stack.save(this.registryAccess()));
        }
        tag.putBoolean("BlackHoleActive", isBlackHoleActive());
        tag.putBoolean("GoblinControlled", isGoblinControlled());
        if (goblinControllerUuid != null) {
            tag.putUUID("GoblinControllerUuid", goblinControllerUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BodyStack")) {
            setBodyStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("BodyStack")));
        }
        if (tag.contains("BlackHoleActive")) {
            setBlackHoleActive(tag.getBoolean("BlackHoleActive"));
        }
        if (tag.contains("GoblinControlled")) {
            setGoblinControlled(tag.getBoolean("GoblinControlled"));
        }
        if (tag.hasUUID("GoblinControllerUuid")) {
            this.goblinControllerUuid = tag.getUUID("GoblinControllerUuid");
        }
    }

    private static class HollowApproachAndThrowGoal extends Goal {
        private final HollowBodyEntity mob;
        private int throwCooldown = 10;

        public HollowApproachAndThrowGoal(HollowBodyEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.isGoblinControlled()) return false;
            LivingEntity target = mob.getTarget();
            if (target instanceof Player p && com.example.ysmbody.logic.BodyLogicHandler.isWearingHollowBody(p)) {
                mob.setTarget(null);
                return false;
            }
            return target != null && target.isAlive() && !(target instanceof Player p && (p.isSpectator() || p.isCreative()));
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.isGoblinControlled() && canUse();
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;

            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double moveSpeed = (target instanceof Player tp && com.example.ysmbody.logic.BodyLogicHandler.getBodyLewdnessLevel(tp) >= 12) ? 1.45 : 1.0;
            mob.getNavigation().moveTo(target, moveSpeed);

            if (throwCooldown > 0) {
                throwCooldown--;
            }

            double distSq = mob.distanceToSqr(target);
            // Spots player at 35 blocks (Zombie range), but ONLY attacks once within 7.5 blocks (distSq <= 56.25)
            if (throwCooldown <= 0 && distSq <= 56.25 && mob.hasLineOfSight(target)) {
                boolean shouldThrow = true;
                if (target instanceof Player p) {
                    PlayerBodyAttachment att = p.getData(YsmBodyMod.PLAYER_BODY);
                    shouldThrow = att.hasBody();
                }
                if (shouldThrow) {
                    mob.throwPrankPotionAt(target);
                    // High attack frequency: throws every 28-42 ticks (~1.4 - 2.1 seconds)
                    throwCooldown = 28 + mob.getRandom().nextInt(15);
                } else {
                    throwCooldown = 12;
                }
            }
        }
    }

    private static class HollowGoblinMeleeGoal extends MeleeAttackGoal {
        private final HollowBodyEntity hollow;
        private int approachRepathTicks = 0;

        public HollowGoblinMeleeGoal(HollowBodyEntity hollow) {
            super(hollow, 1.15, true);
            this.hollow = hollow;
        }

        @Override
        public boolean canUse() {
            if (hollow.getTarget() instanceof Player p) {
                if (com.example.ysmbody.logic.BodyLogicHandler.isWearingHollowBody(p)
                        || (hollow.isGoblinControlled() && !p.getData(YsmBodyMod.PLAYER_BODY).hasBody()
                        && !hollow.provokedSlimePlayers.contains(p.getUUID()))) {
                    hollow.setTarget(null);
                    return false;
                }
            }
            return hollow.isGoblinControlled() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return hollow.isGoblinControlled() && super.canContinueToUse();
        }

        @Override
        public void tick() {
            LivingEntity target = hollow.getTarget();
            // 哥布林骑乘空体怪看见半血以下穿体玩家时：不再挥武器攻击，而是操控空体怪走入空体怪投药距离 (7.5格) 后脱离并立刻丢药水
            if (target instanceof ServerPlayer sp && hollow.isHalfHealthPlayerWithBody(sp)) {
                hollow.getLookControl().setLookAt(sp, 30.0F, 30.0F);
                double distSq = hollow.distanceToSqr(sp);
                if (distSq <= 56.25 && hollow.hasLineOfSight(sp)) {
                    hollow.getNavigation().stop();
                    hollow.separateFromGoblin(sp);
                    return;
                }
                if (this.approachRepathTicks <= 0 || hollow.getNavigation().isDone()) {
                    this.approachRepathTicks = 5;
                    hollow.getNavigation().moveTo(sp, 1.15);
                } else {
                    this.approachRepathTicks--;
                }
                return;
            }
            super.tick();
        }
    }
}
