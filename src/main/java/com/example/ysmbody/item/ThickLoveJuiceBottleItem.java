package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ThickLoveJuiceBottleItem extends LoveJuiceBottleItem {
    public ThickLoveJuiceBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        String raw = getRawLabel(stack);
        List<String> sources = parseSources(raw);
        if (sources.size() == 1) {
            return Component.literal(sources.get(0) + "的浓厚淫水");
        }
        if (sources.size() >= 2) {
            return Component.literal(String.join("与", sources) + "的混合浓厚淫水");
        }
        return Component.literal("浓厚淫水");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.thick_love_juice_hint").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
