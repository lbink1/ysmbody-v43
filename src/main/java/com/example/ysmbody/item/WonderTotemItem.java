package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class WonderTotemItem extends Item {
    public WonderTotemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (!level.isClientSide) {
                stack.shrink(1);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 1.2F);
                player.displayClientMessage(Component.literal("§7旧版未绑定图腾已消散"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            tooltip.add(Component.literal("§c[旧版图腾 - 已失效]"));
            tooltip.add(Component.literal("§7右键后直接消失"));
        }
    }
}
