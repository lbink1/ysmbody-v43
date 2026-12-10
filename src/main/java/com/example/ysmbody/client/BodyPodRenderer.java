package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.PodSeatEntity;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class BodyPodRenderer implements BlockEntityRenderer<BodyPodBlockEntity> {
    private static final ResourceLocation GLASS_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/tinted_glass.png");
    private static final ResourceLocation CLEAR_GLASS_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/glass.png");
    private static final ResourceLocation GLOW_TEX =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/block/pod_glow_cyan.png");
    private static final ResourceLocation RED_GLOW_TEX =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/block/pod_glow_red.png");

    public BodyPodRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BodyPodBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(BodyPodBlock.FACING);
        boolean isBrainwash = state.getBlock() instanceof BodyPodBlock pod
                && pod.getPodType() == BodyPodBlock.PodType.BRAINWASH;
        boolean training = isBrainwash && be.isTrainingActive();
        float progress = be.getTrainingProgress();
        float time = (be.getLevel() != null ? be.getLevel().getGameTime() : 0L) + partialTick;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180f));
        poseStack.translate(-0.5, 0.0, -0.5);

        // 1. 渲染舱内空身体，或本地玩家处于第一人称舱内时渲染其重合身体（与外部视角完全一致，且不再在 RenderLevelStage 中调用 endBatch 导致卡死）
        ItemStack bodyStack = be.getStoredBody();
        BodyContents renderContents = null;
        String renderKey = null;
        boolean renderingLocalFp = false;

        if (!bodyStack.isEmpty()) {
            renderContents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
            renderKey = "pod_" + be.getBlockPos().asLong();
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.options.getCameraType().isFirstPerson()
                    && mc.player.getVehicle() instanceof PodSeatEntity seat
                    && seat.getPodPos().equals(be.getBlockPos())) {
                PlayerBodyAttachment att = mc.player.getData(YsmBodyMod.PLAYER_BODY);
                if (att.hasBody()) {
                    renderContents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    renderKey = "pod_fp_" + mc.player.getId();
                    renderingLocalFp = true;
                }
            }
        }

        if (renderContents != null) {
            poseStack.pushPose();
            float breatheY = training ? Mth.sin(time * (0.14f + progress * 0.12f)) * 0.012f : 0.0f;
            float shakeX = 0.0f;
            float headPitch = 0.0f;
            float headYaw = 0.0f;

            if (training) {
                boolean burst = be.getWavePhase() == 1;
                if (burst) {
                    shakeX = Mth.sin(time * 3.8f) * 0.032f;
                } else {
                    float freq = 0.35f + progress * 0.9f;
                    float pulse = Math.max(0.0f, Mth.sin(time * freq * 0.25f));
                    shakeX = Mth.sin(time * 2.4f) * 0.009f * pulse;
                }
                if (progress < 0.6f) {
                    headPitch = 34.0f * (1.0f - progress / 0.6f);
                } else {
                    float t = (progress - 0.6f) / 0.4f;
                    headPitch = -28.0f * t;
                    headYaw = Mth.sin(time * 0.16f) * (14.0f * t);
                }
            }
            // 本地第一人称时让模型头部微向后仰，确保头发/刘海完全在相机后方不遮挡视线
            if (renderingLocalFp) {
                headPitch = Math.min(headPitch, -24.0f);
            }

            // 缩放 0.78、底座 1.6/16、前贴 10.8/16：头顶完全在舱顶之内绝不穿出，且手腕/脚踝贴合拘束装置
            poseStack.translate(0.5 + shakeX, 1.6 / 16.0 + breatheY, 10.8 / 16.0);
            poseStack.mulPose(Axis.XP.rotationDegrees(22.5f));
            poseStack.scale(0.78f, 0.78f, 0.78f);
            YsmDummyRenderer.renderYsmModel(
                    renderKey,
                    renderContents,
                    180.0F,
                    headYaw,
                    headPitch,
                    false,
                    "idle",
                    true,
                    0,
                    partialTick,
                    poseStack,
                    bufferSource,
                    packedLight
            );
            poseStack.popPose();
        }

        // 2. 调教中：与舱内金属拘束装置同一倾斜坐标系渲染头部催眠环 + 手腕/脚踝能量拘束带
        if (training) {
            VertexConsumer glowVc = bufferSource.getBuffer(RenderType.entityTranslucent(GLOW_TEX));
            poseStack.pushPose();
            poseStack.translate(0.5, 2.4 / 16.0, 11.5 / 16.0);
            poseStack.mulPose(Axis.XP.rotationDegrees(22.5f));

            // 头部催眠发光环（对齐 0.78 缩放身体头部前方）
            poseStack.pushPose();
            poseStack.translate(0.0, 1.32, -0.17);
            float rotSpeed = 2.0f + progress * 7.5f + (be.getWavePhase() == 1 ? 4.0f : 0.0f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * rotSpeed));
            float ringScale = 0.22f + 0.05f * Mth.sin(time * (0.25f + progress * 0.35f));
            renderGlowRing(poseStack.last().pose(), glowVc, ringScale, 0.03f, 255, 80, 190, 165, packedLight, packedOverlay);
            poseStack.popPose();

            // 能量拘束带（精确对齐左右手腕与左右脚踝金属拘束环）
            int cuffR = be.getWavePhase() == 1 ? 255 : 90;
            int cuffG = be.getWavePhase() == 1 ? 90 : 235;
            int cuffB = be.getWavePhase() == 1 ? 195 : 255;
            float[][] cuffPositions = {
                    {-0.23f, 0.64f, -0.11f}, // 左手腕
                    { 0.23f, 0.64f, -0.11f}, // 右手腕
                    {-0.12f, 0.20f, -0.11f}, // 左脚踝
                    { 0.12f, 0.20f, -0.11f}  // 右脚踝
            };
            for (float[] cp : cuffPositions) {
                poseStack.pushPose();
                poseStack.translate(cp[0], cp[1], cp[2]);
                renderGlowRing(poseStack.last().pose(), glowVc, 0.085f, 0.025f, cuffR, cuffG, cuffB, 210, packedLight, packedOverlay);
                poseStack.popPose();
            }
            poseStack.popPose();

            // 整个舱室内部充满粉紫色周期性呼吸灯（内壁环绕光幕 + 柔光体积层，不再只是两个圆圈）
            float innerBreath = 0.5f + 0.5f * Mth.sin(time * (0.16f + progress * 0.14f));
            boolean isBurst = be.getWavePhase() == 1;
            int wallA = Mth.clamp((int) (42 + innerBreath * 68 + (isBurst ? 38 : 0)), 36, 155);
            int mistA = Mth.clamp((int) (24 + innerBreath * 42 + (isBurst ? 26 : 0)), 20, 105);
            int gr = isBurst ? 255 : 235;
            int gg = isBurst ? 95 : 70;
            int gb = isBurst ? 210 : 230;
            poseStack.pushPose();
            renderFullPodBreathingLight(poseStack.last().pose(), glowVc, gr, gg, gb, wallA, mistA, 15728880, packedOverlay);
            poseStack.popPose();

            // 闪烁红/青色光点（即使后期玻璃起雾也能隐约透出）
            boolean flashRed = ((int) (time * 0.25f) % 2) == 0;
            VertexConsumer dotVc = bufferSource.getBuffer(RenderType.entityTranslucent(flashRed ? RED_GLOW_TEX : GLOW_TEX));
            int dotA = Mth.clamp((int) (140 + 100 * innerBreath), 120, 245);
            float[][] dotPositions = {
                    {0.22f, 1.56f, 0.74f},
                    {0.78f, 1.56f, 0.74f}
            };
            for (float[] dp : dotPositions) {
                poseStack.pushPose();
                poseStack.translate(dp[0], dp[1], dp[2]);
                renderGlowRing(poseStack.last().pose(), dotVc, 0.045f, 0.044f, flashRed ? 255 : 80, flashRed ? 55 : 240, flashRed ? 110 : 255, dotA, 15728880, packedOverlay);
                poseStack.popPose();
            }
        }

        // 3. 渲染玻璃门：洗脑舱弧形玻璃门根据进度起雾 + 粉紫色呼吸闪烁
        float openProgress = be.getDoorProgress(partialTick);
        poseStack.pushPose();
        poseStack.translate(1.6 / 16.0, 2.0 / 16.0, 0.4 / 16.0);
        poseStack.mulPose(Axis.XP.rotationDegrees(22.5f));
        poseStack.mulPose(Axis.YP.rotationDegrees(openProgress * 95.0f));

        // 非调教状态使用镂空清透玻璃（entityCutoutNoCull + glass.png），中心完全不写深度缓冲，彻底解决关门后光影/优化模组遮挡舱内 YSM 模型的问题
        VertexConsumer vc = bufferSource.getBuffer(training
                ? RenderType.entityTranslucent(GLASS_TEX)
                : RenderType.entityCutoutNoCull(CLEAR_GLASS_TEX));
        Matrix4f mat = poseStack.last().pose();
        int r = isBrainwash ? 210 : 255;
        int g = isBrainwash ? 240 : 255;
        int b = 255;
        int a = 255;

        if (training) {
            float breath = 0.5f + 0.5f * Mth.sin(time * (0.16f + progress * 0.14f));
            // 随着进度提高，玻璃逐渐蒙上暧昧粉紫水雾
            r = (int) Mth.lerp(progress, 215, 255);
            g = (int) Mth.lerp(progress, 140, 110 + 35 * breath);
            b = (int) Mth.lerp(progress, 235, 215);
            a = Mth.clamp((int) (105 + progress * 115 + breath * 22), 105, 235);
        }

        float w = 12.8f / 16.0f;
        float h = 28.4f / 16.0f;

        if (isBrainwash) {
            int segs = 5;
            float archDepth = 0.16f;
            for (int i = 0; i < segs; i++) {
                float u0 = (float) i / segs;
                float u1 = (float) (i + 1) / segs;
                float x0 = u0 * w;
                float x1 = u1 * w;
                float z0 = -archDepth * (float) Math.sin(u0 * Math.PI);
                float z1 = -archDepth * (float) Math.sin(u1 * Math.PI);

                vc.addVertex(mat, x0, 0, z0).setColor(r, g, b, a).setUv(u0, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
                vc.addVertex(mat, x1, 0, z1).setColor(r, g, b, a).setUv(u1, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
                vc.addVertex(mat, x1, h, z1).setColor(r, g, b, a).setUv(u1, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
                vc.addVertex(mat, x0, h, z0).setColor(r, g, b, a).setUv(u0, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);

                vc.addVertex(mat, x1, 0, z1).setColor(r, g, b, a).setUv(u1, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
                vc.addVertex(mat, x0, 0, z0).setColor(r, g, b, a).setUv(u0, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
                vc.addVertex(mat, x0, h, z0).setColor(r, g, b, a).setUv(u0, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
                vc.addVertex(mat, x1, h, z1).setColor(r, g, b, a).setUv(u1, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
            }
        } else {
            vc.addVertex(mat, 0, 0, 0).setColor(r, g, b, a).setUv(0, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
            vc.addVertex(mat, w, 0, 0).setColor(r, g, b, a).setUv(1, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
            vc.addVertex(mat, w, h, 0).setColor(r, g, b, a).setUv(1, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);
            vc.addVertex(mat, 0, h, 0).setColor(r, g, b, a).setUv(0, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, -1);

            vc.addVertex(mat, w, 0, 0).setColor(r, g, b, a).setUv(1, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
            vc.addVertex(mat, 0, 0, 0).setColor(r, g, b, a).setUv(0, 1).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
            vc.addVertex(mat, 0, h, 0).setColor(r, g, b, a).setUv(0, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
            vc.addVertex(mat, w, h, 0).setColor(r, g, b, a).setUv(1, 0).setOverlay(packedOverlay).setLight(packedLight).setNormal(0, 0, 1);
        }

        poseStack.popPose();
        poseStack.popPose();
    }

    private static void renderFullPodBreathingLight(Matrix4f mat, VertexConsumer vc,
                                                    int r, int g, int b, int wallA, int mistA, int light, int overlay) {
        // 严格贴合洗脑舱 22.5° 倾斜空腔（位于斜玻璃门内侧、沙发靠背前侧、左右金属壁以内），确保光效 100% 不外泄
        float x0 = 2.3f / 16.0f, x1 = 13.7f / 16.0f;
        float y0 = 2.8f / 16.0f, y1 = 26.8f / 16.0f;
        float tan225 = 0.41421356f;
        float shift0 = (y0 - 2.0f / 16.0f) * tan225;
        float shift1 = (y1 - 2.0f / 16.0f) * tan225;

        // 前边界（始终位于玻璃门 0.4/16 内侧 1.8px）与后边界（贴合沙发靠背正面 13.6/16 内侧）
        float zF0 = 2.2f / 16.0f + shift0,  zF1 = 2.2f / 16.0f + shift1;
        float zB0 = 13.1f / 16.0f + shift0, zB1 = 13.1f / 16.0f + shift1;

        // 后壁（沿靠背倾斜）
        addQuadDoubleSided(mat, vc, x0, y0, zB0, x1, y0, zB0, x1, y1, zB1, x0, y1, zB1, r, g, b, wallA, light, overlay);
        // 左壁（倾斜平行四边形，不穿玻璃门也不穿后壁）
        addQuadDoubleSided(mat, vc, x0, y0, zF0, x0, y0, zB0, x0, y1, zB1, x0, y1, zF1, r, g, b, wallA, light, overlay);
        // 右壁
        addQuadDoubleSided(mat, vc, x1, y0, zB0, x1, y0, zF0, x1, y1, zF1, x1, y1, zB1, r, g, b, wallA, light, overlay);
        // 顶壁
        addQuadDoubleSided(mat, vc, x0, y1, zF1, x1, y1, zF1, x1, y1, zB1, x0, y1, zB1, r, g, b, wallA, light, overlay);
        // 底壁
        addQuadDoubleSided(mat, vc, x0, y0, zB0, x1, y0, zB0, x1, y0, zF0, x0, y0, zF0, r, g, b, wallA, light, overlay);

        // 舱内两层与玻璃门平行的斜切柔光雾面，让整个舱腔从外往里看均匀充满粉紫呼吸光
        float zM10 = 5.6f / 16.0f + shift0, zM11 = 5.6f / 16.0f + shift1;
        float zM20 = 9.4f / 16.0f + shift0, zM21 = 9.4f / 16.0f + shift1;
        addQuadDoubleSided(mat, vc, x0 + 0.01f, y0 + 0.01f, zM10, x1 - 0.01f, y0 + 0.01f, zM10, x1 - 0.01f, y1 - 0.01f, zM11, x0 + 0.01f, y1 - 0.01f, zM11, r, g, b, mistA, light, overlay);
        addQuadDoubleSided(mat, vc, x0 + 0.01f, y0 + 0.01f, zM20, x1 - 0.01f, y0 + 0.01f, zM20, x1 - 0.01f, y1 - 0.01f, zM21, x0 + 0.01f, y1 - 0.01f, zM21, r, g, b, mistA, light, overlay);
    }

    private static void addQuadDoubleSided(Matrix4f mat, VertexConsumer vc,
                                           float x0, float y0, float z0,
                                           float x1, float y1, float z1,
                                           float x2, float y2, float z2,
                                           float x3, float y3, float z3,
                                           int r, int g, int b, int a, int light, int overlay) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);

        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
    }

    private static void renderGlowRing(Matrix4f mat, VertexConsumer vc, float radius, float thickness,
                                       int r, int g, int b, int a, int light, int overlay) {
        int segs = 12;
        float rIn = Math.max(0.01f, radius - thickness);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / segs);
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.addVertex(mat, c0 * rIn, s0 * rIn, 0).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(mat, c0 * radius, s0 * radius, 0).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(mat, c1 * radius, s1 * radius, 0).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(mat, c1 * rIn, s1 * rIn, 0).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        }
    }
}
