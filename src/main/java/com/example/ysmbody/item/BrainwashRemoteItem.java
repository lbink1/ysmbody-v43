package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.data.BrainwashRemoteData;
import com.example.ysmbody.network.OpenBrainwashRemotePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class BrainwashRemoteItem extends Item {
    public BrainwashRemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockState state = level.getBlockState(clicked);
        Player player = context.getPlayer();
        if (player != null && state.getBlock() instanceof BodyPodBlock pod && pod.getPodType() == BodyPodBlock.PodType.BRAINWASH) {
            BlockPos basePos = BodyPodBlock.getBasePos(clicked, state);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                BrainwashRemoteData data = new BrainwashRemoteData(true, basePos.asLong(), level.dimension().location().toString());
                context.getItemInHand().set(YsmBodyMod.BRAINWASH_REMOTE_DATA.get(), data);
                sp.displayClientMessage(Component.literal("§d已绑定洗脑舱 (" + basePos.getX() + ", " + basePos.getY() + ", " + basePos.getZ() + ")"), true);
                level.playSound(null, basePos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BrainwashRemoteData data = stack.get(YsmBodyMod.BRAINWASH_REMOTE_DATA.get());
            if (data == null || !data.bound()) {
                sp.displayClientMessage(Component.literal("§c请先右键洗脑舱进行绑定！"), true);
                return InteractionResultHolder.fail(stack);
            }
            BlockPos podPos = data.getBlockPos();
            if (!level.dimension().location().toString().equals(data.dimension())
                    || !(level.getBlockEntity(podPos) instanceof BodyPodBlockEntity podBe)) {
                sp.displayClientMessage(Component.literal("§c目标洗脑舱未加载或不在当前维度！"), true);
                return InteractionResultHolder.fail(stack);
            }
            boolean isOpen = podBe.getBlockState().getValue(BodyPodBlock.OPEN);
            PacketDistributor.sendToPlayer(sp, new OpenBrainwashRemotePayload(
                    hand == InteractionHand.MAIN_HAND,
                    podPos.asLong(),
                    podBe.isLocked(),
                    podBe.isAutoStart(),
                    podBe.isTrainingActive(),
                    isOpen,
                    podBe.getTrainingDurationMinutes()
            ));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BrainwashRemoteData data = stack.get(YsmBodyMod.BRAINWASH_REMOTE_DATA.get());
        if (data != null && data.bound()) {
            BlockPos p = data.getBlockPos();
            tooltip.add(Component.literal("已绑定洗脑舱: (" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ")").withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("右键打开遥控面板控制上锁、自动/手动调教").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("右键洗脑舱以配对绑定").withStyle(ChatFormatting.YELLOW));
        }
    }
}
