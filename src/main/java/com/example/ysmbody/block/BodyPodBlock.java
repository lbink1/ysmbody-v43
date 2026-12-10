package com.example.ysmbody.block;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.PodSeatEntity;
import com.example.ysmbody.item.BodyShellItem;
import com.example.ysmbody.item.CabinetKeyItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class BodyPodBlock extends Block implements EntityBlock {
    public enum PodType { CABINET, BRAINWASH }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty BACK = BooleanProperty.create("back");
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private final PodType podType;

    private static final VoxelShape FULL_SHAPE = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape FRONT_UPPER_NORTH = Block.box(0, 0, 6, 16, 16, 16);
    private static final VoxelShape FRONT_UPPER_SOUTH = Block.box(0, 0, 0, 16, 16, 10);
    private static final VoxelShape FRONT_UPPER_WEST  = Block.box(6, 0, 0, 16, 16, 16);
    private static final VoxelShape FRONT_UPPER_EAST  = Block.box(0, 0, 0, 10, 16, 16);

    public BodyPodBlock(Properties properties, PodType podType) {
        super(properties);
        this.podType = podType;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(BACK, false)
                .setValue(OPEN, false));
    }

    public PodType getPodType() {
        return podType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, BACK, OPEN);
    }

    public static BlockPos getBasePos(BlockPos pos, BlockState state) {
        BlockPos p = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (state.getValue(BACK)) {
            p = p.relative(state.getValue(FACING));
        }
        return p;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER && !state.getValue(BACK)) {
            return switch (state.getValue(FACING)) {
                case SOUTH -> FRONT_UPPER_SOUTH;
                case WEST -> FRONT_UPPER_WEST;
                case EAST -> FRONT_UPPER_EAST;
                default -> FRONT_UPPER_NORTH;
            };
        }
        return FULL_SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        Direction facing = context.getHorizontalDirection().getOpposite();
        Direction backDir = facing.getOpposite();
        BlockPos backPos = pos.relative(backDir);

        if (pos.getY() < level.getMaxBuildHeight() - 1
                && level.getBlockState(pos.above()).canBeReplaced(context)
                && level.getBlockState(backPos).canBeReplaced(context)
                && level.getBlockState(backPos.above()).canBeReplaced(context)) {
            return this.defaultBlockState()
                    .setValue(FACING, facing)
                    .setValue(HALF, DoubleBlockHalf.LOWER)
                    .setValue(BACK, false)
                    .setValue(OPEN, false);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Direction backDir = state.getValue(FACING).getOpposite();
        BlockPos backPos = pos.relative(backDir);
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER).setValue(BACK, false), 3);
        level.setBlock(backPos, state.setValue(HALF, DoubleBlockHalf.LOWER).setValue(BACK, true), 3);
        level.setBlock(backPos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER).setValue(BACK, true), 3);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos basePos = getBasePos(pos, state);
            Direction backDir = state.getValue(FACING).getOpposite();
            BlockPos backPos = basePos.relative(backDir);

            if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe) {
                if (podBe.isTrainingActive()) {
                    podBe.stopTraining(false);
                }
                if (!podBe.getStoredBody().isEmpty()) {
                    popResource(level, basePos, podBe.getStoredBody().copy());
                }
            }
            for (PodSeatEntity seat : level.getEntitiesOfClass(PodSeatEntity.class, new AABB(basePos).inflate(1.2))) {
                if (basePos.equals(seat.getPodPos())) {
                    seat.ejectPassengers();
                    seat.discard();
                }
            }

            BlockPos[] allParts = new BlockPos[]{basePos, basePos.above(), backPos, backPos.above()};
            for (BlockPos part : allParts) {
                if (!part.equals(pos) && level.getBlockState(part).is(this)) {
                    level.setBlock(part, Blocks.AIR.defaultBlockState(), 35);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    public static boolean isPodOccupiedByPlayer(Level level, BlockPos basePos) {
        for (PodSeatEntity seat : level.getEntitiesOfClass(PodSeatEntity.class, new AABB(basePos).inflate(1.2))) {
            if (basePos.equals(seat.getPodPos()) && seat.isAlive()) {
                if (!seat.getPassengers().isEmpty()) {
                    return true;
                } else if (!level.isClientSide) {
                    // 清理因中途退出遗留的空座椅实体
                    seat.discard();
                }
            }
        }
        return false;
    }

    public static boolean seatPlayerInPod(Level level, BlockPos basePos, BlockState baseState, ServerPlayer player) {
        if (isPodOccupiedByPlayer(level, basePos)) return false;
        Direction facing = baseState.getValue(FACING);
        // 入舱前清除虚弱期残留的下蹲标志，并设置短暂防误下马保护，防止蹲姿进舱瞬间被直接弹飞卡死
        player.setShiftKeyDown(false);
        player.setPose(net.minecraft.world.entity.Pose.STANDING);
        player.getPersistentData().putLong("YsmPodMountGraceUntil", level.getGameTime() + 6L);
        PodSeatEntity seat = new PodSeatEntity(level, basePos, facing);
        level.addFreshEntity(seat);
        player.startRiding(seat, true);
        return true;
    }

    public static boolean tryStoreBody(Level level, BlockPos clickedPos, BlockState state, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof BodyShellItem)) return false;
        BlockPos basePos = getBasePos(clickedPos, state);
        if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe
                && podBe.getStoredBody().isEmpty()
                && !isPodOccupiedByPlayer(level, basePos)) {
            if (!level.isClientSide) {
                podBe.setStoredBody(stack.copyWithCount(1));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, basePos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return true;
        }
        return false;
    }

    public static void setDoorOpen(Level level, BlockPos basePos, BlockState baseState, boolean nextOpen) {
        if (!(baseState.getBlock() instanceof BodyPodBlock block)) return;
        Direction backDir = baseState.getValue(FACING).getOpposite();
        BlockPos backPos = basePos.relative(backDir);
        BlockPos[] allParts = new BlockPos[]{basePos, basePos.above(), backPos, backPos.above()};
        for (BlockPos p : allParts) {
            BlockState st = level.getBlockState(p);
            if (st.is(block) && st.getValue(OPEN) != nextOpen) {
                int flags = p.equals(basePos) ? Block.UPDATE_CLIENTS : (Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(p, st.setValue(OPEN, nextOpen), flags);
            }
        }
        level.playSound(null, basePos,
                nextOpen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 1.0f, 1.1f);
    }

    private void toggleDoor(Level level, BlockPos basePos, BlockState baseState) {
        boolean nextOpen = !baseState.getValue(OPEN);
        setDoorOpen(level, basePos, baseState, nextOpen);
    }

    private static boolean isForcedSneaking(Player player) {
        if (player == null) return false;
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) return true;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        return att.getPostTrainWeakTicks() > 0;
    }

    public static boolean playerHoldsMatchingKey(Player player, BodyPodBlockEntity podBe) {
        if (player == null || podBe == null || !podBe.isCabinetLocked()) return true;
        String lockId = podBe.getLockKeyId();
        return CabinetKeyItem.matchesKey(player.getMainHandItem(), lockId)
                || CabinetKeyItem.matchesKey(player.getOffhandItem(), lockId);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockPos basePos = getBasePos(pos, state);
        BlockState baseState = level.getBlockState(basePos);
        if (stack.is(YsmBodyMod.CABINET_KEY.get()) && this.podType == PodType.CABINET
                && level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe) {
            if (!level.isClientSide) {
                if (!podBe.isCabinetLocked()) {
                    String keyId = CabinetKeyItem.getOrCreateKeyId(stack);
                    podBe.setLockKeyId(keyId);
                    if (baseState.getValue(OPEN)) {
                        setDoorOpen(level, basePos, baseState, false);
                    }
                    level.playSound(null, basePos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.85f);
                    player.displayClientMessage(Component.literal("§a已使用钥匙为该身体展示柜上锁"), true);
                } else if (CabinetKeyItem.matchesKey(stack, podBe.getLockKeyId())) {
                    podBe.setLockKeyId("");
                    level.playSound(null, basePos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.25f);
                    player.displayClientMessage(Component.literal("§e已使用钥匙解锁该身体展示柜"), true);
                } else {
                    level.playSound(null, basePos, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.9f, 0.7f);
                    player.displayClientMessage(Component.literal("§c钥匙不匹配，无法解锁该身体展示柜！"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe && podBe.isCabinetLocked()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§c该身体展示柜已上锁，请使用对应钥匙解锁！"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        boolean manualSneak = player.isShiftKeyDown() && !isForcedSneaking(player);
        if (manualSneak && tryStoreBody(level, pos, state, player, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos basePos = getBasePos(pos, state);
        BlockState baseState = level.getBlockState(basePos);
        if (!(baseState.getBlock() instanceof BodyPodBlock)) {
            return InteractionResult.PASS;
        }
        if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe && podBe.isCabinetLocked()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§c该身体展示柜已上锁，请使用对应钥匙解锁！"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        boolean isOpen = baseState.getValue(OPEN);
        // 高潮或调教后虚弱导致的强制下蹲不会阻挡右键进入洗脑舱/展示柜
        boolean manualSneak = player.isShiftKeyDown() && !isForcedSneaking(player);

        if (manualSneak) {
            if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe && !podBe.getStoredBody().isEmpty()) {
                if (!level.isClientSide) {
                    ItemStack extracted = podBe.extractStoredBody();
                    if (!player.getInventory().add(extracted)) {
                        player.drop(extracted, false);
                    }
                    level.playSound(null, basePos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                toggleDoor(level, basePos, baseState);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (!isOpen) {
                if (serverPlayer.getVehicle() instanceof PodSeatEntity seat && seat.getPodPos().equals(basePos)
                        && level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe
                        && podBe.isLocked() && podBe.isTrainingActive()) {
                    podBe.handleStruggle(serverPlayer);
                    return InteractionResult.FAIL;
                }
                toggleDoor(level, basePos, baseState);
                return InteractionResult.SUCCESS;
            }

            if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe) {
                PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
                boolean hasStoredBody = !podBe.getStoredBody().isEmpty();
                boolean occupied = isPodOccupiedByPlayer(level, basePos);

                if (!att.hasBody() && hasStoredBody && !occupied) {
                    if (serverPlayer.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
                        serverPlayer.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
                        return InteractionResult.FAIL;
                    }
                    if (BodyLogicHandler.isBlackHoleEjecting(serverPlayer)) {
                        return InteractionResult.FAIL;
                    }
                    ItemStack body = podBe.extractStoredBody();
                    BodyLogicHandler.enterBody(serverPlayer, body);
                    seatPlayerInPod(level, basePos, baseState, serverPlayer);
                    return InteractionResult.SUCCESS;
                } else if (att.hasBody() && !hasStoredBody && !occupied) {
                    seatPlayerInPod(level, basePos, baseState, serverPlayer);
                    return InteractionResult.SUCCESS;
                }
            }

            toggleDoor(level, basePos, baseState);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return (state.getValue(HALF) == DoubleBlockHalf.LOWER && !state.getValue(BACK))
                ? new BodyPodBlockEntity(pos, state)
                : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER || state.getValue(BACK)) return null;
        return (lvl, p, st, be) -> {
            if (be instanceof BodyPodBlockEntity podBe) {
                BodyPodBlockEntity.tick(lvl, p, st, podBe);
            }
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
