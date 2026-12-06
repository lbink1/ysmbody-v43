package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LewdTotemItem extends Item {
    public static void playLewdTotemSound(ServerPlayer user) {
        if (user == null) return;
        // 诡异魅惑又渗人的短促低语回响
        user.level().playSound(null, user.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 0.9F, 1.45F);
        user.level().playSound(null, user.blockPosition(), SoundEvents.ALLAY_DEATH, SoundSource.HOSTILE, 0.6F, 0.52F);
        user.level().playSound(null, user.blockPosition(), SoundEvents.SCULK_SHRIEKER_BREAK, SoundSource.HOSTILE, 0.55F, 0.65F);
    }

    public LewdTotemItem(Properties properties) {
        super(properties);
    }

    public static ItemStack tryToggleLewdOnBodyStack(ServerPlayer user, ItemStack totemStack, ItemStack bodyStack) {
        if (totemStack == null || !totemStack.is(YsmBodyMod.LEWD_TOTEM.get())) return null;
        if (bodyStack == null || bodyStack.isEmpty()) return null;
        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.hollowBody()) return null;

        String bodyUuid = contents.ensureUuid();
        TotemBindingData totemData = totemStack.get(YsmBodyMod.TOTEM_BINDING.get());
        boolean totemIsBound = totemData != null && totemData.isBound();

        if (!totemIsBound) {
            if (contents.lewdSpeechActive()) {
                return null;
            }
            String bodyLabel = contents.getEffectiveOverheadName() + " - " + contents.modelDisplayName();
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withLewdSpeechActive(true));

            totemStack.set(YsmBodyMod.TOTEM_BINDING.get(), new TotemBindingData(bodyUuid, bodyLabel));
            totemStack.set(DataComponents.CUSTOM_NAME,
                    Component.translatable("item.ysmbody.lewd_totem.bound", bodyLabel).withStyle(ChatFormatting.LIGHT_PURPLE));
            playLewdTotemSound(user);
            return updatedBody;
        } else {
            if (!totemData.boundBodyUuid().equals(bodyUuid)) {
                return null;
            }
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withLewdSpeechActive(false));

            totemStack.remove(YsmBodyMod.TOTEM_BINDING.get());
            totemStack.remove(DataComponents.CUSTOM_NAME);
            playLewdTotemSound(user);
            return updatedBody;
        }
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof com.example.ysmbody.entity.HollowBodyEntity) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResult.PASS;
        }
        if (target instanceof ServerPlayer targetPlayer && player instanceof ServerPlayer serverUser) {
            PlayerBodyAttachment att = targetPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack updated = tryToggleLewdOnBodyStack(serverUser, stack, att.getEquippedBody());
                if (updated != null) {
                    att.setEquippedBody(updated);
                    BodyLogicHandler.syncPlayerState(targetPlayer);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(YsmBodyMod.BODY_SHELL.get())) {
            if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
                ItemStack updated = tryToggleLewdOnBodyStack(serverUser, stack, mainHand);
                if (updated != null) {
                    serverUser.setItemInHand(InteractionHand.MAIN_HAND, updated);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
                PlayerBodyAttachment att = serverUser.getData(YsmBodyMod.PLAYER_BODY);
                if (att.hasBody()) {
                    ItemStack updated = tryToggleLewdOnBodyStack(serverUser, stack, att.getEquippedBody());
                    if (updated != null) {
                        att.setEquippedBody(updated);
                        BodyLogicHandler.syncPlayerState(serverUser);
                    }
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }
}
