package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.ChastityLockData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ChastityLockItem extends Item {
    public ChastityLockItem(Properties properties) {
        super(properties);
    }

    public static ChastityLockData getData(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(YsmBodyMod.CHASTITY_LOCK.get())) {
            return ChastityLockData.empty();
        }
        ChastityLockData d = stack.get(YsmBodyMod.CHASTITY_LOCK_DATA.get());
        return d == null ? ChastityLockData.empty() : d;
    }

    public static void setData(ItemStack stack, ChastityLockData data) {
        if (stack == null || stack.isEmpty()) return;
        stack.set(YsmBodyMod.CHASTITY_LOCK_DATA.get(), data == null ? ChastityLockData.empty() : data);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ChastityLockData d = getData(stack);
        int secs = d.storedClimaxTicks() / 20;
        tooltip.add(Component.translatable("tooltip.ysmbody.chastity_lock_hint").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(d.locked() ? "§c锁具状态: 已上锁（需贞操带钥匙解锁）" : "§a锁具状态: 未上锁（可自由穿脱；钥匙右键可上锁）"));
        tooltip.add(Component.literal("§d粉色贞操带已储存高潮: §f" + secs + "s §7(上限300s / 淫乱度Lv.23上限600s)").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (d.keyId() != null && !d.keyId().isEmpty()) {
            String shortId = d.keyId().length() >= 8 ? d.keyId().substring(0, 8).toUpperCase() : d.keyId().toUpperCase();
            tooltip.add(Component.literal("§d已绑定贞操带钥匙: §f" + shortId));
        } else {
            tooltip.add(Component.literal("§7未绑定钥匙（使用贞操带钥匙上锁/解锁时自动匹配/绑定）"));
        }
    }
}
