package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

public class HolyWaterItem extends Item {
    public HolyWaterItem(Properties properties) {
        super(properties);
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
            PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    String bodyUuid = contents.bodyUuid();
                    BodyContents purified = contents
                            .withBindingCursed(false)
                            .withBlackHoleMode(0)
                            .withLewdSpeechActive(false);
                    ItemStack updatedBody = body.copy();
                    updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), purified);
                    att.setEquippedBody(updatedBody);
                    // 立即解除调教冷却期的灵魂绑定（余韵期）与虚弱期
                    if (att.getPostTrainAfterglowTicks() > 0 || att.getPostTrainWeakTicks() > 0) {
                        att.setPostTrainAfterglowTicks(0);
                        att.setPostTrainWeakTicks(0);
                        BodyLogicHandler.syncPostTrainState(serverPlayer);
                    }
                    BodyLogicHandler.syncPlayerState(serverPlayer);

                    if (bodyUuid != null && !bodyUuid.isBlank()) {
                        BodyLogicHandler.unbindAllTotemsForBody(serverPlayer.server, bodyUuid);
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
                    serverPlayer.displayClientMessage(Component.literal("§b圣水净化了这具身体上的束缚与异常效果！"), true);
                }
            } else {
                serverPlayer.displayClientMessage(Component.literal("§7当前未穿戴身体，圣水没有产生效果"), true);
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
        // 不显示提及图腾的介绍
    }
}
