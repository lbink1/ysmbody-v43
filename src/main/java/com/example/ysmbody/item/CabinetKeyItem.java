package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.UUID;

public class CabinetKeyItem extends Item {
    public CabinetKeyItem(Properties properties) {
        super(properties);
    }

    public static String getKeyId(ItemStack stack) {
        if (stack == null || !stack.is(YsmBodyMod.CABINET_KEY.get())) return "";
        String id = stack.get(YsmBodyMod.CABINET_KEY_ID.get());
        return id == null ? "" : id;
    }

    public static String getOrCreateKeyId(ItemStack stack) {
        String existing = getKeyId(stack);
        if (!existing.isEmpty()) return existing;
        String fresh = UUID.randomUUID().toString();
        stack.set(YsmBodyMod.CABINET_KEY_ID.get(), fresh);
        return fresh;
    }

    public static boolean matchesKey(ItemStack stack, String lockKeyId) {
        if (lockKeyId == null || lockKeyId.isEmpty()) return false;
        return lockKeyId.equals(getKeyId(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = getKeyId(stack);
        if (id.isEmpty()) {
            tooltip.add(Component.literal("§7未绑定（右键身体展示柜上锁并绑定）"));
        } else {
            String shortId = id.length() >= 8 ? id.substring(0, 8).toUpperCase() : id.toUpperCase();
            tooltip.add(Component.literal("§6钥匙编号: §e" + shortId));
            tooltip.add(Component.literal("§7可同时绑定并开闭多个身体展示柜"));
        }
    }
}
