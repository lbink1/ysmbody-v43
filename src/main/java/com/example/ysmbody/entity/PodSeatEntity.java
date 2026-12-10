package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class PodSeatEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_FACING_YAW =
            SynchedEntityData.defineId(PodSeatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<BlockPos> DATA_POD_POS =
            SynchedEntityData.defineId(PodSeatEntity.class, EntityDataSerializers.BLOCK_POS);

    public PodSeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setInvisible(true);
    }

    public PodSeatEntity(Level level, BlockPos podPos, Direction facing) {
        this(YsmBodyMod.POD_SEAT_ENTITY.get(), level);
        float yaw = facing.toYRot();
        this.entityData.set(DATA_FACING_YAW, yaw);
        this.entityData.set(DATA_POD_POS, podPos);
        this.setYRot(yaw);
        // 视角位于模型头部正前方空腔中，低头可完整看到自己的胸口、身体与双腿
        Direction backDir = facing.getOpposite();
        double ox = podPos.getX() + 0.5 + backDir.getStepX() * (4.5 / 16.0);
        double oy = podPos.getY() + (2.4 / 16.0);
        double oz = podPos.getZ() + 0.5 + backDir.getStepZ() * (4.5 / 16.0);
        this.setPos(ox, oy, oz);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FACING_YAW, 0.0F);
        builder.define(DATA_POD_POS, BlockPos.ZERO);
    }

    public float getFacingYaw() {
        return this.entityData.get(DATA_FACING_YAW);
    }

    public BlockPos getPodPos() {
        return this.entityData.get(DATA_POD_POS);
    }

    public boolean isLockedTraining() {
        if (this.level().getBlockEntity(getPodPos()) instanceof BodyPodBlockEntity podBe) {
            return podBe.isLocked() && podBe.isTrainingActive() && !podBe.getBlockState().getValue(BodyPodBlock.OPEN);
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (!this.isVehicle()) {
                this.discard();
                return;
            }
            BlockState state = this.level().getBlockState(getPodPos());
            if (!(state.getBlock() instanceof BodyPodBlock)) {
                this.ejectPassengers();
                this.discard();
            }
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, net.minecraft.world.entity.EntityDimensions dimensions, float partialTick) {
        // 抬高骑乘眼高至头部位置（比之前高 0.50 格），往下看可完整看到自己的整个身体与双腿
        return new Vec3(0.0, 0.05, 0.0);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Direction dir = Direction.fromYRot(getFacingYaw());
        BlockPos front = getPodPos().relative(dir);
        return new Vec3(front.getX() + 0.5, front.getY() + 0.1, front.getZ() + 0.5);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("PodPos")) {
            this.entityData.set(DATA_POD_POS, BlockPos.of(tag.getLong("PodPos")));
        }
        if (tag.contains("FacingYaw")) {
            this.entityData.set(DATA_FACING_YAW, tag.getFloat("FacingYaw"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("PodPos", getPodPos().asLong());
        tag.putFloat("FacingYaw", getFacingYaw());
    }
}
