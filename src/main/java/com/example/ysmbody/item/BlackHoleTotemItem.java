package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.logic.BodyLogicHandler;
import com.example.ysmbody.network.OpenBlackHoleTotemPayload;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class BlackHoleTotemItem extends Item {
    // Default: Small range (1 = 5 blocks), Medium strength (2 = old gravity) -> 12
    public static final int DEFAULT_MODE = 12;

    public static void playBlackHoleTotemSound(ServerPlayer user) {
        if (user == null) return;
        // 深渊引力坍缩的渗人短促重低音
        user.level().playSound(null, user.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 0.95F, 0.52F);
        user.level().playSound(null, user.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 0.58F);
        user.level().playSound(null, user.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 0.90F, 0.50F);
    }

    public BlackHoleTotemItem(Properties properties) {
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

    public static int encodeMode(int rangeTier, int strengthTier) {
        int r = Math.max(1, Math.min(4, rangeTier));
        int s = Math.max(1, Math.min(6, strengthTier));
        return r * 10 + s;
    }

    public static int normalizeMode(int rawMode) {
        if (rawMode <= 0) return DEFAULT_MODE;
        // Backward compatibility with legacy 1..5 modes
        if (rawMode <= 5) {
            return switch (rawMode) {
                case 1 -> 12; // old small gravity -> Small + Medium
                case 2 -> 14; // old small black hole -> Small + Very Strong
                case 3 -> 22; // old large gravity -> Medium + Medium
                case 4 -> 24; // old large black hole -> Medium + Very Strong
                case 5 -> 34; // old mega black hole -> Large + Very Strong
                default -> DEFAULT_MODE;
            };
        }
        int r = Math.max(1, Math.min(4, rawMode / 10));
        int s = Math.max(1, Math.min(6, rawMode % 10));
        return r * 10 + s;
    }

    public static int getRangeTier(int mode) {
        if (mode <= 0) return 0;
        return normalizeMode(mode) / 10;
    }

    public static int getStrengthTier(int mode) {
        if (mode <= 0) return 0;
        return normalizeMode(mode) % 10;
    }

    public static int getTotemMode(ItemStack totemStack) {
        if (totemStack == null || totemStack.isEmpty()) return DEFAULT_MODE;
        int m = totemStack.getOrDefault(YsmBodyMod.BLACK_HOLE_TOTEM_MODE.get(), DEFAULT_MODE);
        return normalizeMode(m);
    }

    public static void setTotemMode(ItemStack totemStack, int mode) {
        totemStack.set(YsmBodyMod.BLACK_HOLE_TOTEM_MODE.get(), normalizeMode(mode));
    }

    public static String getRangeLabel(int rangeTier) {
        return switch (rangeTier) {
            case 2 -> "中范围";
            case 3 -> "大范围";
            case 4 -> "超大范围";
            default -> "小范围";
        };
    }

    public static String getStrengthLabel(int strengthTier) {
        return switch (strengthTier) {
            case 1 -> "弱吸力";
            case 2 -> "中吸力";
            case 3 -> "强吸力";
            case 4 -> "极强吸力";
            case 5 -> "黑洞";
            case 6 -> "超级黑洞";
            default -> "中吸力";
        };
    }

    public static void updateTotemDisplayName(ItemStack totemStack, TotemBindingData binding) {
        int mode = getTotemMode(totemStack);
        int rangeTier = getRangeTier(mode);
        int strengthTier = getStrengthTier(mode);
        Component modeComp = Component.literal(getRangeLabel(rangeTier) + "·" + getStrengthLabel(strengthTier));
        ChatFormatting color = switch (strengthTier) {
            case 6 -> ChatFormatting.RED;
            case 5 -> ChatFormatting.DARK_RED;
            case 4 -> ChatFormatting.DARK_PURPLE;
            default -> ChatFormatting.LIGHT_PURPLE;
        };
        if (binding != null && binding.isBound()) {
            totemStack.set(DataComponents.CUSTOM_NAME,
                    Component.translatable("item.ysmbody.black_hole_totem.bound", modeComp, binding.boundBodyLabel())
                            .withStyle(color));
        } else {
            totemStack.set(DataComponents.CUSTOM_NAME,
                    Component.translatable("item.ysmbody.black_hole_totem.unbound_mode", modeComp)
                            .withStyle(color));
        }
    }

    public static ItemStack tryToggleBlackHoleOnBodyStack(ServerPlayer user, ItemStack totemStack, ItemStack bodyStack) {
        if (totemStack == null || !totemStack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get())) return null;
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

        String bodyUuid = contents.ensureUuid();
        int mode = getTotemMode(totemStack);

        if (!totemIsBound) {
            if (contents.blackHoleActive()) {
                return null;
            }
            String bodyLabel = contents.getEffectiveOverheadName() + " - " + contents.modelDisplayName();
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withBlackHoleMode(mode));

            TotemBindingData newBinding = new TotemBindingData(bodyUuid, bodyLabel);
            totemStack.set(YsmBodyMod.TOTEM_BINDING.get(), newBinding);
            updateTotemDisplayName(totemStack, newBinding);
            playBlackHoleTotemSound(user);
            return updatedBody;
        } else {
            if (!totemData.boundBodyUuid().equals(bodyUuid)) {
                if (!isNewTotem) {
                    user.displayClientMessage(Component.literal("§e该旧版图腾仅能解除已绑定身体（" + totemData.boundBodyLabel() + "）上的原诅咒"), true);
                }
                return null;
            }
            ItemStack updatedBody = bodyStack.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withBlackHoleMode(0));

            if (!isNewTotem) {
                totemStack.shrink(1);
                user.displayClientMessage(Component.literal("§a已解除旧版黑洞效果，该旧图腾已消耗"), true);
            } else {
                totemStack.remove(YsmBodyMod.TOTEM_BINDING.get());
                updateTotemDisplayName(totemStack, null);
            }
            playBlackHoleTotemSound(user);
            return updatedBody;
        }
    }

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
                ItemStack updated = tryToggleBlackHoleOnBodyStack(serverUser, stack, att.getEquippedBody());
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
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (!isBoundTotem(stack)) {
                vanishUnboundLegacyTotem(player, stack);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (hand == InteractionHand.MAIN_HAND) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal("§e请将已绑定的旧版图腾放在副手对目标身体使用以解除原诅咒"), true);
                }
                return InteractionResultHolder.fail(stack);
            }
        }

        // 正手右键：打开黑洞图腾参数调整 UI（吸力 6 档 + 范围 4 档）
        if (hand == InteractionHand.MAIN_HAND) {
            if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
                int curMode = getTotemMode(stack);
                PacketDistributor.sendToPlayer(serverUser, new OpenBlackHoleTotemPayload(true, curMode));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // 副手：保留原有的绑定/解绑身体逻辑
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(YsmBodyMod.BODY_SHELL.get())) {
            if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
                ItemStack updated = tryToggleBlackHoleOnBodyStack(serverUser, stack, mainHand);
                if (updated != null) {
                    serverUser.setItemInHand(InteractionHand.MAIN_HAND, updated);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverUser) {
            if (serverUser.isShiftKeyDown()) {
                PlayerBodyAttachment att = serverUser.getData(YsmBodyMod.PLAYER_BODY);
                if (att.hasBody()) {
                    ItemStack updated = tryToggleBlackHoleOnBodyStack(serverUser, stack, att.getEquippedBody());
                    if (updated != null) {
                        att.setEquippedBody(updated);
                        BodyLogicHandler.syncPlayerState(serverUser);
                        return InteractionResultHolder.sidedSuccess(stack, false);
                    }
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!YsmBodyMod.isValidNewTotem(stack)) {
            if (isBoundTotem(stack)) {
                tooltip.add(Component.literal("§e[旧版图腾 - 一次性解除道具]"));
                tooltip.add(Component.literal("§7副手对已绑定身体使用可解除原效果并消耗"));
            } else {
                tooltip.add(Component.literal("§c[旧版图腾 - 已失效]"));
                tooltip.add(Component.literal("§7右键后直接消失"));
            }
        }
    }
}
