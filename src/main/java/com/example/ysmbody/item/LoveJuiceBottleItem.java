package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class LoveJuiceBottleItem extends Item {
    public static final String MIXED_SEP = "\u0000";

    public LoveJuiceBottleItem(Properties properties) {
        super(properties);
    }

    public static String getRawLabel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        String val = stack.get(YsmBodyMod.LOVE_JUICE_OWNER.get());
        return val == null ? "" : val;
    }

    public static List<String> parseSources(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) return out;
        if (raw.contains(MIXED_SEP)) {
            for (String part : raw.split(MIXED_SEP)) {
                if (part != null && !part.isBlank()) {
                    out.add(part);
                }
            }
        } else {
            out.add(raw);
        }
        return out;
    }

    public static String getOwnerName(ItemStack stack) {
        List<String> sources = parseSources(getRawLabel(stack));
        return sources.size() == 1 ? sources.get(0) : "";
    }

    public static boolean isPureSingleSource(ItemStack stack) {
        return parseSources(getRawLabel(stack)).size() == 1;
    }

    @Override
    public Component getName(ItemStack stack) {
        String raw = getRawLabel(stack);
        List<String> sources = parseSources(raw);
        if (sources.size() == 1) {
            boolean highPurity = Boolean.TRUE.equals(stack.get(YsmBodyMod.HIGH_PURITY_JUICE.get()));
            return Component.literal((highPurity ? "§d[高纯度] " : "") + sources.get(0) + "的淫水");
        }
        if (sources.size() >= 2) {
            return Component.literal(String.join("与", sources) + "的混合淫水");
        }
        return Component.literal("混合淫水");
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) {
                player.drop(bottle, false);
            }
        }
        return stack;
    }
}
