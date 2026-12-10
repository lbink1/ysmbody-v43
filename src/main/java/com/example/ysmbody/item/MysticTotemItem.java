package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class MysticTotemItem extends Item {
    public MysticTotemItem(Properties properties) {
        super(properties);
    }

    private static boolean isBoundTotem(ItemStack stack) {
        TotemBindingData data = stack.get(YsmBodyMod.TOTEM_BINDING.get());
        return data != null && data.isBound();
    }

    private static void vanishUnboundLegacyTotem(Player player, ItemStack stack) {
        if (!player.level().isClientSide) {
            stack.shrink(1);
            player.level().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 1.2F);
            player.displayClientMessage(Component.literal("§7旧版未绑定图腾已消散"), true);
        }
    }

    public static ItemStack tryToggleCurseOnBodyStack(ServerPlayer user, ItemStack totemStack, ItemStack bodyStack, BlockPos soundPos) {
        if (totemStack == null || !totemStack.is(YsmBodyMod.MYSTIC_TOTEM.get())) return null;
        boolean isNewTotem = YsmBodyMod.isValidNewTotem(totemStack);
        TotemBindingData totemData = totemStack.get(YsmBodyMod.TOTEM_BINDING.get());
        boolean totemIsBound = totemData != null && totemData.isBound();

        if (!isNewTotem && !totemIsBound) {
            vanishUnboundLegacyTotem(user, totemStack);
            return null;
        }

        if (bodyStack == null || bodyStack.isEmpty()) return null;
        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.hollowBody()) return null;

        if (!totemIsBound) {
            if (contents.bindingCursed()) {
                return null;
            }
            String bodyLabel = contents.getEffectiveOverheadName() + " - " + contents.modelDisplayName();
            BodyContents cursedContents = contents.withBindingCursed(true);
            String bodyUuid = cursedContents.bodyUuid();
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), cursedContents);

            totemStack.set(YsmBodyMod.TOTEM_BINDING.get(), new TotemBindingData(bodyUuid, bodyLabel));
            totemStack.set(DataComponents.CUSTOM_NAME,
                    Component.translatable("item.ysmbody.mystic_totem.bound", bodyLabel).withStyle(ChatFormatting.DARK_PURPLE));

            playEerieSounds(user.level(), soundPos);
            return updatedBody;
        } else {
            String bodyUuid = contents.ensureUuid();
            if (!totemData.boundBodyUuid().equals(bodyUuid)) {
                if (!isNewTotem) {
                    user.displayClientMessage(Component.literal("§e该旧版图腾仅能解除已绑定身体（" + totemData.boundBodyLabel() + "）上的原诅咒"), true);
                }
                return null;
            }
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withBindingCursed(false));

            if (!isNewTotem) {
                totemStack.shrink(1);
                user.displayClientMessage(Component.literal("§a已解除旧版绑定诅咒，该旧图腾已消耗"), true);
            } else {
                totemStack.remove(YsmBodyMod.TOTEM_BINDING.get());
                totemStack.remove(DataComponents.CUSTOM_NAME);
            }

            playEerieSounds(user.level(), soundPos);
            return updatedBody;
        }
    }

    // Only works when equipped in OFFHAND (InteractionHand.OFF_HAND)
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (!isBoundTotem(stack)) {
                vanishUnboundLegacyTotem(player, stack);
                return InteractionResult.sidedSuccess(player.level().isClientSide);
            }
            if (hand != InteractionHand.OFF_HAND) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage(Component.literal("§e请将已绑定的旧版图腾放在副手对目标身体使用以解除原诅咒"), true);
                }
                return InteractionResult.FAIL;
            }
        }

        if (target instanceof com.example.ysmbody.entity.HollowBodyEntity) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResult.PASS;
        }
        if (target instanceof ServerPlayer targetPlayer && player instanceof ServerPlayer serverUser) {
            PlayerBodyAttachment att = targetPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack updated = tryToggleCurseOnBodyStack(serverUser, stack, att.getEquippedBody(), targetPlayer.blockPosition());
                if (updated != null) {
                    att.setEquippedBody(updated);
                    BodyLogicHandler.syncPlayerState(targetPlayer);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    // Sneak + right-click air ONLY works when equipped in OFFHAND (InteractionHand.OFF_HAND)
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (!isBoundTotem(stack)) {
                vanishUnboundLegacyTotem(player, stack);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (hand != InteractionHand.OFF_HAND) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal("§e请将已绑定的旧版图腾放在副手对目标身体使用以解除原诅咒"), true);
                }
                return InteractionResultHolder.fail(stack);
            }
        }

        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(YsmBodyMod.BODY_SHELL.get())) {
            if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
                ItemStack updated = tryToggleCurseOnBodyStack(serverUser, stack, mainHand, serverUser.blockPosition());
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
                    ItemStack updated = tryToggleCurseOnBodyStack(serverUser, stack, att.getEquippedBody(), serverUser.blockPosition());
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

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (isBoundTotem(stack)) {
                tooltip.add(Component.literal("§e[旧版图腾 - 一次性解除道具]"));
                tooltip.add(Component.literal("§7副手对已绑定身体使用可解除原诅咒并消耗"));
            } else {
                tooltip.add(Component.literal("§c[旧版图腾 - 已失效]"));
                tooltip.add(Component.literal("§7右键后直接消失"));
            }
        }
    }

    public static void playEerieSounds(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1.3F, 0.55F);
        level.playSound(null, pos, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.75F, 0.5F);
    }
}
