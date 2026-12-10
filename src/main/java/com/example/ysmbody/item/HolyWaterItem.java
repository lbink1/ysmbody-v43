package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class HolyWaterItem extends Item {
    public HolyWaterItem(Properties properties) {
        super(properties);
    }

    public static int getUpgradeType(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        Integer val = stack.get(YsmBodyMod.HOLY_WATER_UPGRADE.get());
        return val == null ? 0 : val;
    }

    @Override
    public Component getName(ItemStack stack) {
        int up = getUpgradeType(stack);
        if (up == 1) {
            return Component.literal("圣水 (延长)");
        } else if (up == 2) {
            return Component.literal("圣水 II");
        }
        return super.getName(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getUpgradeType(stack) > 0 || super.isFoil(stack);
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
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            int upgrade = getUpgradeType(stack);
            boolean highPurity = Boolean.TRUE.equals(stack.get(YsmBodyMod.HIGH_PURITY_JUICE.get()));
            int durationTicks = (upgrade == 1) ? 2400 : 1200;
            int amplifier = (upgrade == 2) ? 1 : 0;
            if (highPurity) {
                durationTicks *= 2;
                amplifier = (amplifier + 1) * 2 - 1;
            }

            List<MobEffectInstance> toRemove = new ArrayList<>();
            for (MobEffectInstance active : serverPlayer.getActiveEffects()) {
                if (!active.getEffect().value().isBeneficial()
                        || active.is(YsmBodyMod.CLIMAX_EFFECT)
                        || active.is(YsmBodyMod.SOUL_BINDING_EFFECT)
                        || active.is(YsmBodyMod.BLOCKAGE_EFFECT)) {
                    toRemove.add(active);
                }
            }
            for (MobEffectInstance rem : toRemove) {
                serverPlayer.removeEffect(rem.getEffect());
            }

            serverPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, durationTicks, amplifier));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, durationTicks, amplifier));
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, durationTicks, amplifier));

            PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
            att.setHolyWaterUnlockTicks(1200);
            BodyLogicHandler.syncPostTrainState(serverPlayer);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    String bodyUuid = contents.bodyUuid();
                    BodyContents purified = contents
                            .withBindingCursed(false)
                            .withBlackHoleMode(0)
                            .withLewdSpeechActive(false)
                            .withPostTrainTimers(0L, 0L)
                            .withBodyEffects(0L, 0, 0L, 0);
                    ItemStack updatedBody = body.copy();
                    updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), purified);
                    att.setEquippedBody(updatedBody);
                    if (att.getPostTrainAfterglowTicks() > 0 || att.getPostTrainWeakTicks() > 0) {
                        att.setPostTrainAfterglowTicks(0);
                        att.setPostTrainWeakTicks(0);
                        BodyLogicHandler.syncPostTrainState(serverPlayer);
                    }
                    BodyLogicHandler.syncPlayerState(serverPlayer);

                    if (bodyUuid != null && !bodyUuid.isBlank()) {
                        BodyLogicHandler.unbindAllTotemsForBody(serverPlayer.server, bodyUuid);
                    }
                }
            }

            serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.85F, 1.35F);
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.2F);
            if (level instanceof ServerLevel srvLevel) {
                srvLevel.sendParticles(ParticleTypes.END_ROD,
                        serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(),
                        24, 0.45, 0.65, 0.45, 0.05);
            }
        }

        if (entity instanceof Player player) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return new ItemStack(Items.GLASS_BOTTLE);
                }
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!player.getInventory().add(bottle)) {
                    player.drop(bottle, false);
                }
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int upgrade = getUpgradeType(stack);
        boolean highPurity = Boolean.TRUE.equals(stack.get(YsmBodyMod.HIGH_PURITY_JUICE.get()));
        int lvNum = (upgrade == 2) ? 2 : 1;
        int mins = (upgrade == 1) ? 2 : 1;
        if (highPurity) {
            lvNum *= 2;
            mins *= 2;
            tooltip.add(Component.literal("§d[高纯度淫水炼制 · 时间与效果翻倍]"));
        }
        String lvStr = switch (lvNum) {
            case 2 -> "II";
            case 4 -> "IV";
            default -> "I";
        };
        String timeStr = String.format("%02d:00", mins);
        tooltip.add(Component.literal("§d生命恢复 " + lvStr + " (" + timeStr + ")"));
        tooltip.add(Component.literal("§d伤害吸收 " + lvStr + " (" + timeStr + ")"));
        tooltip.add(Component.literal("§d力量 " + lvStr + " (" + timeStr + ")"));
    }
}
