package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
import com.example.ysmbody.network.OpenLewdnessTotemPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LewdnessTotemItem extends Item {
    private static final Map<UUID, Integer> PENDING_TARGET_ENTITY = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> PENDING_TARGET_MAINHAND = new ConcurrentHashMap<>();

    public LewdnessTotemItem(Properties properties) {
        super(properties);
    }

    public static void setTargetEntity(ServerPlayer user, int entityId, boolean mainHand) {
        if (user == null) return;
        PENDING_TARGET_ENTITY.put(user.getUUID(), entityId);
        PENDING_TARGET_MAINHAND.put(user.getUUID(), mainHand);
    }

    public static boolean applyLewdnessLevelToPlayer(ServerPlayer user, ServerPlayer target, int level) {
        if (user == null || target == null) return false;
        int clampedLv = Math.max(0, Math.min(BodyContents.MAX_LEWDNESS_LEVEL, level));
        PlayerBodyAttachment att = target.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) {
            List<BodyEntity> nearby = target.serverLevel().getEntitiesOfClass(
                    BodyEntity.class, target.getBoundingBox().inflate(4.0), Entity::isAlive);
            if (!nearby.isEmpty()) {
                BodyEntity bodyEnt = nearby.get(0);
                ItemStack bs = bodyEnt.getBodyStack().copy();
                BodyContents bc = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                if (bc != null) {
                    int pts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, clampedLv * BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                    bs.set(YsmBodyMod.BODY_CONTENTS.get(), bc.withLewdness(pts, 0));
                    bodyEnt.setBodyStack(bs);
                    user.displayClientMessage(Component.literal("§d已将附近身体的淫乱等级设为 §lLv." + clampedLv), true);
                    target.level().playSound(null, bodyEnt.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.25F);
                    return true;
                }
            }
            user.displayClientMessage(Component.literal("§c目标当前未穿戴身体，无法设置淫乱等级！"), true);
            return false;
        }
        ItemStack body = att.getEquippedBody();
        BodyContents c = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c == null) return false;

        int pts = Math.min(BodyContents.MAX_LEWDNESS_POINTS, clampedLv * BodyContents.POINTS_PER_LEWDNESS_LEVEL);
        ItemStack updated = body.copy();
        updated.set(YsmBodyMod.BODY_CONTENTS.get(), c.withLewdness(pts, 0));
        att.setEquippedBody(updated);
        att.setPendingLewdnessTicks(0);
        att.setLiveLewdnessPoints(pts);
        BodyLogicHandler.syncPlayerState(target);
        BodyLogicHandler.syncPostTrainState(target);

        user.displayClientMessage(Component.literal("§d已将 §f" + target.getGameProfile().getName() + " §d的身体淫乱等级设为 §lLv." + clampedLv), true);
        if (target != user) {
            target.displayClientMessage(Component.literal("§d你的身体淫乱等级已被设为 §lLv." + clampedLv), true);
        }
        target.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.25F);
        return true;
    }

    public static boolean applyLewdnessLevelFromPending(ServerPlayer user, int level) {
        if (user == null) return false;
        Integer targetId = PENDING_TARGET_ENTITY.remove(user.getUUID());
        PENDING_TARGET_MAINHAND.remove(user.getUUID());
        if (targetId != null && targetId >= 0) {
            var ent = user.serverLevel().getEntity(targetId);
            if (ent instanceof ServerPlayer spTarget) {
                return applyLewdnessLevelToPlayer(user, spTarget, level);
            }
        }
        return applyLewdnessLevelToPlayer(user, user, level);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer spUser)) return InteractionResult.PASS;
        if (target instanceof ServerPlayer spTarget) {
            PlayerBodyAttachment att = spTarget.getData(YsmBodyMod.PLAYER_BODY);
            if (!att.hasBody()) {
                spUser.displayClientMessage(Component.literal("§c目标当前未穿戴身体"), true);
                return InteractionResult.FAIL;
            }
            BodyContents c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            int curLv = c == null ? 0 : c.lewdnessLevel();
            setTargetEntity(spUser, spTarget.getId(), hand == InteractionHand.MAIN_HAND);
            PacketDistributor.sendToPlayer(spUser, new OpenLewdnessTotemPayload(hand == InteractionHand.MAIN_HAND, curLv, true));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer spUser) {
            PlayerBodyAttachment att = spUser.getData(YsmBodyMod.PLAYER_BODY);
            int curLv = 0;
            boolean hasBody = att.hasBody();
            if (hasBody) {
                BodyContents c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                curLv = c == null ? 0 : c.lewdnessLevel();
            } else {
                List<BodyEntity> nearby = spUser.serverLevel().getEntitiesOfClass(
                        BodyEntity.class, spUser.getBoundingBox().inflate(4.0), Entity::isAlive);
                if (!nearby.isEmpty()) {
                    BodyContents bc = nearby.get(0).getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (bc != null) {
                        curLv = bc.lewdnessLevel();
                        hasBody = true;
                    }
                }
            }
            setTargetEntity(spUser, spUser.getId(), hand == InteractionHand.MAIN_HAND);
            PacketDistributor.sendToPlayer(spUser, new OpenLewdnessTotemPayload(hand == InteractionHand.MAIN_HAND, curLv, hasBody));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§d§l淫乱图腾").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("§7右键自身或右键玩家，自由选择淫乱等级 (Lv.0~" + BodyContents.MAX_LEWDNESS_LEVEL + ")"));
        tooltip.add(Component.literal("§8无合成配方，生存模式不可得"));
    }
}
