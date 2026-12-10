package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DispelCharmItem extends Item {
    public DispelCharmItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ServerPlayer targetPlayer) || targetPlayer == player) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        PlayerBodyAttachment att = targetPlayer.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) {
            return InteractionResult.PASS;
        }
        ItemStack body = att.getEquippedBody();
        BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            return InteractionResult.PASS;
        }

        boolean inCharmSlot = !contents.charmSlot().isEmpty()
                && contents.charmSlot().getItem() instanceof AphrodisiacCharmItem c1 && c1.isForced();
        boolean inLegacySpecial = !inCharmSlot && !contents.specialSlot().isEmpty()
                && contents.specialSlot().getItem() instanceof AphrodisiacCharmItem c2 && c2.isForced();
        if (inCharmSlot || inLegacySpecial) {
            ItemStack ejected = inCharmSlot ? contents.charmSlot().copy() : contents.specialSlot().copy();
            ItemStack updatedBody = body.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), inCharmSlot
                    ? contents.withCharmSlot(ItemStack.EMPTY)
                    : contents.withSpecialSlot(ItemStack.EMPTY));
            att.setEquippedBody(updatedBody);
            BodyLogicHandler.syncPlayerState(targetPlayer);

            // Eject the forced charm out of the target's body into the world
            ItemEntity drop = new ItemEntity(
                    targetPlayer.level(),
                    targetPlayer.getX(),
                    targetPlayer.getY() + 0.85,
                    targetPlayer.getZ(),
                    ejected
            );
            drop.setDefaultPickUpDelay();
            targetPlayer.level().addFreshEntity(drop);

            targetPlayer.level().playSound(null, targetPlayer.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.35F);
            targetPlayer.level().playSound(null, targetPlayer.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9F, 0.8F);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.dispel_charm_hint").withStyle(ChatFormatting.AQUA));
    }
}
