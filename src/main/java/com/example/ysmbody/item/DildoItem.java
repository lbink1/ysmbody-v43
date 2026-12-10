package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DildoItem extends Item {
    public DildoItem(Properties properties) {
        super(properties);
    }

    public static int getCurrentChance(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 2;
        Integer val = stack.get(YsmBodyMod.DILDO_CHANCE.get());
        return val == null ? 2 : Math.max(2, Math.min(100, val));
    }

    public static void setCurrentChance(ItemStack stack, int chance) {
        if (stack == null || stack.isEmpty()) return;
        stack.set(YsmBodyMod.DILDO_CHANCE.get(), Math.max(2, Math.min(100, chance)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.dildo_hint").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.ysmbody.dildo_chance", getCurrentChance(stack)).withStyle(ChatFormatting.AQUA));
    }
}
