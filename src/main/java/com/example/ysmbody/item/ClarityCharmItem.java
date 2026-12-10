package com.example.ysmbody.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ClarityCharmItem extends Item {
    private final boolean blocksLewdnessGain;

    public ClarityCharmItem(boolean blocksLewdnessGain, Properties properties) {
        super(properties);
        this.blocksLewdnessGain = blocksLewdnessGain;
    }

    public boolean blocksLewdnessGain() {
        return blocksLewdnessGain;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (blocksLewdnessGain) {
            tooltip.add(Component.translatable("tooltip.ysmbody.lewdness_clarity_charm_hint").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.ysmbody.climax_clarity_charm_hint").withStyle(ChatFormatting.AQUA));
        }
    }
}
