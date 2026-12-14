package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class CleansingPotionItem extends HolyWaterItem {
    public CleansingPotionItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        int up = getUpgradeType(stack);
        if (up == 1) {
            return Component.literal("洁净药水 (延长)");
        } else if (up == 2) {
            return Component.literal("洁净药水 II");
        }
        return Component.translatable("item.ysmbody.cleansing_potion");
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    int curPts = att.getLiveLewdnessPoints() >= 0 ? att.getLiveLewdnessPoints() : contents.lewdnessPoints();
                    int oldLv = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, curPts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                    int newPts = Math.max(0, curPts - BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                    int newLv = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, newPts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);

                    ItemStack updatedBody = body.copy();
                    updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withLewdness(newPts, 0));
                    att.setEquippedBody(updatedBody);
                    att.setLiveLewdnessPoints(newPts);
                    att.setPendingLewdnessTicks(0);
                    att.setLewdArousal(0);
                    BodyLogicHandler.syncPlayerState(serverPlayer);
                    BodyLogicHandler.syncPostTrainState(serverPlayer);

                    if (oldLv > newLv) {
                        serverPlayer.sendSystemMessage(Component.literal("§b[洁净药水] 当前身体淫乱度降低 1 级 (Lv." + oldLv + " → Lv." + newLv + ")，并已获得圣水净化效果！"));
                    } else if (curPts > newPts) {
                        serverPlayer.sendSystemMessage(Component.literal("§b[洁净药水] 当前身体残留淫乱点数已清除 (Lv.0)，并已获得圣水净化效果！"));
                    } else {
                        serverPlayer.sendSystemMessage(Component.literal("§b[洁净药水] 当前身体已是 Lv.0，已获得圣水净化效果！"));
                    }
                }
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.cleansing_potion_hint").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
