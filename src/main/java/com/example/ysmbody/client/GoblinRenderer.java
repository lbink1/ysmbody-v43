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
    private static final float GOBLIN_SCALE = 0.68F;
    private static final double HUG_BACK_DIST = 0.24;

    public GoblinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.32F;
    }

    @Override
    protected boolean shouldShowName(GoblinEntity entity) {
        return false;
    }

    private static BodyContents getFreeGoblinContents() {
        return BodyContents.createFresh(
                YsmBridge.getClientGoblinModelId(),
                YsmBridge.getClientGoblinTextureId(),
                "哥布林",
                "哥布林"
        );
    }

    private static BodyContents getHuggingGoblinContents() {
        return BodyContents.createFresh(
                YsmBridge.getClientGoblinHugModelId(),
                YsmBridge.getClientGoblinHugTextureId(),
                "哥布林",
                "哥布林"
        );
    }

    private static void renderStaticHuggingGoblin(
            String instanceKey,
            float hostYaw,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        BodyContents hugContents = getHuggingGoblinContents();
        poseStack.pushPose();
        poseStack.scale(GOBLIN_SCALE, GOBLIN_SCALE, GOBLIN_SCALE);
        // 保持完全静止、直立背后抱住姿态（不蹲伏/不趴下、不随宿主走路或高潮晃动），并隐藏双武器
        YsmDummyRenderer.renderYsmModelExtended(
                instanceKey,
                hugContents,
                hostYaw,
                0.0F,
                0.0F,
                false,
                "",
                true,
                0,
                0.0F,
                0.0F,
                ItemStack.EMPTY,
                0.0F,
                true,
                0.0F,
                poseStack,
                buffer,
                packedLight
        );
        poseStack.popPose();
    }

    @Override
    public void render(GoblinEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int state = entity.getGoblinState();
        float time = entity.tickCount + partialTick;
        boolean climaxing = entity.isClimaxing();
        float shiverDeg = climaxing ? (float) (Math.cos(time * 3.4) * 5.2) : 0.0F;

        // 1. 抱在空体怪或玩家背后（完全静止的背后直立抱姿，小体型，隐藏双武器）
        if (state == GoblinEntity.STATE_RIDING_HOLLOW
                || state == GoblinEntity.STATE_CLINGING_PLAYER
                || state == GoblinEntity.STATE_CONTROLLING_PLAYER) {
            Entity host = entity.level().getEntity(entity.getHostEntityId());
            if (!(host instanceof LivingEntity livingHost) || !livingHost.isAlive()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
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
            double offsetX = (hx - gx) + Math.sin(rad) * HUG_BACK_DIST;
            double offsetY = (hy - gy) + (livingHost.isCrouching() ? 0.14 : 0.28);
            double offsetZ = (hz - gz) - Math.cos(rad) * HUG_BACK_DIST;

            poseStack.pushPose();
            poseStack.translate(offsetX, offsetY, offsetZ);
            renderStaticHuggingGoblin("goblin_cling_" + entity.getId(), hostBodyYaw, poseStack, buffer, packedLight);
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

        // 2. 夺舍玩家离体后的身体（攻击或逃跑）：前方正常渲染玩家身体，后方渲染完全静止的小体型抱背哥布林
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

            // 后方：紧贴在玩家背后、完全静止的小体型哥布林（不随玩家动作晃动，隐藏双武器）
            double rad = Math.toRadians(bodyYaw);
            poseStack.pushPose();
            poseStack.translate(Math.sin(rad) * HUG_BACK_DIST, climaxing ? 0.14 : 0.28, -Math.cos(rad) * HUG_BACK_DIST);
            renderStaticHuggingGoblin("goblin_possessed_rider_" + entity.getId(), bodyYaw, poseStack, buffer, packedLight);
            poseStack.popPose();
            return;
        }

        // 3. 普通自由哥布林形态（同样缩小体型，保留哥布林原生双武器模型）
        poseStack.pushPose();
        poseStack.scale(GOBLIN_SCALE, GOBLIN_SCALE, GOBLIN_SCALE);
        YsmDummyRenderer.renderYsmModelExtended(
                "goblin_free_" + entity.getId(),
                getFreeGoblinContents(),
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
