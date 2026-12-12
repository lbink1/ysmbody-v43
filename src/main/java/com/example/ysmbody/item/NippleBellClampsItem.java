package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class NippleBellClampsItem extends Item {
    public static final int INITIAL_CHANCE = 2;
    public static final int MAX_CHANCE = 20;

    public NippleBellClampsItem(Properties properties) {
        super(properties);
    }

    public static int getCurrentChance(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return INITIAL_CHANCE;
        Integer val = stack.get(YsmBodyMod.BELL_CHANCE.get());
        return val == null ? INITIAL_CHANCE : Math.max(INITIAL_CHANCE, Math.min(MAX_CHANCE, val));
    }

    public static void setCurrentChance(ItemStack stack, int chance) {
        if (stack == null || stack.isEmpty()) return;
        stack.set(YsmBodyMod.BELL_CHANCE.get(), Math.max(INITIAL_CHANCE, Math.min(MAX_CHANCE, chance)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.nipple_bell_clamps_hint").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.ysmbody.bell_chance", getCurrentChance(stack)).withStyle(ChatFormatting.AQUA));
    }
}
