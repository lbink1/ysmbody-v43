package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.UUID;

public class ChastityKeyItem extends Item {
    public ChastityKeyItem(Properties properties) {
        super(properties);
    }

    public static String getKeyId(ItemStack stack) {
        if (stack == null || !stack.is(YsmBodyMod.CHASTITY_KEY.get())) return "";
        String id = stack.get(YsmBodyMod.CHASTITY_KEY_ID.get());
        return id == null ? "" : id;
    }

    public static String getOrCreateKeyId(ItemStack stack) {
        String existing = getKeyId(stack);
        if (!existing.isEmpty()) return existing;
        String fresh = UUID.randomUUID().toString();
        stack.set(YsmBodyMod.CHASTITY_KEY_ID.get(), fresh);
        return fresh;
    }

    public static boolean canUseWithLock(ItemStack keyStack, String lockKeyId) {
        if (keyStack == null || !keyStack.is(YsmBodyMod.CHASTITY_KEY.get())) return false;
        if (lockKeyId == null || lockKeyId.isEmpty()) return true;
        String kId = getKeyId(keyStack);
        return kId.isEmpty() || kId.equals(lockKeyId);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = getKeyId(stack);
        if (id.isEmpty()) {
            tooltip.add(Component.literal("§7通用/未绑定贞操带钥匙（首次上锁/解锁后将绑定对应粉色贞操带）"));
        } else {
            String shortId = id.length() >= 8 ? id.substring(0, 8).toUpperCase() : id.toUpperCase();
            tooltip.add(Component.literal("§d贞操带钥匙编号: §f" + shortId));
        }
        tooltip.add(Component.translatable("tooltip.ysmbody.chastity_key_hint").withStyle(ChatFormatting.GOLD));
    }
}
