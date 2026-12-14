package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.entity.GoblinEntity;
import com.example.ysmbody.logic.YsmBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

public class GoblinRenderer extends EntityRenderer<GoblinEntity> {
    public GoblinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.42F;
    }

    @Override
    protected boolean shouldShowName(GoblinEntity entity) {
        return false;
    }

    @Override
    public void render(GoblinEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int state = entity.getGoblinState();
        String goblinModelId = YsmBridge.getClientGoblinModelId();
        String goblinTexId = YsmBridge.getClientGoblinTextureId();
        BodyContents goblinContents = BodyContents.createFresh(goblinModelId, goblinTexId, "哥布林", "哥布林");

        float time = entity.tickCount + partialTick;
        boolean climaxing = entity.isClimaxing();
        float shiverDeg = climaxing ? (float) (Math.cos(time * 3.4) * 5.2) : 0.0F;

        // 1. 抱在空体怪或玩家屁股后面（隐藏双武器模型，与宿主 YSM 模型贴合）
        if (state == GoblinEntity.STATE_RIDING_HOLLOW
                || state == GoblinEntity.STATE_CLINGING_PLAYER
                || state == GoblinEntity.STATE_CONTROLLING_PLAYER) {
            Entity host = entity.level().getEntity(entity.getHostEntityId());
            if (!(host instanceof LivingEntity livingHost) || !livingHost.isAlive()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            // 本地玩家第一人称下不贴脸遮挡镜头，第三人称及他人视角完整呈现紧抱效果
            if (livingHost == mc.player && mc.options.getCameraType().isFirstPerson()) {
                return;
            }

            double gx = Mth.lerp(partialTick, entity.xOld, entity.getX());
            double gy = Mth.lerp(partialTick, entity.yOld, entity.getY());
            double gz = Mth.lerp(partialTick, entity.zOld, entity.getZ());

            double hx = Mth.lerp(partialTick, livingHost.xOld, livingHost.getX());
            double hy = Mth.lerp(partialTick, livingHost.yOld, livingHost.getY());
            double hz = Mth.lerp(partialTick, livingHost.zOld, livingHost.getZ());

            float hostBodyYaw = Mth.rotLerp(partialTick, livingHost.yBodyRotO, livingHost.yBodyRot);
            double rad = Math.toRadians(hostBodyYaw);
            // 紧贴在宿主模型屁股正后方
            double backDist = 0.34 - (climaxing ? 0.03 : Math.sin(time * 0.42) * 0.035);
            double offsetX = (hx - gx) + Math.sin(rad) * backDist;
            double offsetY = (hy - gy) + (livingHost.isCrouching() ? 0.05 : 0.14);
            double offsetZ = (hz - gz) - Math.cos(rad) * backDist;

            float hostWalkSpd = livingHost.walkAnimation.speed(partialTick);
            boolean hostMoving = hostWalkSpd > 0.02F;

            poseStack.pushPose();
            poseStack.translate(offsetX, offsetY, offsetZ);
            if (climaxing) {
                poseStack.mulPose(Axis.YP.rotationDegrees(shiverDeg));
            }
            YsmDummyRenderer.renderYsmModelExtended(
                    "goblin_cling_" + entity.getId(),
                    goblinContents,
                    hostBodyYaw,
                    0.0F,
                    12.0F,
                    true, // 微微前倾贴紧抱住宿主腰臀
                    hostMoving ? "walk" : "idle",
                    false,
                    0,
                    hostWalkSpd,
                    0.0F,
                    ItemStack.EMPTY,
                    0.0F,
                    true, // 夺舍/抱背时隐藏原版哥布林手上的两个武器模型！
                    partialTick,
                    poseStack,
                    buffer,
                    packedLight
            );
            poseStack.popPose();
            return;
        }

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float headYawOffset = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float walkSpd = climaxing ? 0.0F : entity.walkAnimation.speed(partialTick);
        float walkPos = entity.walkAnimation.position(partialTick);
        boolean moving = !climaxing && (walkSpd > 0.02F || entity.getDeltaMovement().horizontalDistanceSqr() > 0.0002);
        String anim = moving ? "walk" : "idle";
        float swing = entity.getAttackAnim(partialTick);

        // 2. 夺舍玩家离体后的身体（攻击或逃跑）：前方渲染玩家 YSM 身体+武器，后方紧贴渲染无武器哥布林
        if (state == GoblinEntity.STATE_POSSESSED_ATTACK || state == GoblinEntity.STATE_POSSESSED_FLEE) {
            ItemStack possessedStack = entity.getPossessedBodyStack();
            BodyContents bodyContents = possessedStack.isEmpty()
                    ? BodyContents.createFresh("default", "-", "玩家身体", "")
                    : possessedStack.get(YsmBodyMod.BODY_CONTENTS.get());
            if (bodyContents == null) {
                bodyContents = BodyContents.createFresh("default", "-", "玩家身体", "");
            }

            // 前方：被夺舍的玩家身体（手持玩家武器）
            poseStack.pushPose();
            if (climaxing) {
                poseStack.mulPose(Axis.YP.rotationDegrees(shiverDeg));
            }
            YsmDummyRenderer.renderYsmModelExtended(
                    "goblin_possessed_body_" + entity.getId(),
                    bodyContents,
                    bodyYaw,
                    headYawOffset,
                    headPitch,
                    climaxing,
                    anim,
                    false,
                    0,
                    Math.max(walkSpd, moving ? 0.72F : 0.0F),
                    walkPos,
                    entity.getMainHandItem(),
                    swing,
                    false,
                    partialTick,
                    poseStack,
                    buffer,
                    packedLight
            );
            poseStack.popPose();

            // 后方：抱在玩家身体屁股后面的哥布林（隐藏双武器模型）
            double rad = Math.toRadians(bodyYaw);
            double backDist = 0.34 - (climaxing ? 0.03 : Math.sin(time * 0.45) * 0.035);
            poseStack.pushPose();
            poseStack.translate(Math.sin(rad) * backDist, climaxing ? 0.05 : 0.14, -Math.cos(rad) * backDist);
            if (climaxing) {
                poseStack.mulPose(Axis.YP.rotationDegrees(shiverDeg));
            }
            YsmDummyRenderer.renderYsmModelExtended(
                    "goblin_possessed_rider_" + entity.getId(),
                    goblinContents,
                    bodyYaw,
                    0.0F,
                    12.0F,
                    true,
                    anim,
                    false,
                    0,
                    Math.max(walkSpd, moving ? 0.72F : 0.0F),
                    walkPos,
                    ItemStack.EMPTY,
                    0.0F,
                    true, // 隐藏哥布林手上的两个武器模型
                    partialTick,
                    poseStack,
                    buffer,
                    packedLight
            );
            poseStack.popPose();
            return;
        }

        // 3. 普通自由哥布林形态（保留哥布林原生双武器模型）
        poseStack.pushPose();
        YsmDummyRenderer.renderYsmModelExtended(
                "goblin_free_" + entity.getId(),
                goblinContents,
                bodyYaw,
                headYawOffset,
                headPitch,
                false,
                anim,
                false,
                0,
                Math.max(walkSpd, moving ? 0.78F : 0.0F),
                walkPos,
                ItemStack.EMPTY,
                swing,
                false,
                partialTick,
                poseStack,
                buffer,
                packedLight
        );
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GoblinEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
