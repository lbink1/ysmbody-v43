package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.entity.GoblinEntity;
import com.example.ysmbody.logic.YsmBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

public class GoblinRenderer extends EntityRenderer<GoblinEntity> {
    private static final float GOBLIN_SCALE = 0.68F;
    private static final double HUG_BACK_DIST = 0.22;

    private static final class MotionTracker {
        double lastX;
        double lastZ;
        int lastMovingTick;
        boolean initialized;
    }

    private static final Map<Integer, MotionTracker> MOTION_TRACKERS = new HashMap<>();

    public GoblinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.32F;
    }

    @Override
    protected boolean shouldShowName(GoblinEntity entity) {
        return false;
    }

    @Override
    public boolean shouldRender(GoblinEntity entity, Frustum camera, double camX, double camY, double camZ) {
        if (entity.isAttachedToHost()) {
            Entity host = entity.level().getEntity(entity.getHostEntityId());
            if (host != null && host.isAlive()) {
                return camera.isVisible(host.getBoundingBoxForCulling().inflate(1.2));
            }
        }
        if (entity.isPossessingBodyEntity()) {
            return camera.isVisible(entity.getBoundingBoxForCulling().inflate(0.6));
        }
        return super.shouldRender(entity, camera, camX, camY, camZ);
    }

    private static boolean computeSmoothMoving(GoblinEntity entity, float partialTick, boolean climaxLevel2) {
        if (climaxLevel2) return false;
        if (MOTION_TRACKERS.size() > 128) {
            MOTION_TRACKERS.clear();
        }
        MotionTracker tr = MOTION_TRACKERS.computeIfAbsent(entity.getId(), k -> new MotionTracker());
        double curX = entity.getX();
        double curZ = entity.getZ();
        double stepFromPrev = tr.initialized ? Math.hypot(curX - tr.lastX, curZ - tr.lastZ) : 0.0;
        tr.lastX = curX;
        tr.lastZ = curZ;
        tr.initialized = true;

        double horizStep = Math.hypot(curX - entity.xo, curZ - entity.zo);
        float walkSpd = entity.walkAnimation.speed(partialTick);
        boolean activeNow = walkSpd > 0.015F
                || horizStep > 0.0025
                || stepFromPrev > 0.0025
                || entity.getDeltaMovement().horizontalDistanceSqr() > 0.0002;
        if (activeNow) {
            tr.lastMovingTick = entity.tickCount;
            return true;
        }
        // 保持 5 tick 平滑滞回，防止客户端 3-tick 同步包间隔造成跑/站闪烁或动作卡住
        return (entity.tickCount - tr.lastMovingTick) <= 5;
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
        // 坐姿（双脚往前上方抬起）抱在宿主背后，并保持完全静止
        YsmDummyRenderer.renderYsmModelExtended(
                instanceKey,
                hugContents,
                hostYaw,
                0.0F,
                0.0F,
                false,
                "sit",
                true,
                4,
                0.0F,
                0.0F,
                ItemStack.EMPTY,
                0.0F,
                false,
                0.0F,
                poseStack,
                buffer,
                packedLight
        );
        poseStack.popPose();
    }

    private void renderPossessedBodyNameTag(GoblinEntity entity, Component text, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0, 2.15, 0.0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(0.025F, -0.025F, 0.025F);

        Matrix4f matrix4f = poseStack.last().pose();
        float bgOpacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        int bgColor = (int) (bgOpacity * 255.0F) << 24;
        Font font = this.getFont();
        float xOffset = (float) (-font.width(text) / 2);

        font.drawInBatch(text, xOffset, 0.0F, 553648127, false, matrix4f, buffer, Font.DisplayMode.SEE_THROUGH, bgColor, packedLight);
        font.drawInBatch(text, xOffset, 0.0F, -1, false, matrix4f, buffer, Font.DisplayMode.NORMAL, 0, packedLight);
        poseStack.popPose();
    }

    @Override
    public void render(GoblinEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // 死亡状态：无论此前是否在身体上，都只渲染被打落倒地的哥布林本体（绝不渲染默认皮肤）
        if (entity.deathTime > 0 || !entity.isAlive()) {
            float deadYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            float rawProg = ((float) entity.deathTime + partialTick - 1.0F) / 12.0F;
            float deathProgress = Mth.clamp(rawProg, 0.0F, 1.0F);
            deathProgress = 1.0F - (1.0F - deathProgress) * (1.0F - deathProgress);

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - deadYaw));
            poseStack.translate(0.0, 0.10 * deathProgress, 0.52 * deathProgress);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F * deathProgress));
            poseStack.scale(GOBLIN_SCALE, GOBLIN_SCALE, GOBLIN_SCALE);
            YsmDummyRenderer.renderYsmModelExtended(
                    "goblin_dead_" + entity.getId(),
                    getFreeGoblinContents(),
                    0.0F,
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
                    false,
                    0.0F,
                    poseStack,
                    buffer,
                    packedLight
            );
            poseStack.popPose();
            return;
        }

        int state = entity.getGoblinState();
        float time = entity.tickCount + partialTick;
        int climaxLv = entity.getClimaxLevel();
        boolean climaxing = climaxLv > 0;
        boolean climaxLevel2 = climaxLv >= 2;
        boolean bodyCrouching = entity.isForcedCrouching();
        float shiverDeg = climaxing ? (float) (Math.cos((double) time * 3.25) * (climaxLevel2 ? 4.8 : 2.8)) : 0.0F;

        // 1. 抱在空体怪或玩家背后（采用宿主实时位置与宿主光照，避免移动时因网络延迟或穿墙产生闪烁）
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
            double offsetY = (hy - gy) + (livingHost.isCrouching() ? 0.26 : 0.42);
            double offsetZ = (hz - gz) - Math.cos(rad) * HUG_BACK_DIST;

            int hostLight = this.entityRenderDispatcher.getPackedLightCoords(livingHost, partialTick);

            poseStack.pushPose();
            poseStack.translate(offsetX, offsetY, offsetZ);
            renderStaticHuggingGoblin("goblin_cling_" + entity.getId(), hostBodyYaw, poseStack, buffer, hostLight);
            poseStack.popPose();
            return;
        }

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float headYawOffset = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        double horizStep = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float rawWalkSpd = entity.walkAnimation.speed(partialTick);
        float walkSpd = climaxLevel2 ? 0.0F : Math.max(rawWalkSpd, (float) Math.min(1.0, horizStep * 4.5));
        float walkPos = entity.walkAnimation.position(partialTick);
        boolean moving = computeSmoothMoving(entity, partialTick, climaxLevel2);
        String anim;
        if (!moving) {
            anim = "idle";
        } else if (state == GoblinEntity.STATE_POSSESSED_FLEE && !bodyCrouching && !climaxing) {
            anim = "run";
        } else {
            anim = "walk";
        }
        float swing = climaxLevel2 ? 0.0F : entity.getAttackAnim(partialTick);

        // 2. 夺舍玩家离体后的身体（攻击或逃跑）
        if ((state == GoblinEntity.STATE_POSSESSED_ATTACK || state == GoblinEntity.STATE_POSSESSED_FLEE)
                && !entity.getPossessedBodyStack().isEmpty()) {
            ItemStack possessedStack = entity.getPossessedBodyStack();
            BodyContents bodyContents = possessedStack.isEmpty()
                    ? BodyContents.createFresh("default", "-", "玩家身体", "")
                    : possessedStack.get(YsmBodyMod.BODY_CONTENTS.get());
            if (bodyContents == null) {
                bodyContents = BodyContents.createFresh("default", "-", "玩家身体", "");
            }

            float renderWalkSpd = !moving ? 0.0F : ("run".equals(anim) ? Math.max(walkSpd, 0.92F) : Math.max(walkSpd, 0.72F));

            poseStack.pushPose();
            if (climaxing) {
                poseStack.mulPose(Axis.YP.rotationDegrees(shiverDeg));
            }
            YsmDummyRenderer.renderYsmModelForEntity(
                    "goblin_possessed_body_" + entity.getId(),
                    bodyContents,
                    entity,
                    bodyYaw,
                    headYawOffset,
                    headPitch,
                    bodyCrouching,
                    anim,
                    false,
                    0,
                    renderWalkSpd,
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

            double rad = Math.toRadians(bodyYaw);
            poseStack.pushPose();
            poseStack.translate(Math.sin(rad) * HUG_BACK_DIST, bodyCrouching ? 0.26 : 0.42, -Math.cos(rad) * HUG_BACK_DIST);
            renderStaticHuggingGoblin("goblin_possessed_rider_" + entity.getId(), bodyYaw, poseStack, buffer, packedLight);
            poseStack.popPose();

            if (this.entityRenderDispatcher.distanceToSqr(entity) < 4096.0) {
                String name = bodyContents.getEffectiveOverheadName();
                if (name == null || name.isBlank()) {
                    name = bodyContents.modelDisplayName();
                }
                if (name != null && !name.isBlank()) {
                    renderPossessedBodyNameTag(entity, Component.literal(name), poseStack, buffer, packedLight);
                }
            }
            return;
        }

        // 3. 普通自由哥布林形态
        poseStack.pushPose();
        poseStack.scale(GOBLIN_SCALE, GOBLIN_SCALE, GOBLIN_SCALE);
        YsmDummyRenderer.renderYsmModelForEntity(
                "goblin_free_" + entity.getId(),
                getFreeGoblinContents(),
                entity,
                bodyYaw,
                headYawOffset,
                headPitch,
                false,
                moving ? "walk" : "idle",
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
