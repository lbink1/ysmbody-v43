package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.entity.PodSeatEntity;
import com.example.ysmbody.logic.YsmBridge;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class YsmDummyRenderer {
    private static final class DummyYsmPlayer extends RemotePlayer {
        boolean forceSitting = false;
        @Nullable
        Entity fakeVehicle = null;
        int frozenInitTicks = 0;

        DummyYsmPlayer(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }

        @Override
        public boolean isPassenger() {
            return this.forceSitting || super.isPassenger();
        }

        @Nullable
        @Override
        public Entity getVehicle() {
            return this.forceSitting ? this.fakeVehicle : super.getVehicle();
        }
    }

    private static final Map<String, DummyYsmPlayer> DUMMY_PLAYERS = new HashMap<>();
    private static PodSeatEntity cachedFakeSeat = null;
    private static ClientLevel cachedFakeSeatLevel = null;
    private static int nextDummyEntityId = -20000;
    private static Method getYsmRendererMethod;
    private static Method renderYsmPlayerMethod;
    private static boolean initDone = false;

    private static void init() {
        if (initDone) return;
        initDone = true;
        try {
            Class<?> mgrClass = Class.forName("com.elfmcys.yesstevemodel.oooO0Ooo0oOOOOooOoo00Oo0");
            getYsmRendererMethod = mgrClass.getMethod("oOo0OO0O0o000OO0O000oo0o");
            Class<?> rendererClass = Class.forName("com.elfmcys.yesstevemodel.Oo00o00OOooooO0OooooOooO");
            renderYsmPlayerMethod = rendererClass.getMethod(
                    "oOo0OO0O0o000OO0O000oo0o",
                    Player.class, float.class, float.class, PoseStack.class, MultiBufferSource.class, int.class
            );
        } catch (Throwable ignored) {
        }
    }

    private static PodSeatEntity getOrCreateFakeSeat(ClientLevel level) {
        if (cachedFakeSeat == null || cachedFakeSeatLevel != level) {
            cachedFakeSeat = new PodSeatEntity(YsmBodyMod.POD_SEAT_ENTITY.get(), level);
            cachedFakeSeat.setId(-19999);
            cachedFakeSeatLevel = level;
        }
        return cachedFakeSeat;
    }

    public static boolean renderYsmModel(
            String instanceKey,
            BodyContents contents,
            float yaw,
            float headYawOffset,
            float headPitch,
            boolean crouching,
            String extraAnim,
            boolean freezeAnimation,
            int frozenFrameTick,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        return renderYsmModelWithWalk(instanceKey, contents, yaw, headYawOffset, headPitch, crouching, extraAnim, freezeAnimation, frozenFrameTick, 0.0F, 0.0F, partialTick, poseStack, buffer, packedLight);
    }

    public static boolean renderYsmModelWithWalk(
            String instanceKey,
            BodyContents contents,
            float yaw,
            float headYawOffset,
            float headPitch,
            boolean crouching,
            String extraAnim,
            boolean freezeAnimation,
            int frozenFrameTick,
            float walkSpeed,
            float walkPosition,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        return renderYsmModelExtended(
                instanceKey, contents, yaw, headYawOffset, headPitch, crouching, extraAnim,
                freezeAnimation, frozenFrameTick, walkSpeed, walkPosition,
                ItemStack.EMPTY, 0.0F, false, partialTick, poseStack, buffer, packedLight
        );
    }

    public static boolean renderYsmModelExtended(
            String instanceKey,
            BodyContents contents,
            float yaw,
            float headYawOffset,
            float headPitch,
            boolean crouching,
            String extraAnim,
            boolean freezeAnimation,
            int frozenFrameTick,
            float walkSpeed,
            float walkPosition,
            ItemStack mainHandItem,
            float attackSwing,
            boolean hideGoblinWeapons,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        init();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || getYsmRendererMethod == null || renderYsmPlayerMethod == null) {
            return false;
        }
        try {
            if (DUMMY_PLAYERS.size() > 64) {
                DUMMY_PLAYERS.clear();
            }
            String fullKey = instanceKey + "|" + contents.modelId() + "|" + contents.textureId();
            DummyYsmPlayer dummy = DUMMY_PLAYERS.get(fullKey);
            if (dummy == null || dummy.level() != mc.level) {
                GameProfile gp = new GameProfile(UUID.nameUUIDFromBytes(fullKey.getBytes()), "");
                dummy = new DummyYsmPlayer((ClientLevel) mc.level, gp);
                dummy.setId(nextDummyEntityId--);
                DUMMY_PLAYERS.put(fullKey, dummy);
            }

            dummy.setInvisible(false);
            dummy.setOnGround(true);
            dummy.setDeltaMovement(Vec3.ZERO);
            dummy.bob = 0.0F;
            dummy.oBob = 0.0F;
            dummy.setItemSlot(EquipmentSlot.MAINHAND, mainHandItem == null ? ItemStack.EMPTY : mainHandItem);
            dummy.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            dummy.attackAnim = attackSwing;
            dummy.oAttackAnim = attackSwing;
            dummy.swinging = attackSwing > 0.01F;
            dummy.forceSitting = false;
            dummy.fakeVehicle = null;

            // Map standard YSM action names to entity pose/motion states so they evaluate properly!
            String animToPlay = extraAnim == null ? "" : extraAnim;
            boolean isCrouch = crouching || "sneak".equals(animToPlay);
            if ("sit".equals(animToPlay) || "ride".equals(animToPlay)) {
                dummy.setPose(Pose.STANDING);
                dummy.setSwimming(false);
                dummy.setSprinting(false);
                dummy.forceSitting = true;
                PodSeatEntity seat = getOrCreateFakeSeat((ClientLevel) mc.level);
                seat.setYRot(yaw);
                seat.yRotO = yaw;
                dummy.fakeVehicle = seat;
                dummy.walkAnimation.setSpeed(0.0F);
                dummy.walkAnimation.update(0.0F, 1.0F);
                dummy.walkAnimation.setSpeed(0.0F);
                isCrouch = false;
                animToPlay = "";
            } else if ("swim".equals(animToPlay)) {
                dummy.setPose(Pose.SWIMMING);
                dummy.setSwimming(true);
                animToPlay = "";
            } else if ("sleep".equals(animToPlay)) {
                dummy.setPose(Pose.SLEEPING);
                dummy.setSwimming(false);
                animToPlay = "";
            } else if ("fly".equals(animToPlay)) {
                dummy.setPose(Pose.FALL_FLYING);
                dummy.setSwimming(false);
                animToPlay = "";
            } else if ("jump".equals(animToPlay)) {
                dummy.setPose(Pose.STANDING);
                dummy.setOnGround(false);
                dummy.setDeltaMovement(0.0, 0.35, 0.0);
                animToPlay = "";
            } else if ("walk".equals(animToPlay)) {
                dummy.setPose(isCrouch ? Pose.CROUCHING : Pose.STANDING);
                float spd = walkSpeed > 0.01F ? walkSpeed : 0.65F;
                dummy.walkAnimation.setSpeed(spd);
                dummy.walkAnimation.update(spd * 0.45F, 1.0F);
                animToPlay = "";
            } else if ("run".equals(animToPlay)) {
                dummy.setPose(Pose.STANDING);
                dummy.setSprinting(true);
                float spd = walkSpeed > 0.01F ? walkSpeed : 1.0F;
                dummy.walkAnimation.setSpeed(spd);
                dummy.walkAnimation.update(spd * 0.55F, 1.0F);
                animToPlay = "";
            } else {
                dummy.setPose(isCrouch ? Pose.CROUCHING : Pose.STANDING);
                dummy.setSwimming(false);
                dummy.setSprinting(false);
                if (!freezeAnimation && walkSpeed > 0.005F) {
                    dummy.walkAnimation.setSpeed(walkSpeed);
                    dummy.walkAnimation.update(walkSpeed * 0.45F, 1.0F);
                } else {
                    dummy.walkAnimation.setSpeed(0.0F);
                    dummy.walkAnimation.update(0.0F, 1.0F);
                    dummy.walkAnimation.setSpeed(0.0F);
                }
                if ("idle".equals(animToPlay) || "sneak".equals(animToPlay)) {
                    animToPlay = "";
                }
            }
            dummy.setShiftKeyDown(isCrouch);

            // Freeze at the exact captured frame tick (allow 4 init ticks so YSM sit/ride controller snaps into sitting pose, then freeze solid)
            boolean settlingFrozenPose = false;
            if (freezeAnimation) {
                if (dummy.forceSitting && dummy.frozenInitTicks < 4) {
                    dummy.frozenInitTicks++;
                    dummy.tickCount = dummy.frozenInitTicks;
                    settlingFrozenPose = true;
                } else {
                    dummy.tickCount = Math.max(0, frozenFrameTick);
                }
            } else {
                dummy.frozenInitTicks = 0;
                dummy.tickCount = mc.player != null ? mc.player.tickCount : 0;
            }

            dummy.setYRot(yaw);
            dummy.yRotO = yaw;
            dummy.yBodyRot = yaw;
            dummy.yBodyRotO = yaw;
            dummy.yHeadRot = yaw + headYawOffset;
            dummy.yHeadRotO = yaw + headYawOffset;
            dummy.setXRot(headPitch);
            dummy.xRotO = headPitch;

            if (YsmBridge.isDefaultModelRefMissing()) {
                YsmBridge.ensureDefaultModelRef(dummy);
            }
            boolean effectiveFreeze = freezeAnimation && !settlingFrozenPose;
            boolean loadedNonDefault = YsmBridge.updateClientPlayerYsm(dummy, contents.modelId(), contents.textureId(), animToPlay, effectiveFreeze ? 0.0F : partialTick, effectiveFreeze);

            Object renderer = getYsmRendererMethod.invoke(null);
            if (renderer != null) {
                if (hideGoblinWeapons) {
                    YsmBridge.setGoblinWeaponBonesHidden(dummy, true);
                }
                try {
                    renderYsmPlayerMethod.invoke(renderer, dummy, yaw, effectiveFreeze ? 0.0F : partialTick, poseStack, buffer, packedLight);
                } finally {
                    if (hideGoblinWeapons) {
                        YsmBridge.setGoblinWeaponBonesHidden(dummy, false);
                    }
                }
                return loadedNonDefault && YsmBridge.isPlayerLoadedNonDefault(dummy);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean renderYsmModelInGui(
            GuiGraphics graphics,
            String instanceKey,
            String modelId,
            String textureId,
            int centerX,
            int bottomY,
            float scale,
            float yawDeg
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || modelId == null || modelId.isBlank()) return false;
        BodyContents dummyContents = BodyContents.createFresh(
                modelId,
                (textureId == null || textureId.isBlank()) ? "-" : textureId,
                modelId,
                ""
        );

        graphics.flush();
        PoseStack ps = graphics.pose();
        ps.pushPose();
        ps.translate(centerX, bottomY, 150.0F);
        ps.scale(scale, scale, -scale);
        ps.mulPose(Axis.ZP.rotationDegrees(180.0F));
        ps.mulPose(Axis.XP.rotationDegrees(-8.0F));
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));

        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher erd = mc.getEntityRenderDispatcher();
        erd.setRenderShadow(false);
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        boolean ok = false;
        try {
            ok = renderYsmModel(
                    instanceKey,
                    dummyContents,
                    180.0F,
                    0.0F,
                    0.0F,
                    false,
                    "idle",
                    false,
                    0,
                    0.0F,
                    ps,
                    buffer,
                    15728880
            );
            buffer.endBatch();
        } catch (Throwable ignored) {
        } finally {
            erd.setRenderShadow(true);
            ps.popPose();
            Lighting.setupFor3DItems();
        }
        return ok;
    }
}
