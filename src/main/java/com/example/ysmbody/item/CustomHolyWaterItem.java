package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class CustomHolyWaterItem extends HolyWaterItem {
    public CustomHolyWaterItem(Properties properties) {
        super(properties);
    }

    public static String getOwnerName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        String owner = stack.get(YsmBodyMod.LOVE_JUICE_OWNER.get());
        return owner == null ? "" : owner;
    }

    @Override
    public Component getName(ItemStack stack) {
        String owner = getOwnerName(stack);
        int up = getUpgradeType(stack);
        boolean highPurity = Boolean.TRUE.equals(stack.get(YsmBodyMod.HIGH_PURITY_JUICE.get()));
        String base = (highPurity ? "§d[高纯度] " : "") + (owner.isBlank() ? "圣水" : (owner + "的圣水"));
        if (up == 1) {
            return Component.literal(base + " (延长)");
        } else if (up == 2) {
            return Component.literal(base + " II");
        }
        return Component.literal(base);
    }
}
