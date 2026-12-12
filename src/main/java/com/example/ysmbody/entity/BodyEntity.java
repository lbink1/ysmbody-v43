package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.item.LewdTotemItem;
import com.example.ysmbody.item.MysticTotemItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

public class BodyEntity extends Entity {
    public static final int POSE_COUNT = 6;

    private static final EntityDataAccessor<ItemStack> DATA_BODY_STACK =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_POSE_VARIANT =
            SynchedEntityData.defineId(BodyEntity.class, EntityDataSerializers.INT);

    public BodyEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.setInvulnerable(true);
        this.setNoGravity(true);
        this.setCustomNameVisible(false);
        if (!level.isClientSide) {
            this.entityData.set(DATA_POSE_VARIANT, level.random.nextInt(POSE_COUNT));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BODY_STACK, ItemStack.EMPTY);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_POSE_VARIANT, 0);
    }

    public void setBodyStack(ItemStack stack) {
        ItemStack single = stack.copyWithCount(1);
        this.entityData.set(DATA_BODY_STACK, single);
        this.setCustomName(null);
        this.setCustomNameVisible(false);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel && !this.isRemoved()) {
            WildBodySavedData wild = WildBodySavedData.get(srvLevel);
            if (!wild.isConsumed(this.getUUID())) {
                wild.trackBodyEntity(srvLevel, this);
            }
        }
    }

    public ItemStack getBodyStack() {
        return this.entityData.get(DATA_BODY_STACK);
    }

    public void setOwnerUUID(UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    public int getPoseVariant() {
        return this.entityData.get(DATA_POSE_VARIANT);
    }

    public void setPoseVariant(int variant) {
        this.entityData.set(DATA_POSE_VARIANT, Math.floorMod(variant, POSE_COUNT));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            WildBodySavedData wild = WildBodySavedData.get(srvLevel);
            if (wild.isConsumed(this.getUUID())) {
                wild.clearConsumed(this.getUUID());
                this.discard();
                return;
            }
        }
        this.setDeltaMovement(0.0, 0.0, 0.0);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel
                && this.getY() < srvLevel.getMinBuildHeight()) {
            BlockPos rescuePos = BodyLogicHandler.findNearestSafeGround(srvLevel, this.blockPosition());
            BodyLogicHandler.ensureChunkLoaded(srvLevel, rescuePos);
            this.moveTo(rescuePos.getX() + 0.5, rescuePos.getY(), rescuePos.getZ() + 0.5, this.getYRot(), 0.0F);
            WildBodySavedData.get(srvLevel).trackBodyEntity(srvLevel, this);
        }

        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel && (this.tickCount % 14 == 1)) {
            ItemStack stack = getBodyStack();
            if (!stack.isEmpty()) {
                BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    int activeGear = 0;
                    ItemStack special = contents.specialSlot();
                    if (!special.isEmpty()) {
                        if (special.is(YsmBodyMod.VIBRATOR_EGG.get())) {
                            activeGear = 2;
                        } else if (special.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || special.is(YsmBodyMod.VIBRATING_DILDO.get())) {
                            RemoteEggData data = special.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                            if (data != null && data.enabled()) {
                                activeGear = Math.max(activeGear, data.clampedGear());
                            }
                        }
                    }
                    ItemStack nipple = contents.nippleSlot();
                    if (!nipple.isEmpty() && nipple.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
                        RemoteEggData data = nipple.get(YsmBodyMod.REMOTE_EGG_DATA.get());
                        if (data != null && data.enabled()) {
                            activeGear = Math.max(activeGear, data.clampedGear());
                        }
                    }

                    if (activeGear > 0) {
                        float worldVol = switch (activeGear) {
                            case 1 -> 0.05F;
                            case 3 -> 0.16F;
                            default -> 0.10F;
                        };
                        srvLevel.playSound(
                                null,
                                this.getX(), this.getY() + 0.25, this.getZ(),
                                SoundEvents.BEE_LOOP,
                                SoundSource.PLAYERS,
                                worldVol,
                                0.45F
                        );
                    }
                }
            }
        }

        // 脱离身体后，倒在地上的身体若仍在调教余韵/虚弱期内，持续发情冒爱心并滴水（按世界时间自然倒计时）
        if (!this.level().isClientSide && this.level() instanceof ServerLevel srvLevel) {
            ItemStack stack = getBodyStack();
            if (!stack.isEmpty()) {
                BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
                long now = srvLevel.getGameTime();
                if (contents != null && (contents.postTrainAfterglowUntil() > now || contents.postTrainWeakUntil() > now || contents.climaxUntil() > now)) {
                    if (this.tickCount % 18 == 3) {
                        srvLevel.sendParticles(ParticleTypes.HEART,
                                this.getX(), this.getY() + 0.35, this.getZ(),
                                1, 0.28, 0.12, 0.28, 0.02);
                    }
                    if (this.tickCount % 22 == 7) {
                        srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                                this.getX(), this.getY() + 0.20, this.getZ(),
                                2, 0.16, 0.04, 0.16, 0.0);
                        if (this.tickCount % 44 == 7) {
                            srvLevel.playSound(null, this.getX(), this.getY() + 0.20, this.getZ(),
                                    SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.30F, 1.05F);
                        }
                    }
                }
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        ItemStack offhand = player.getOffhandItem();
        ItemStack stack = getBodyStack();
        if (stack.isEmpty()) return InteractionResult.FAIL;

        // Black Hole Totem & Lewd Totem ONLY work when equipped in OFFHAND (bind/unbind like Mystic Totem)
        if (offhand.getItem() instanceof BlackHoleTotemItem) {
            if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                ItemStack updated = BlackHoleTotemItem.tryToggleBlackHoleOnBodyStack(serverPlayer, offhand, stack);
                if (updated != null) {
                    setBodyStack(updated);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (offhand.getItem() instanceof LewdTotemItem) {
            if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                ItemStack updated = LewdTotemItem.tryToggleLewdOnBodyStack(serverPlayer, offhand, stack);
                if (updated != null) {
                    setBodyStack(updated);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (held.getItem() instanceof BlackHoleTotemItem || held.getItem() instanceof LewdTotemItem) {
            return InteractionResult.PASS;
        }
        if (offhand.getItem() instanceof com.example.ysmbody.item.LewdnessTotemItem
                || held.getItem() instanceof com.example.ysmbody.item.LewdnessTotemItem) {
            return InteractionResult.PASS;
        }

        // Mystic Totem ONLY works when equipped in OFFHAND to prevent accidental triggers
        if (offhand.getItem() instanceof MysticTotemItem) {
            if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                ItemStack updated = MysticTotemItem.tryToggleCurseOnBodyStack(serverPlayer, offhand, stack, this.blockPosition());
                if (updated != null) {
                    setBodyStack(updated);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (held.getItem() instanceof MysticTotemItem) {
            return InteractionResult.PASS;
        }

        if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (!att.hasBody()) {
                if (serverPlayer.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
                    serverPlayer.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
                if (BodyLogicHandler.isBlackHoleEjecting(serverPlayer)) {
                    return InteractionResult.FAIL;
                }
                stopGroundEggSound(serverPlayer.serverLevel());
                BodyLogicHandler.enterBody(serverPlayer, stack.copy());
                this.discard();
                return InteractionResult.SUCCESS;
            } else {
                stopGroundEggSound(serverPlayer.serverLevel());
                serverPlayer.getInventory().placeItemBackInInventory(stack.copy());
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
                this.discard();
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private void stopGroundEggSound(ServerLevel srvLevel) {
        ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                SoundEvents.BEE_LOOP.getLocation(),
                SoundSource.PLAYERS
        );
        for (ServerPlayer listener : srvLevel.players()) {
            if (listener.distanceToSqr(this) <= 1024.0) {
                listener.connection.send(stopPlayers);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("BodyStack")) {
            setBodyStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("BodyStack")));
        }
        if (tag.hasUUID("OwnerUUID")) {
            setOwnerUUID(tag.getUUID("OwnerUUID"));
        }
        if (tag.contains("PoseVariant")) {
            setPoseVariant(tag.getInt("PoseVariant"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = getBodyStack();
        if (!stack.isEmpty()) {
            tag.put("BodyStack", stack.save(this.registryAccess()));
        }
        UUID owner = getOwnerUUID();
        if (owner != null) {
            tag.putUUID("OwnerUUID", owner);
        }
        tag.putInt("PoseVariant", getPoseVariant());
    }
}
