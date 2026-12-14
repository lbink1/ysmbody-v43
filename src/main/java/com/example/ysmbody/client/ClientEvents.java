package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.logic.BodyLogicHandler;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.logic.BrainwashSpeechData;
import com.example.ysmbody.logic.LewdSpeechData;
import com.example.ysmbody.network.PodStrugglePayload;
import com.example.ysmbody.logic.YsmBridge;
import com.example.ysmbody.logic.YsmModelCatalog;
import com.example.ysmbody.network.OpenBodyMenuPayload;
import com.example.ysmbody.network.PurchaseBodyPayload;
import com.example.ysmbody.network.RequestShopStatePayload;
import com.example.ysmbody.network.SyncYsmModelsPayload;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.example.ysmbody.menu.BodyStatusMenu;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import com.example.ysmbody.network.LeaveFixedDildoPayload;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import com.example.ysmbody.entity.HollowBodyEntity;
import com.example.ysmbody.entity.PodSeatEntity;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.entity.Pose;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;

@EventBusSubscriber(modid = YsmBodyMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static final ResourceLocation SLIME_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");
    private static SlimeModel<Slime> slimeOuterModel;
    private static SlimeModel<Slime> slimeInnerModel;

    private static Button ysmShopActionButton;
    private static Button invBodyButton;
    private static int clientLastEggGear = 0;
    private static int lastSyncedRevision = -1;
    private static boolean wasClimaxForcedSneak = false;
    private static float climaxVisualIntensity = 0.0F;
    private static boolean lastClimaxWasLevel2 = false;
    private static boolean wasPostTrainWeakSneak = false;
    private static boolean wasRidingPodSeat = false;
    private static int podMountGraceClientTicks = 0;
    private static int podDismountStandClientTicks = 0;
    private static int postTrainPeakTicks = 0;
    private static int postTrainTwitchCooldown = 0;
    private static int postTrainTwitchActiveTicks = 0;
    private static float postTrainTwitchAmpScale = 1.0F;
    private static String activeBrainwashLine = "";
    private static int brainwashLineTimer = 0;
    private static int nextBrainwashLineCooldown = 100;
    private static float brainwashLineXFrac = 0.5F;
    private static float brainwashLineYFrac = 0.42F;
    private static float brainwashLineAngle = 0.0F;
    private static int podBurstFlashTicks = 0;
    private static int lastPodWavePhase = -1;
    private static int struggleDebounceTicks = 0;
    private static boolean wasInTrainingPod = false;
    private static volatile boolean clientInActiveTrainingPod = false;
    private static volatile boolean clientWearingBwHelmet = false;
    private static volatile float helmetExternalSoundFactor = 1.0F;
    private static boolean clientWasWearingBwHelmet = false;
    private static boolean clientHadBodyPrev = false;
    private static int helmetSoundFadeTicks = 0;
    private static int podHumFadeOutTicks = 0;

    private static String selectedModelId = "";
    private static String selectedTextureId = "-";
    private static String selectedDisplayName = "";

    public static final KeyMapping KEY_BODY_MENU = new KeyMapping(
            "key.ysmbody.open_body_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.ysmbody"
    );

    @EventBusSubscriber(modid = YsmBodyMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(YsmBodyMod.BODY_ENTITY.get(), BodyEntityRenderer::new);
            event.registerEntityRenderer(YsmBodyMod.HOLLOW_BODY_ENTITY.get(), HollowBodyRenderer::new);
            event.registerEntityRenderer(YsmBodyMod.CLIMAX_ARCHER_ENTITY.get(), ClimaxArcherRenderer::new);
            event.registerEntityRenderer(YsmBodyMod.GOBLIN_ENTITY.get(), GoblinRenderer::new);
            event.registerEntityRenderer(YsmBodyMod.POD_SEAT_ENTITY.get(), NoopRenderer::new);
            event.registerBlockEntityRenderer(YsmBodyMod.BODY_POD_BE.get(), BodyPodRenderer::new);
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY_BODY_MENU);
        }

        @SubscribeEvent
        public static void registerMenuScreens(RegisterMenuScreensEvent event) {
            event.register(YsmBodyMod.BODY_STATUS_MENU.get(), BodyStatusScreen::new);
            event.register(YsmBodyMod.LOVE_JUICE_COLLECTOR_MENU.get(), LoveJuiceCollectorScreen::new);
        }

        @SubscribeEvent
        public static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                net.minecraft.client.renderer.item.ItemProperties.register(
                        YsmBodyMod.LOVE_JUICE_BOTTLE.get(),
                        ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "pure_juice"),
                        (stack, level, entity, seed) -> com.example.ysmbody.item.LoveJuiceBottleItem.isMixedBottle(stack) ? 0.0F : 1.0F
                );
            });
        }
    }

    private static boolean isYsmMainOrPreviewScreen(Screen screen) {
        if (screen == null) return false;
        String name = screen.getClass().getName();
        return name.equals("com.elfmcys.yesstevemodel.O0o0Oo0Oo0Ooo0oO000o0OOO")
                || name.equals("com.elfmcys.yesstevemodel.OoO0O0O00OO00oooO0OOOoOO");
    }

    private static boolean isAnyYsmScreen(Screen screen) {
        if (screen == null) return false;
        String name = screen.getClass().getName();
        return name.startsWith("com.elfmcys.yesstevemodel.") && !name.contains("ysmbody");
    }

    private static boolean clientHasWonderTotem(Player player) {
        if (player == null) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(YsmBodyMod.WONDER_TOTEM.get()) && YsmBodyMod.isValidNewTotem(st)) {
                return true;
            }
        }
        return false;
    }

    private static BodyPodBlockEntity getPlayerTrainingPod(Player player) {
        if (player != null && player.getVehicle() instanceof PodSeatEntity seat) {
            if (player.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe && podBe.isTrainingActive()) {
                return podBe;
            }
        }
        return null;
    }

    private static float getPodWaveIntensity(BodyPodBlockEntity pod) {
        if (pod == null) return 0.0F;
        int phase = pod.getWavePhase();
        int dur = Math.max(100, pod.getWaveDuration());
        int buildupEnd = (int) ((dur - 40) * 0.72f);
        int timer = pod.getWaveTimer();
        if (phase == 0) {
            // 蓄力期：随进度从 0.25 平滑上升到 1.0
            float r = buildupEnd > 0 ? Mth.clamp((float) timer / buildupEnd, 0.0F, 1.0F) : 0.5F;
            return 0.25F + 0.75F * r * r;
        } else if (phase == 1) {
            // 爆发期：峰值 1.0
            return 1.0F;
        } else {
            // 余韵期：在 40 ticks 内从 1.0 平滑缓和回 0.18
            int burstEnd = dur - 40;
            float r = Mth.clamp((float) (timer - burstEnd) / 40.0F, 0.0F, 1.0F);
            return 1.0F - 0.82F * r;
        }
    }

    private static final class ScaledVolumeSoundInstance implements SoundInstance {
        private final SoundInstance delegate;
        private final float scale;

        private ScaledVolumeSoundInstance(SoundInstance delegate, float scale) {
            this.delegate = delegate;
            this.scale = scale;
        }

        @Override
        public ResourceLocation getLocation() { return delegate.getLocation(); }
        @Nullable
        @Override
        public WeighedSoundEvents resolve(SoundManager manager) { return delegate.resolve(manager); }
        @Override
        public Sound getSound() { return delegate.getSound(); }
        @Override
        public SoundSource getSource() { return delegate.getSource(); }
        @Override
        public boolean isLooping() { return delegate.isLooping(); }
        @Override
        public boolean isRelative() { return delegate.isRelative(); }
        @Override
        public int getDelay() { return delegate.getDelay(); }
        @Override
        public float getVolume() { return delegate.getVolume() * scale; }
        @Override
        public float getPitch() { return delegate.getPitch(); }
        @Override
        public double getX() { return delegate.getX(); }
        @Override
        public double getY() { return delegate.getY(); }
        @Override
        public double getZ() { return delegate.getZ(); }
        @Override
        public Attenuation getAttenuation() { return delegate.getAttenuation(); }
        @Override
        public boolean canStartSilent() { return delegate.canStartSilent(); }
        @Override
        public boolean canPlaySound() { return delegate.canPlaySound(); }
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (event.getSound() == null) return;
        ResourceLocation loc = event.getSound().getLocation();
        String path = loc.getPath();

        if (clientInActiveTrainingPod) {
            // 舱内彻底隔绝外部声音，仅放行内部沉浸式调教音效
            boolean allowed = path.contains("bee.loop")
                    || path.contains("warden.heartbeat")
                    || path.contains("dripstone")
                    || path.contains("chain")
                    || path.contains("note_block.bell")
                    || path.contains("experience_orb")
                    || path.contains("beacon")
                    || path.contains("conduit")
                    || path.contains("amethyst")
                    || path.contains("slime")
                    || path.contains("honey")
                    || path.contains("bubble_column")
                    || path.contains("iron_door");
            if (!allowed) {
                event.setSound(null);
            }
            return;
        }

        if (clientWearingBwHelmet) {
            // 特殊装备栏物品音效（跳蛋嗡鸣、滴水）、心跳声、以及穿戴头盔音效不算外部环境音，直接放行
            boolean internalSound = path.contains("bee.loop")
                    || path.contains("dripstone")
                    || path.contains("warden.heartbeat")
                    || path.contains("nipple_bell")
                    || path.contains("armor.equip");
            if (!internalSound) {
                float factor = helmetExternalSoundFactor;
                if (factor <= 0.01F) {
                    event.setSound(null);
                } else if (factor < 0.99F) {
                    event.setSound(new ScaledVolumeSoundInstance(event.getSound(), factor));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            boolean inPod = getPlayerTrainingPod(mc.player) != null;
            boolean wearingHelmet = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD));
            if (inPod || wearingHelmet) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGuiLayerPost(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean wearingHelmet = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD));
        boolean inPod = getPlayerTrainingPod(mc.player) != null;
        if (!wearingHelmet && !inPod) return;

        GuiGraphics hudGraphics = event.getGuiGraphics();
        int screenW = hudGraphics.guiWidth();
        int screenH = hudGraphics.guiHeight();
        hudGraphics.flush();
        hudGraphics.pose().pushPose();
        hudGraphics.pose().translate(0.0F, 0.0F, 350.0F);
        int hbX = screenW / 2 - 91;
        int hbY = screenH - 22;
        for (int slot = 0; slot < 9; slot++) {
            renderBigHeartSlotOverlay(hudGraphics, mc.font, hbX + 3 + slot * 20, hbY + 3);
        }
        if (!mc.player.getOffhandItem().isEmpty()) {
            renderBigHeartSlotOverlay(hudGraphics, mc.font, hbX - 26, hbY + 3);
        }
        hudGraphics.pose().popPose();
        hudGraphics.flush();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        if (event.getEntity() == null || event.getEntity().isSpectator()) return;
        Player p = event.getEntity();
        BodyPodBlockEntity pod = getPlayerTrainingPod(p);
        if (pod != null && pod.isLocked()) {
            var inp = event.getInput();
            boolean pressedMove = inp.up || inp.down || inp.left || inp.right || inp.shiftKeyDown || inp.jumping;
            if (pressedMove) {
                if (struggleDebounceTicks <= 0) {
                    struggleDebounceTicks = 14;
                    PacketDistributor.sendToServer(new PodStrugglePayload());
                }
                inp.up = false;
                inp.down = false;
                inp.left = false;
                inp.right = false;
                inp.forwardImpulse = 0.0F;
                inp.leftImpulse = 0.0F;
                inp.shiftKeyDown = false;
                inp.jumping = false;
            }
            return;
        }
        // 在柜子或洗脑舱内（即使未上锁），高潮或虚弱绝不强制按 Shift，防止意外直接下舱
        if (p.getVehicle() instanceof PodSeatEntity) {
            if (podMountGraceClientTicks > 0) {
                event.getInput().shiftKeyDown = false;
            }
            return;
        }
        if (podDismountStandClientTicks > 0) {
            event.getInput().shiftKeyDown = false;
            return;
        }
        PlayerBodyAttachment att = p.getData(YsmBodyMod.PLAYER_BODY);
        if (att.getGoblinControlState() == 2) {
            var inp = event.getInput();
            inp.up = false;
            inp.down = false;
            inp.left = false;
            inp.right = false;
            inp.forwardImpulse = 0.0F;
            inp.leftImpulse = 0.0F;
            inp.shiftKeyDown = false;
            inp.jumping = false;
            return;
        }
        if (att.isOnFixedDildo()) {
            var inp = event.getInput();
            if (inp.jumping) {
                att.clearFixedDildo();
                PacketDistributor.sendToServer(new LeaveFixedDildoPayload());
                return;
            }
            inp.up = false;
            inp.down = false;
            inp.left = false;
            inp.right = false;
            inp.forwardImpulse = 0.0F;
            inp.leftImpulse = 0.0F;
            return;
        }
        if (att.getPostTrainWeakTicks() > 0) {
            event.getInput().shiftKeyDown = true;
            event.getInput().jumping = false;
        } else if (p.hasEffect(YsmBodyMod.CLIMAX_EFFECT) && !BodyLogicHandler.hasClimaxClarityCharm(p)) {
            event.getInput().shiftKeyDown = true;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (KEY_BODY_MENU.consumeClick()) {
            PacketDistributor.sendToServer(new OpenBodyMenuPayload());
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (mc.player.getData(YsmBodyMod.PLAYER_BODY).getGoblinControlState() == 2 && mc.options != null) {
                mc.options.keyAttack.setDown(false);
                mc.options.keyUse.setDown(false);
                mc.options.keySprint.setDown(false);
            }
            if (struggleDebounceTicks > 0) struggleDebounceTicks--;
            if (podBurstFlashTicks > 0) podBurstFlashTicks--;

            // 外部准星对准正在调教的洗脑舱时，在 ActionBar 显示进度
            if (mc.hitResult instanceof BlockHitResult bhr && mc.level != null && getPlayerTrainingPod(mc.player) == null) {
                var st = mc.level.getBlockState(bhr.getBlockPos());
                if (st.getBlock() instanceof BodyPodBlock podBlock && podBlock.getPodType() == BodyPodBlock.PodType.BRAINWASH) {
                    BlockPos basePos = BodyPodBlock.getBasePos(bhr.getBlockPos(), st);
                    if (mc.level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe && podBe.isTrainingActive()) {
                        int pct = Math.min(100, (int) (podBe.getTrainingProgress() * 100.0f));
                        mc.player.displayClientMessage(Component.literal("§d洗脑调教中... " + pct + "%"), true);
                    }
                }
            }

            // 进柜子或洗脑舱时：取消第三人称视角（强制第一人称），并限制视角转向范围，防止玩家转头看到自己的脸
            if (mc.player.getVehicle() instanceof PodSeatEntity seat) {
                if (!wasRidingPodSeat) {
                    wasRidingPodSeat = true;
                    podMountGraceClientTicks = 6;
                    mc.player.setShiftKeyDown(false);
                    mc.player.setPose(Pose.STANDING);
                } else if (podMountGraceClientTicks > 0) {
                    podMountGraceClientTicks--;
                }
                if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                }
                float baseYaw = seat.getFacingYaw();
                float relYaw = Mth.wrapDegrees(mc.player.getYRot() - baseYaw);
                float clampedRel = Mth.clamp(relYaw, -55.0F, 55.0F);
                if (Math.abs(clampedRel - relYaw) > 0.01F) {
                    mc.player.setYRot(baseYaw + clampedRel);
                    mc.player.yRotO = mc.player.getYRot();
                }
                float clampedPitch = Mth.clamp(mc.player.getXRot(), -25.0F, 72.0F);
                if (Math.abs(clampedPitch - mc.player.getXRot()) > 0.01F) {
                    mc.player.setXRot(clampedPitch);
                    mc.player.xRotO = clampedPitch;
                }
            } else {
                if (wasRidingPodSeat) {
                    wasRidingPodSeat = false;
                    podDismountStandClientTicks = 3;
                    if (mc.options != null) mc.options.keyShift.setDown(false);
                    mc.player.setShiftKeyDown(false);
                    mc.player.setPose(Pose.STANDING);
                } else if (podDismountStandClientTicks > 0) {
                    podDismountStandClientTicks--;
                    if (mc.options != null) mc.options.keyShift.setDown(false);
                    mc.player.setShiftKeyDown(false);
                    mc.player.setPose(Pose.STANDING);
                }
                podMountGraceClientTicks = 0;
            }

            // 调教结束后虚弱期禁奔跑，结束时确保恢复站姿；并平滑推进抽搐冷却与幅度衰减
            PlayerBodyAttachment postAtt = mc.player.getData(YsmBodyMod.PLAYER_BODY);
            int remAfterglow = Math.max(postAtt.getPostTrainAfterglowTicks(), postAtt.getPostTrainWeakTicks());
            if (remAfterglow > 0) {
                if (remAfterglow > postTrainPeakTicks) {
                    postTrainPeakTicks = remAfterglow;
                }
                float decayProg = 1.0F - Mth.clamp((float) remAfterglow / Math.max(1.0F, (float) postTrainPeakTicks), 0.0F, 1.0F);
                // 抽搐幅度随时间平缓衰减：1.0 -> 0.65（变化柔和，不会太突兀）
                postTrainTwitchAmpScale = 1.0F - 0.35F * decayProg;
                if (postTrainTwitchActiveTicks > 0) {
                    postTrainTwitchActiveTicks--;
                } else if (postTrainTwitchCooldown > 0) {
                    postTrainTwitchCooldown--;
                } else {
                    postTrainTwitchActiveTicks = 7;
                    // 抽搐间隔随时间平缓拉长：70 ticks (3.5s) -> 105 ticks (5.25s)
                    postTrainTwitchCooldown = (int) (70 + 35 * decayProg);
                }
            } else {
                postTrainPeakTicks = 0;
                postTrainTwitchCooldown = 0;
                postTrainTwitchActiveTicks = 0;
                postTrainTwitchAmpScale = 1.0F;
            }
            if (postAtt.getPostTrainWeakTicks() > 0) {
                wasPostTrainWeakSneak = true;
                mc.player.setSprinting(false);
                if (mc.options.keySprint.isDown()) mc.options.keySprint.setDown(false);
                if (!(mc.player.getVehicle() instanceof PodSeatEntity) && podDismountStandClientTicks <= 0) {
                    mc.player.setShiftKeyDown(true);
                    if (mc.player.getPose() != Pose.CROUCHING) {
                        mc.player.setPose(Pose.CROUCHING);
                    }
                }
            } else if (wasPostTrainWeakSneak) {
                wasPostTrainWeakSneak = false;
                if (mc.options != null) mc.options.keyShift.setDown(false);
                mc.player.setShiftKeyDown(false);
                mc.player.setPose(Pose.STANDING);
            }
            if (postAtt.getPostTrainAfterglowTicks() > 0 && mc.level != null
                    && mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.002
                    && mc.player.tickCount % 18 == 0) {
                float yawR = (float) Math.toRadians(mc.player.getYRot());
                double hx = mc.player.getX() - Math.sin(yawR) * 0.55 + (mc.player.getRandom().nextDouble() - 0.5) * 0.7;
                double hy = mc.player.getY() + 0.95 + mc.player.getRandom().nextDouble() * 0.45;
                double hz = mc.player.getZ() + Math.cos(yawR) * 0.55 + (mc.player.getRandom().nextDouble() - 0.5) * 0.7;
                mc.level.addParticle(ParticleTypes.HEART, hx, hy, hz, 0.0, 0.03, 0.0);
            }

            // 舱内调教客户端沉浸式台词 & 内部音效循环
            BodyPodBlockEntity curPod = getPlayerTrainingPod(mc.player);
            clientInActiveTrainingPod = (curPod != null);
            boolean hasBodyNow = mc.player.getData(YsmBodyMod.PLAYER_BODY).hasBody();
            boolean wearingBwHelmetTick = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD));
            if (wearingBwHelmetTick && !clientWasWearingBwHelmet) {
                if (!clientHadBodyPrev && hasBodyNow) {
                    // 进入本身就戴着洗脑头盔的身体：外部环境音直接消失，不渐变
                    helmetSoundFadeTicks = 0;
                    helmetExternalSoundFactor = 0.0F;
                } else {
                    // 手动戴上洗脑头盔：外部环境音在 3 秒 (60 ticks) 内越来越低直至消失
                    helmetSoundFadeTicks = 60;
                    helmetExternalSoundFactor = 1.0F;
                }
            } else if (wearingBwHelmetTick) {
                if (helmetSoundFadeTicks > 0) {
                    helmetSoundFadeTicks--;
                    helmetExternalSoundFactor = helmetSoundFadeTicks / 60.0F;
                } else {
                    helmetExternalSoundFactor = 0.0F;
                }
            } else {
                helmetSoundFadeTicks = 0;
                helmetExternalSoundFactor = 1.0F;
            }
            clientWasWearingBwHelmet = wearingBwHelmetTick;
            clientHadBodyPrev = hasBodyNow;
            clientWearingBwHelmet = wearingBwHelmetTick;

            // 穿戴洗脑头盔（且不在洗脑舱内）时，播放与屏幕中央爱心跳动频率（16 tick 周期）完全同步的心跳声
            if (wearingBwHelmetTick && curPod == null && (mc.player.tickCount % 16 == 2)) {
                mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.WARDEN_HEARTBEAT, 0.96F, 0.52F));
            }
            if (curPod != null || wearingBwHelmetTick) {
                if (brainwashLineTimer > 0) brainwashLineTimer--;
                nextBrainwashLineCooldown--;
                if (nextBrainwashLineCooldown <= 0) {
                    activeBrainwashLine = BrainwashSpeechData.getRandomLine(mc.player.getRandom());
                    brainwashLineTimer = 95;
                    brainwashLineXFrac = 0.22F + mc.player.getRandom().nextFloat() * 0.56F;
                    brainwashLineYFrac = 0.20F + mc.player.getRandom().nextFloat() * 0.56F;
                    brainwashLineAngle = (mc.player.getRandom().nextFloat() - 0.5F) * 52.0F;
                    nextBrainwashLineCooldown = 200 + mc.player.getRandom().nextInt(201);
                }
            } else {
                activeBrainwashLine = "";
                brainwashLineTimer = 0;
            }
            if (curPod != null) {
                wasInTrainingPod = true;
                podHumFadeOutTicks = 0;
                int phase = curPod.getWavePhase();
                int punish = curPod.getPunishmentLevel();
                float prog = curPod.getTrainingProgress();
                float waveIntensity = getPodWaveIntensity(curPod);

                // 爆发期瞬间闪白 + 催眠失神水波与水晶共鸣音
                if (phase == 1 && lastPodWavePhase != 1) {
                    podBurstFlashTicks = 14;
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.AMETHYST_BLOCK_CHIME, 0.72f + prog * 0.25f, 0.65f));
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.85f, 0.45f));
                }
                lastPodWavePhase = phase;

                // 爆发期满屏 3D 爱心粒子
                if (phase == 1 && mc.level != null) {
                    for (int k = 0; k < 4; k++) {
                        double px = mc.player.getX() + (mc.player.getRandom().nextDouble() - 0.5) * 1.4;
                        double py = mc.player.getEyeY() + (mc.player.getRandom().nextDouble() - 0.4) * 0.9;
                        double pz = mc.player.getZ() + (mc.player.getRandom().nextDouble() - 0.5) * 1.4;
                        mc.level.addParticle(ParticleTypes.HEART, px, py, pz, 0.0, 0.05, 0.0);
                    }
                }

                // 1. 密闭舱体低频空间共鸣（水下/能量腔体包覆感，始终轻柔环绕）
                if (mc.player.tickCount % 70 == 0) {
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.CONDUIT_AMBIENT, 0.68f + prog * 0.18f, 0.26f));
                }
                if (mc.player.tickCount % 90 == 30) {
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BEACON_AMBIENT, 0.55f + waveIntensity * 0.15f, 0.20f));
                }

                // 2. 内部震动嗡鸣与催眠风铃（随波峰强度平滑增强，余韵期骤停制造强烈反差）
                if (phase != 2) {
                    if (mc.player.tickCount % 16 == 0) {
                        float pitch = 0.38f + waveIntensity * 0.34f + punish * 0.04f;
                        float vol = 0.11f + waveIntensity * 0.15f + punish * 0.04f;
                        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BEE_LOOP, pitch, vol));
                    }
                    // 蓄力与爆发期夹杂空灵的催眠水晶微响
                    int chimeInterval = (phase == 1) ? 26 : 54;
                    if (mc.player.tickCount % chimeInterval == 0) {
                        float cPitch = 0.80f + mc.player.getRandom().nextFloat() * 0.45f;
                        float cVol = 0.16f + waveIntensity * 0.22f;
                        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.AMETHYST_BLOCK_CHIME, cPitch, cVol));
                    }
                }

                // 3. 随波峰加速加重的贴耳心跳
                int hbInterval = Math.max(8, (int) (26 - waveIntensity * 14 - punish * 2));
                if (mc.player.tickCount % hbInterval == 0) {
                    float hbVol = Math.min(1.0f, 0.26f + waveIntensity * 0.55f + prog * 0.15f + punish * 0.06f);
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.WARDEN_HEARTBEAT, 0.86f + waveIntensity * 0.26f, hbVol));
                }

                // 4. 层次感滴水 + 蓄力后期/爆发期湿润黏腻微声
                int dripInterval = Math.max(5, (int) (22 - waveIntensity * 14 - prog * 4));
                if (mc.player.tickCount % dripInterval == 0) {
                    float dripVol = 0.28f + waveIntensity * 0.48f;
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 0.96f + mc.player.getRandom().nextFloat() * 0.24f, dripVol));
                }
                if (phase == 1 || (phase == 0 && waveIntensity > 0.62f)) {
                    int wetInterval = (phase == 1) ? 9 : 18;
                    if (mc.player.tickCount % wetInterval == 3) {
                        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.SLIME_SQUISH_SMALL, 1.35f + mc.player.getRandom().nextFloat() * 0.30f, 0.16f + waveIntensity * 0.18f));
                    }
                    if (mc.player.tickCount % (wetInterval + 5) == 0) {
                        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.90f + mc.player.getRandom().nextFloat() * 0.25f, 0.22f + waveIntensity * 0.20f));
                    }
                    if (phase == 1 && mc.player.tickCount % 14 == 0) {
                        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.HONEY_BLOCK_SLIDE, 1.25f + mc.player.getRandom().nextFloat() * 0.20f, 0.22f));
                    }
                }
            } else if (wasInTrainingPod) {
                wasInTrainingPod = false;
                lastPodWavePhase = -1;
                // 结束后震动声在 2 秒（40 ticks）内逐渐消失
                podHumFadeOutTicks = 40;
            } else if (podHumFadeOutTicks > 0) {
                podHumFadeOutTicks--;
                if (podHumFadeOutTicks % 10 == 0 && podHumFadeOutTicks > 0) {
                    float fade = podHumFadeOutTicks / 40.0f;
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BEE_LOOP, 0.32f + fade * 0.12f, 0.14f * fade));
                }
                if (podHumFadeOutTicks == 0) {
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.AMBIENT);
                }
            }
            if (mc.player.tickCount % 20 == 5) {
                java.util.Map<String, String> payloadMap = YsmBridge.buildClientSyncPayloadMap();
                int rev = YsmBridge.getClientModelsRevision();
                if (!payloadMap.isEmpty() && rev != lastSyncedRevision) {
                    lastSyncedRevision = rev;
                    PacketDistributor.sendToServer(new SyncYsmModelsPayload(payloadMap));
                }
            }
            // 高跟鞋允许进入奔跑状态以加快脚步频率（服务端已抵消奔跑加速效果）
        MobEffectInstance climaxInst = mc.player.isSpectator() ? null : mc.player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            if (mc.player.isSpectator()) {
                climaxVisualIntensity = 0.0F;
            }
            boolean hasClarity = BodyLogicHandler.hasClimaxClarityCharm(mc.player);
            if (climaxInst != null) {
                climaxVisualIntensity = hasClarity ? 0.0F : 1.0F;
                lastClimaxWasLevel2 = climaxInst.getAmplifier() >= 1;
                if (!hasClarity && !(mc.player.getVehicle() instanceof PodSeatEntity) && podDismountStandClientTicks <= 0) {
                    mc.player.setShiftKeyDown(true);
                    mc.player.setPose(Pose.CROUCHING);
                    if (mc.options != null && mc.screen == null) {
                        mc.options.keyShift.setDown(true);
                    }
                    wasClimaxForcedSneak = true;
                }
            } else {
                if (climaxVisualIntensity > 0.0F) {
                    // Smooth ~2.25 second (45-tick) recovery fade from climax blur/FOV back to normal vision
                    climaxVisualIntensity = Math.max(0.0F, climaxVisualIntensity - (1.0F / 60.0F));
                }
                if (wasClimaxForcedSneak) {
                    wasClimaxForcedSneak = false;
                    if (mc.options != null) {
                        mc.options.keyShift.setDown(false);
                    }
                    mc.player.setShiftKeyDown(false);
                }
            }

            if (mc.level != null && climaxInst != null) {
                boolean climax2 = climaxInst.getAmplifier() >= 1;
                int spawnCount = climax2 ? 3 : (mc.player.tickCount % 2 == 0 ? 1 : 0);
                float yawRad = (float) Math.toRadians(mc.player.getYRot());
                double fwdX = -Math.sin(yawRad);
                double fwdZ = Math.cos(yawRad);
                double rightX = Math.cos(yawRad);
                double rightZ = Math.sin(yawRad);

                for (int k = 0; k < spawnCount; k++) {
                    double forwardDist = 0.50 + mc.player.getRandom().nextDouble() * 0.90;
                    double sideOffset = (mc.player.getRandom().nextDouble() - 0.5) * 1.25;
                    double yOffset = (mc.player.getRandom().nextDouble() - 0.35) * 0.80;

                    double px = mc.player.getX() + fwdX * forwardDist + rightX * sideOffset;
                    double py = mc.player.getEyeY() + yOffset;
                    double pz = mc.player.getZ() + fwdZ * forwardDist + rightZ * sideOffset;

                    mc.level.addParticle(ParticleTypes.HEART, px, py, pz, 0.0, climax2 ? 0.06 : 0.04, 0.0);
                }
            }

            // 强制将当前世界内【所有玩家】的 YSM 模型锁定为其实际穿戴的身体（每10tick校验一次，避免高频反射卡顿）
            if (mc.level != null && mc.player.tickCount % 10 == 0) {
                for (Player p : mc.level.players()) {
                    PlayerBodyAttachment pAtt = p.getData(YsmBodyMod.PLAYER_BODY);
                    if (pAtt.hasBody()) {
                        BodyContents pWorn = pAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                        if (pWorn != null && pWorn.modelId() != null && !pWorn.modelId().isBlank()) {
                            YsmBridge.enforceClientPlayerYsm(p, pWorn.modelId(), pWorn.textureId());
                        }
                    } else {
                        YsmBridge.enforceClientPlayerYsm(p, "default", "-");
                    }
                }
            }

            PlayerBodyAttachment att = mc.player.getData(YsmBodyMod.PLAYER_BODY);
            int activeGear = 0;
            if (att.hasBody()) {
                BodyContents worn = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (worn != null) {
                    if (!worn.specialSlot().isEmpty()) {
                        if (worn.specialSlot().is(YsmBodyMod.VIBRATOR_EGG.get())) {
                            activeGear = Math.max(activeGear, 2);
                        } else if (worn.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || worn.specialSlot().is(YsmBodyMod.VIBRATING_DILDO.get())) {
                            RemoteEggData d = worn.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                            if (d != null && d.enabled()) {
                                activeGear = Math.max(activeGear, d.clampedGear());
                            }
                        }
                    }
                    if (!worn.nippleSlot().isEmpty() && worn.nippleSlot().is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
                        RemoteEggData d = worn.nippleSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                        if (d != null && d.enabled()) {
                            activeGear = Math.max(activeGear, d.clampedGear());
                        }
                    }
                }
            }

            // Centered uniform hum scaled by active gear (Gear 1 = 0.03F, Gear 2 = 0.09F, Gear 3 = 0.20F); stops immediately when off/unequipped or gear switches
            if (activeGear > 0) {
                boolean gearChanged = (activeGear != clientLastEggGear);
                if (gearChanged) {
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.AMBIENT);
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.PLAYERS);
                }
                clientLastEggGear = activeGear;
                if (gearChanged || mc.player.tickCount % 16 == 0) {
                    float vol = switch (activeGear) {
                        case 1 -> 0.03F;
                        case 3 -> 0.20F;
                        default -> 0.09F;
                    };
                    mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.BEE_LOOP, 0.45F, vol));
                }
            } else {
                if (clientLastEggGear != 0) {
                    clientLastEggGear = 0;
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.AMBIENT);
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.PLAYERS);
                } else if (mc.player.tickCount % 5 == 0) {
                    // Only stop local AMBIENT channel for wearer's own egg; leave PLAYERS channel open so nearby players/lying bodies can be heard!
                    mc.getSoundManager().stop(SoundEvents.BEE_LOOP.getLocation(), SoundSource.AMBIENT);
                }
            }
        }

        if (mc.player != null && isYsmMainOrPreviewScreen(mc.screen)) {
            hideRestrictedShopWidgets(mc.screen);
            YsmBridge.SelectedModelInfo subInfo = YsmBridge.extractFromPreviewSubScreen(mc.screen);
            if (subInfo != null) {
                if (YsmModelCatalog.isShopHiddenModel(subInfo.modelId(), subInfo.displayName())) {
                    selectedModelId = "";
                    selectedTextureId = "-";
                    selectedDisplayName = "";
                } else {
                    selectedModelId = subInfo.modelId();
                    selectedTextureId = subInfo.textureId();
                    if (selectedDisplayName.isEmpty() || selectedDisplayName.equals(selectedModelId)) {
                        selectedDisplayName = formatModelName(subInfo.modelId());
                    }
                }
            } else {
                boolean stillVisible = false;
                YsmBridge.SelectedModelInfo firstVisible = null;
                for (GuiEventListener child : mc.screen.children()) {
                    YsmBridge.SelectedModelInfo info = YsmBridge.extractFromModelCardWidget(child);
                    if (info != null) {
                        YsmBridge.recordClientKnownModel(info.modelId(), info.textureId(), info.displayName());
                        if (YsmModelCatalog.isShopHiddenModel(info.modelId(), info.displayName())) {
                            continue;
                        }
                        if (firstVisible == null) firstVisible = info;
                        if (info.modelId().equals(selectedModelId)) {
                            stillVisible = true;
                            break;
                        }
                    }
                }
                if (!stillVisible) {
                    if (firstVisible != null) {
                        selectedModelId = firstVisible.modelId();
                        selectedTextureId = firstVisible.textureId();
                        selectedDisplayName = firstVisible.displayName();
                    } else if (YsmModelCatalog.isShopHiddenModel(selectedModelId, selectedDisplayName)) {
                        selectedModelId = "";
                        selectedTextureId = "-";
                        selectedDisplayName = "";
                    }
                }
            }
            updateYsmOverlayButton();
        }
    }

    private static float getHeartbeatPulse(float ageTicks) {
        // Double-thump heartbeat cycle every ~16 ticks (~0.8s, ~75-90 BPM elevated pulse)
        float cycle = (ageTicks % 16.0F) / 16.0F;
        // Primary beat ("lub") around cycle = 0.12
        float d1 = (cycle - 0.12F) / 0.065F;
        float beat1 = (float) Math.exp(-d1 * d1);
        // Secondary beat ("dub") around cycle = 0.30
        float d2 = (cycle - 0.30F) / 0.055F;
        float beat2 = 0.65F * (float) Math.exp(-d2 * d2);
        return Mth.clamp(beat1 + beat2, 0.0F, 1.15F);
    }

    private static float getSmoothedClimaxFactor(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || BodyLogicHandler.hasClimaxClarityCharm(mc.player)) return 0.0F;
        if (mc.player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            return 1.0F;
        }
        if (climaxVisualIntensity <= 0.0F) return 0.0F;
        float t = Mth.clamp(climaxVisualIntensity - (partialTick / 60.0F), 0.0F, 1.0F);
        // Smoothstep easing curve for gradual return to normal vision
        return t * t * (3.0F - 2.0F * t);
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        MobEffectInstance climax = mc.player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        BodyPodBlockEntity pod = getPlayerTrainingPod(mc.player);
        float factor = getSmoothedClimaxFactor((float) event.getPartialTick());
        double podZoomOffset = 0.0;
        if (pod != null) {
            float waveIntensity = getPodWaveIntensity(pod);
            // 蓄力期视野轻微拉近（最多拉近 5.5°），余韵期缓和
            if (pod.getWavePhase() == 0) {
                podZoomOffset = waveIntensity * 5.5;
            } else if (pod.getWavePhase() == 1) {
                podZoomOffset = 6.5;
            } else {
                podZoomOffset = waveIntensity * 2.5;
            }
            factor = Math.max(factor, Math.min(1.0F, waveIntensity * (0.65F + pod.getPunishmentLevel() * 0.08F)));
        }
        float rawAge = mc.player.tickCount + (float) event.getPartialTick();
        double breathFov = 0.0;
        if (pod != null) {
            boolean intense = pod.getWavePhase() == 1 || climax != null;
            breathFov = intense ? Mth.sin(rawAge * 0.42F) * 2.8 : Mth.sin(rawAge * 0.14F) * 0.85;
        }
        if (factor > 0.001F || podZoomOffset > 0.01 || Math.abs(breathFov) > 0.001) {
            boolean level2 = (climax != null) ? (climax.getAmplifier() >= 1) : lastClimaxWasLevel2;
            float age = rawAge * (level2 ? 1.35F : 1.0F);
            float beat = getHeartbeatPulse(age);
            double baseFov = event.getFOV();
            event.setFOV(baseFov - podZoomOffset + breathFov - beat * (level2 ? 8.5 : 3.6) * factor);
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.getVehicle() instanceof PodSeatEntity seat) {
            float baseYaw = seat.getFacingYaw();
            float relYaw = Mth.wrapDegrees(event.getYaw() - baseYaw);
            event.setYaw(baseYaw + Mth.clamp(relYaw, -55.0F, 55.0F));
            event.setPitch(Mth.clamp(event.getPitch(), -25.0F, 72.0F));
        }
        MobEffectInstance climax = mc.player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        BodyPodBlockEntity pod = getPlayerTrainingPod(mc.player);
        float factor = getSmoothedClimaxFactor((float) event.getPartialTick());
        if (pod != null) {
            float cycleBoost = 1.0F + pod.getWaveCycleCount() * 0.08F;
            factor = Math.max(factor, Math.min(1.0F, getPodWaveIntensity(pod) * 0.75F * cycleBoost));
        }
        float rawAge = mc.player.tickCount + (float) event.getPartialTick();
        if (pod != null) {
            boolean intense = pod.getWavePhase() == 1 || climax != null;
            float breathPitch = intense ? Mth.sin(rawAge * 0.42F) * 2.1F : Mth.sin(rawAge * 0.14F) * 0.55F;
            float breathRoll = intense ? Mth.cos(rawAge * 0.35F) * 1.1F : Mth.cos(rawAge * 0.11F) * 0.25F;
            event.setPitch(event.getPitch() + breathPitch);
            event.setRoll(event.getRoll() + breathRoll);
        }
        // 调教结束后身体颤抖时屏幕同步轻微颤抖（幅度较小，频率与身体 4.2F 同步，别人看你的模型颤抖幅度不变）
        if (postTrainTwitchActiveTicks > 0) {
            float wave = Mth.sin(rawAge * 4.2F) * postTrainTwitchAmpScale;
            event.setYaw(event.getYaw() + wave * 0.55F);
            event.setRoll(event.getRoll() + wave * 0.70F);
            event.setPitch(event.getPitch() + Mth.cos(rawAge * 4.2F) * 0.35F * postTrainTwitchAmpScale);
        }
        int clientArousal = mc.player.getData(YsmBodyMod.PLAYER_BODY).getLewdArousal();
        if (clientArousal >= 30 && climax == null) {
            float aFactor = Mth.clamp((clientArousal - 30) / 70.0F, 0.0F, 1.0F);
            float aBeat = getHeartbeatPulse(rawAge * 1.15F);
            event.setPitch(event.getPitch() - aBeat * 0.45F * aFactor);
            event.setRoll(event.getRoll() + Mth.sin(rawAge * 0.25F) * (0.30F + aBeat * 0.35F) * aFactor);
        }
        if (factor > 0.001F) {
            boolean level2 = (climax != null) ? (climax.getAmplifier() >= 1) : lastClimaxWasLevel2;
            float age = rawAge * (level2 ? 1.35F : 1.0F);
            float beat = getHeartbeatPulse(age);
            float mult = (level2 ? 2.4F : 1.0F) * factor;
            float pitchThrob = (-beat * 0.55F + Mth.sin(age * 0.24F) * 0.25F) * mult;
            float rollSway = (Mth.sin(age * 0.20F) * (0.42F + beat * 0.32F)) * mult;
            event.setPitch(event.getPitch() + pitchThrob);
            event.setRoll(event.getRoll() + rollSway);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        MobEffectInstance climax = mc.player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float factor = getSmoothedClimaxFactor(pt);
        GuiGraphics hudGraphics = event.getGuiGraphics();
        int screenW = hudGraphics.guiWidth();
        int screenH = hudGraphics.guiHeight();
        BodyPodBlockEntity curPod = getPlayerTrainingPod(mc.player);
        boolean wearingBrainwashHelmet = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD));
        float hudAge = mc.player.tickCount + pt;
        float hudBeat = getHeartbeatPulse(hudAge);

        // 洗脑头盔：粉色催眠感扭曲（多层脉动同心催眠环 + 粉紫扭曲波浪）
        if (wearingBrainwashHelmet) {
            float time = hudAge * 0.32F;
            int pinkHazeAlpha = Mth.clamp((int) (55 + 20 * hudBeat), 0, 95);
            hudGraphics.fill(0, 0, screenW, screenH, (pinkHazeAlpha << 24) | 0xFF77BB);

            // 同心催眠波纹框（向内收缩）
            int cx = screenW / 2;
            int cy = screenH / 2;
            int maxR = Math.max(screenW, screenH) / 2;
            for (int k = 0; k < 6; k++) {
                float rFrac = (1.0f - ((hudAge * 0.018f + k / 6.0f) % 1.0f));
                int rw = (int) (maxR * rFrac);
                int rh = (int) ((screenH / 2.0f) * rFrac);
                int ringAlpha = Mth.clamp((int) (95 * (1.0f - Math.abs(rFrac - 0.5f) * 1.8f)), 15, 95);
                hudGraphics.renderOutline(cx - rw, cy - rh, rw * 2, rh * 2, (ringAlpha << 24) | 0xFF55BB);
            }
            // 扭曲波浪条
            int bands = 14;
            int bh = Math.max(1, screenH / bands);
            for (int i = 0; i < bands; i++) {
                float wave = Mth.sin(time * 1.8F + i * 0.85F);
                int stripAlpha = Mth.clamp((int) (20 + 22 * Math.abs(wave)), 0, 68);
                int off = (int) (wave * 18);
                hudGraphics.fill(Math.max(0, off), i * bh, Math.min(screenW, screenW + off), (i + 1) * bh + 1, (stripAlpha << 24) | 0xEE66CC);
            }
        }

        // 洗脑舱内部：粉色模糊 + 蓄力加速粉色波纹 + 爆发期闪白与满屏爱心 + 快捷栏边缘淡粉色暗角 + 粉色洗脑台词
        if (curPod != null) {
            int phase = curPod.getWavePhase();
            float prog = curPod.getTrainingProgress();
            float waveIntensity = getPodWaveIntensity(curPod);
            int basePink = Mth.clamp((int) (64 + prog * 55 + waveIntensity * 55 + hudBeat * 40), 0, 205);
            hudGraphics.fill(0, 0, screenW, screenH, (basePink << 24) | 0xFF88CC);

            // 粉色催眠波纹（蓄力期随 waveIntensity 加速收缩）
            float rippleSpeed = 0.015f + waveIntensity * 0.035f + curPod.getPunishmentLevel() * 0.005f;
            int rcx = screenW / 2;
            int rcy = screenH / 2;
            int maxR = Math.max(screenW, screenH) / 2;
            for (int k = 0; k < 5; k++) {
                float rFrac = 1.0f - ((hudAge * rippleSpeed + k / 5.0f) % 1.0f);
                int rw = (int) (maxR * rFrac);
                int rh = (int) ((screenH / 2.0f) * rFrac);
                int ra = Mth.clamp((int) ((65 + waveIntensity * 65) * (1.0f - Math.abs(rFrac - 0.5f) * 1.8f)), 12, 130);
                hudGraphics.renderOutline(rcx - rw, rcy - rh, rw * 2, rh * 2, (ra << 24) | 0xFF55BB);
            }

            if (phase == 1) {
                // 爆发期满屏飘动爱心 UI
                for (int hIdx = 0; hIdx < 16; hIdx++) {
                    int hx = (int) (((hIdx * 97 + hudAge * (2.5f + (hIdx % 3))) % Math.max(1, screenW)));
                    int hy = (int) (((hIdx * 61 - hudAge * (1.8f + (hIdx % 4)) % Math.max(1, screenH)) + screenH * 10) % Math.max(1, screenH));
                    hudGraphics.drawCenteredString(mc.font, (hIdx % 2 == 0) ? "♡" : "♥", hx, hy, 0xCCFF66B2);
                }
            }

            if (podBurstFlashTicks > 0) {
                int flashA = Mth.clamp((int) ((podBurstFlashTicks / 14.0f) * 195), 0, 195);
                hudGraphics.fill(0, 0, screenW, screenH, (flashA << 24) | 0xFFF0FA);
            }

            // 快捷栏边缘淡粉色暗角 (Vignette)
            int hotbarLeft = screenW / 2 - 96;
            int hotbarTop = screenH - 28;
            hudGraphics.fill(hotbarLeft - 10, hotbarTop - 6, hotbarLeft + 202, screenH, 0x55FF66B2);
            hudGraphics.renderOutline(hotbarLeft - 10, hotbarTop - 6, 212, 34, 0xAAFF88CC);

        }

        // 洗脑头盔或洗脑舱调教中：在屏幕随机区域、随机角度、较大字体弹出半透明粉色洗脑台词
        if ((curPod != null || wearingBrainwashHelmet) && brainwashLineTimer > 0 && !activeBrainwashLine.isEmpty()) {
            float alphaF = brainwashLineTimer < 16 ? (brainwashLineTimer / 16.0f) : (brainwashLineTimer > 79 ? ((95 - brainwashLineTimer) / 16.0f) : 1.0f);
            int txtA = Mth.clamp((int) (alphaF * 220), 10, 220);
            int color = (txtA << 24) | 0xFF88DD;
            hudGraphics.pose().pushPose();
            hudGraphics.pose().translate(screenW * brainwashLineXFrac, screenH * brainwashLineYFrac, 350.0F);
            hudGraphics.pose().mulPose(Axis.ZP.rotationDegrees(brainwashLineAngle));
            hudGraphics.pose().scale(1.95f, 1.95f, 1.0f);
            hudGraphics.drawCenteredString(mc.font, activeBrainwashLine, 0, 0, color);
            hudGraphics.pose().popPose();
        }

        // 洗脑舱调教中或戴着洗脑头盔：增大屏幕中央随心跳缩放的粉色 ♡ 准星
        if (curPod != null || wearingBrainwashHelmet) {
            float heartScale = 2.25f + hudBeat * 0.85f;
            hudGraphics.pose().pushPose();
            hudGraphics.pose().translate(screenW / 2.0f, screenH / 2.0f, 380.0F);
            hudGraphics.pose().scale(heartScale, heartScale, 1.0f);
            hudGraphics.drawCenteredString(mc.font, "♡", 0, -4, 0xFFFF44AA);
            hudGraphics.pose().popPose();
        }

        // 洗脑头盔或洗脑舱调教期间：快捷栏所有槽位（含物品与空槽）覆盖变成精致像素粉色爱心（Z=260确保在物品之上且不被裁剪）
        if (wearingBrainwashHelmet || curPod != null) {
            hudGraphics.flush();
            RenderSystem.disableDepthTest();
            hudGraphics.pose().pushPose();
            hudGraphics.pose().translate(0.0F, 0.0F, 260.0F);
            int hbX = screenW / 2 - 91;
            int hbY = screenH - 22;
            for (int slot = 0; slot < 9; slot++) {
                renderBigHeartSlotOverlay(hudGraphics, mc.font, hbX + 3 + slot * 20, hbY + 3);
            }
            if (!mc.player.getOffhandItem().isEmpty()) {
                renderBigHeartSlotOverlay(hudGraphics, mc.font, hbX - 26, hbY + 3);
            }
            hudGraphics.pose().popPose();
            hudGraphics.flush();
            RenderSystem.enableDepthTest();
        }
        int hudArousal = mc.player.getData(YsmBodyMod.PLAYER_BODY).getLewdArousal();
        if (hudArousal >= 20 && climax == null) {
            float aFrac = Mth.clamp((hudArousal - 20) / 80.0F, 0.0F, 1.0F);
            int pinkA = Mth.clamp((int) (aFrac * 90 + hudBeat * 30 * aFrac), 0, 125);
            hudGraphics.fill(0, 0, screenW, screenH, (pinkA << 24) | 0xFF77BB);
            if (hudArousal >= 35) {
                int borderThick = Math.max(2, (int) (3 + hudBeat * 5 * aFrac));
                int borderColor = (Mth.clamp((int) (130 + hudBeat * 110), 0, 240) << 24) | 0xFF44AA;
                hudGraphics.fill(0, 0, screenW, borderThick, borderColor);
                hudGraphics.fill(0, screenH - borderThick, screenW, screenH, borderColor);
                hudGraphics.fill(0, borderThick, borderThick, screenH - borderThick, borderColor);
                hudGraphics.fill(screenW - borderThick, borderThick, screenW, screenH - borderThick, borderColor);
            }
        }
        if (factor > 0.001F) {
            boolean level2 = (climax != null) ? (climax.getAmplifier() >= 1) : lastClimaxWasLevel2;
            GuiGraphics graphics = event.getGuiGraphics();
            int w = graphics.guiWidth();
            int h = graphics.guiHeight();
            float age = (mc.player.tickCount + pt) * (level2 ? 1.35F : 1.0F);
            float time = age * 0.42F;
            float beat = getHeartbeatPulse(age);
            float pulse = 0.5F + 0.5F * Mth.sin(time);

            int baseAlphaOffset = level2 ? 112 : 95;
            int rawHazeAlpha = Mth.clamp((int) (baseAlphaOffset + 24 * pulse + (level2 ? 36 : 32) * beat), 0, 168);
            int baseHazeAlpha = Mth.clamp((int) (rawHazeAlpha * factor), 0, 168);
            int baseHazeColor = (baseHazeAlpha << 24) | (curPod != null ? 0xFF88CC : (level2 ? 0xF7E8F2 : 0xF5F0F6));
            graphics.fill(0, 0, w, h, baseHazeColor);

            float ampScale = (level2 ? 1.12F : 0.95F) + beat * (level2 ? 0.68F : 0.55F);
            int hBarCount = 10;
            int hBarHeight = Math.max(1, h / hBarCount);
            for (int i = 0; i < hBarCount; i++) {
                float wave = Mth.sin(time * 1.6F + i * 0.72F);
                int stripAlpha = Mth.clamp((int) ((34 + 28 * Math.abs(wave)) * ampScale * factor), 0, 132);
                int stripColor = (stripAlpha << 24) | (curPod != null ? 0xFF99DD : 0xFFFFFF);
                int offset = (int) (wave * 16 * ampScale * factor);
                graphics.fill(Math.max(0, offset), i * hBarHeight, Math.min(w, w + offset), (i + 1) * hBarHeight + 1, stripColor);
            }

            int vBarCount = 12;
            int vBarWidth = Math.max(1, w / vBarCount);
            for (int j = 0; j < vBarCount; j++) {
                float wave = Mth.cos(time * 1.3F + j * 0.65F);
                int stripAlpha = Mth.clamp((int) ((26 + 22 * Math.abs(wave)) * ampScale * factor), 0, 118);
                int stripColor = (stripAlpha << 24) | (curPod != null ? 0xFF77BB : 0xEFE8F2);
                int offsetY = (int) (wave * 14 * ampScale * factor);
                graphics.fill(j * vBarWidth, Math.max(0, offsetY), (j + 1) * vBarWidth + 1, Math.min(h, h + offsetY), stripColor);
            }
        }
    }


    // 舱内第一人称重合模型已移至 BodyPodRenderer 中直接随舱体渲染，避免 RenderLevelStageEvent 调用 buf.endBatch() 引起渲染卡死

    private static boolean renderingToyHand = false;
    private static java.lang.reflect.Method renderArmWithItemMethod;
    private static boolean renderArmMethodChecked = false;

    private static java.lang.reflect.Method getRenderArmWithItemMethod() {
        if (!renderArmMethodChecked) {
            renderArmMethodChecked = true;
            try {
                renderArmWithItemMethod = net.minecraft.client.renderer.ItemInHandRenderer.class.getDeclaredMethod(
                        "renderArmWithItem",
                        net.minecraft.client.player.AbstractClientPlayer.class,
                        float.class,
                        float.class,
                        net.minecraft.world.InteractionHand.class,
                        float.class,
                        ItemStack.class,
                        float.class,
                        PoseStack.class,
                        net.minecraft.client.renderer.MultiBufferSource.class,
                        int.class
                );
                renderArmWithItemMethod.setAccessible(true);
            } catch (Throwable ignored) {
                renderArmWithItemMethod = null;
            }
        }
        return renderArmWithItemMethod;
    }

    private static List<Item> cachedSpecialToyItems = null;

    private static List<Item> getSpecialToyItems() {
        if (cachedSpecialToyItems == null) {
            List<Item> list = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (BodyStatusMenu.isSpecialAccessory(new ItemStack(item))) {
                    list.add(item);
                }
            }
            cachedSpecialToyItems = list;
        }
        return cachedSpecialToyItems;
    }

    private static ItemStack getBrainwashToyDisguise(ItemStack original) {
        if (original == null || original.isEmpty()) return ItemStack.EMPTY;
        List<Item> toys = getSpecialToyItems();
        if (toys.isEmpty()) return new ItemStack(YsmBodyMod.VIBRATOR_EGG.get());
        int idx = Math.floorMod(original.getItem().hashCode(), toys.size());
        return new ItemStack(toys.get(idx));
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!mc.player.getData(YsmBodyMod.PLAYER_BODY).hasBody() || mc.player.getVehicle() instanceof PodSeatEntity) {
            event.setCanceled(true);
            return;
        }
        if (renderingToyHand || event.getItemStack().isEmpty()) return;
        boolean brainwashed = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD))
                || getPlayerTrainingPod(mc.player) != null;
        if (brainwashed) {
            java.lang.reflect.Method m = getRenderArmWithItemMethod();
            if (m == null) return;
            event.setCanceled(true);
            ItemStack toyStack = getBrainwashToyDisguise(event.getItemStack());
            renderingToyHand = true;
            try {
                m.invoke(
                        mc.gameRenderer.itemInHandRenderer,
                        mc.player,
                        event.getPartialTick(),
                        event.getInterpolatedPitch(),
                        event.getHand(),
                        event.getSwingProgress(),
                        toyStack,
                        event.getEquipProgress(),
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight()
                );
            } catch (Throwable ignored) {
            } finally {
                renderingToyHand = false;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && (!mc.player.getData(YsmBodyMod.PLAYER_BODY).hasBody() || mc.player.getVehicle() instanceof PodSeatEntity)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.getVehicle() instanceof PodSeatEntity seat) {
            PlayerBodyAttachment seatAtt = player.getData(YsmBodyMod.PLAYER_BODY);
            if (seatAtt.hasBody()) {
                BodyContents seatContents = seatAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (seatContents != null) {
                    event.setCanceled(true);
                    float pt = event.getPartialTick();
                    float yaw = seat.getFacingYaw();
                    Direction facing = Direction.fromYRot(yaw);
                    Direction backDir = facing.getOpposite();
                    BlockPos podPos = seat.getPodPos();

                    // 与 BodyPodRenderer 完全一致的精确世界坐标（底座 1.6/16、前贴 10.8/16、缩放 0.78，绝不顶出舱顶）
                    double targetX = podPos.getX() + 0.5 + backDir.getStepX() * (2.8 / 16.0);
                    double targetY = podPos.getY() + (1.6 / 16.0);
                    double targetZ = podPos.getZ() + 0.5 + backDir.getStepZ() * (2.8 / 16.0);

                    double px = Mth.lerp(pt, player.xOld, player.getX());
                    double py = Mth.lerp(pt, player.yOld, player.getY());
                    double pz = Mth.lerp(pt, player.zOld, player.getZ());

                    float breatheY = 0.0F;
                    float shakeX = 0.0F;
                    float pHeadPitch = 0.0F;
                    float pHeadYaw = 0.0F;
                    if (player.level().getBlockEntity(podPos) instanceof BodyPodBlockEntity podBe && podBe.isTrainingActive()) {
                        float t = player.tickCount + pt;
                        float prog = podBe.getTrainingProgress();
                        breatheY = Mth.sin(t * (0.14F + prog * 0.12F)) * 0.012F;
                        if (podBe.getWavePhase() == 1 || player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
                            shakeX = Mth.sin(t * 3.8F) * 0.032F;
                        } else {
                            float pulse = Math.max(0.0F, Mth.sin(t * (0.35F + prog * 0.9F) * 0.25F));
                            shakeX = Mth.sin(t * 2.4F) * 0.009F * pulse;
                        }
                        if (prog < 0.6F) {
                            pHeadPitch = 34.0F * (1.0F - prog / 0.6F);
                        } else {
                            float ht = (prog - 0.6F) / 0.4F;
                            pHeadPitch = -28.0F * ht;
                            pHeadYaw = Mth.sin(t * 0.16F) * (14.0F * ht);
                        }
                    }

                    PoseStack ps = event.getPoseStack();
                    ps.pushPose();
                    ps.translate(targetX - px + shakeX, targetY - py + breatheY, targetZ - pz);
                    ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
                    ps.mulPose(Axis.XP.rotationDegrees(22.5F));
                    ps.scale(0.78F, 0.78F, 0.78F);
                    YsmDummyRenderer.renderYsmModel(
                            "pod_player_" + player.getId(),
                            seatContents,
                            180.0F,
                            pHeadYaw,
                            pHeadPitch,
                            false,
                            "idle",
                            true,
                            0,
                            pt,
                            ps,
                            event.getMultiBufferSource(),
                            event.getPackedLight()
                    );
                    ps.popPose();
                    return;
                }
            }
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        int playerRem = Math.max(att.getPostTrainAfterglowTicks(), att.getPostTrainWeakTicks());
        if (playerRem > 0) {
            Minecraft mcLocal = Minecraft.getInstance();
            boolean shouldTwitch;
            float ampScale;
            if (player == mcLocal.player) {
                shouldTwitch = postTrainTwitchActiveTicks > 0;
                ampScale = postTrainTwitchAmpScale;
            } else {
                float remFrac = Mth.clamp(playerRem / 3600.0F, 0.0F, 1.0F);
                int period = (int) (105 - 35 * remFrac);
                shouldTwitch = (player.tickCount % Math.max(70, period)) < 7;
                ampScale = 0.65F + 0.35F * remFrac;
            }
            if (shouldTwitch) {
                float t = player.tickCount + event.getPartialTick();
                event.getPoseStack().mulPose(Axis.YP.rotationDegrees((float) (Math.sin(t * 4.2) * 3.8 * ampScale)));
            }
        }
        MobEffectInstance climax = player.isSpectator() ? null : player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (climax != null) {
            boolean level2 = climax.getAmplifier() >= 1;
            float t = player.tickCount + event.getPartialTick();
            // Strider-style shivering (rapid Y-axis yaw oscillation like StriderRenderer.isShaking)
            float shakeDeg = (float) (Math.cos((double) t * 3.25) * (level2 ? 4.8 : 2.8));
            event.getPoseStack().mulPose(Axis.YP.rotationDegrees(shakeDeg));
        }
        if (!att.hasBody()) {
            event.setCanceled(true);
            Minecraft mc = Minecraft.getInstance();
            if (slimeOuterModel == null) {
                slimeOuterModel = new SlimeModel<>(mc.getEntityModels().bakeLayer(ModelLayers.SLIME_OUTER));
                slimeInnerModel = new SlimeModel<>(mc.getEntityModels().bakeLayer(ModelLayers.SLIME));
            }

            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            float yaw = player.yBodyRot;
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.scale(-0.45F, -0.45F, 0.45F);
            poseStack.translate(0.0, -1.501, 0.0);

            VertexConsumer innerVc = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(SLIME_TEXTURE));
            slimeInnerModel.renderToBuffer(poseStack, innerVc, event.getPackedLight(), OverlayTexture.NO_OVERLAY);

            VertexConsumer outerVc = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(SLIME_TEXTURE));
            slimeOuterModel.renderToBuffer(poseStack, outerVc, event.getPackedLight(), OverlayTexture.NO_OVERLAY);

            poseStack.popPose();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientInteractArmorStandSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getLevel().isClientSide && event.getTarget() instanceof ArmorStand stand) {
            if (ClientPacketHandler.armorStandData.containsKey(stand.getId())) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientInteractArmorStandGeneral(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide && event.getTarget() instanceof ArmorStand stand) {
            if (ClientPacketHandler.armorStandData.containsKey(stand.getId())) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }


    private static final java.util.Map<Integer, ItemStack[]> BRAINWASH_THIRD_PERSON_SAVED_HANDS = new java.util.HashMap<>();

    private static boolean isPlayerBrainwashedVisual(Player player) {
        if (player == null) return false;
        if (HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) {
            return true;
        }
        return getPlayerTrainingPod(player) != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPreBrainwashHands(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof Player targetPlayer)) return;
        if (!isPlayerBrainwashedVisual(targetPlayer)) return;
        ItemStack main = targetPlayer.getMainHandItem();
        ItemStack off = targetPlayer.getOffhandItem();
        if (main.isEmpty() && off.isEmpty()) return;

        BRAINWASH_THIRD_PERSON_SAVED_HANDS.put(targetPlayer.getId(), new ItemStack[]{main.copy(), off.copy()});
        if (!main.isEmpty()) {
            targetPlayer.setItemSlot(EquipmentSlot.MAINHAND, getBrainwashToyDisguise(main));
        }
        if (!off.isEmpty()) {
            targetPlayer.setItemSlot(EquipmentSlot.OFFHAND, getBrainwashToyDisguise(off));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPostBrainwashHands(RenderLivingEvent.Post<?, ?> event) {
        if (!(event.getEntity() instanceof Player targetPlayer)) return;
        ItemStack[] saved = BRAINWASH_THIRD_PERSON_SAVED_HANDS.remove(targetPlayer.getId());
        if (saved != null) {
            targetPlayer.setItemSlot(EquipmentSlot.MAINHAND, saved[0]);
            targetPlayer.setItemSlot(EquipmentSlot.OFFHAND, saved[1]);
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof ArmorStand stand) {
            ClientPacketHandler.StandRenderInfo info = ClientPacketHandler.armorStandData.get(stand.getId());
            if (info != null && !info.bodyStack().isEmpty()) {
                BodyContents contents = info.bodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    event.setCanceled(true);
                    String animName = info.animName();
                    int frameTick = info.frameTick();
                    boolean crouch = "sneak".equals(animName);
                    float headYaw = stand.getHeadPose().getY();
                    float headPitch = stand.getHeadPose().getX();

                    YsmDummyRenderer.renderYsmModel(
                            "stand_" + stand.getId(),
                            contents,
                            stand.getYRot(),
                            headYaw,
                            headPitch,
                            crouch,
                            animName,
                            true,
                            frameTick,
                            0.0F,
                            event.getPoseStack(),
                            event.getMultiBufferSource(),
                            event.getPackedLight()
                    );

                    // Render overhead body name above the ArmorStand
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.getEntityRenderDispatcher().distanceToSqr(stand) < 4096.0) {
                        String overheadName = contents.getEffectiveOverheadName();
                        if (overheadName != null && !overheadName.isBlank()) {
                            PoseStack ps = event.getPoseStack();
                            ps.pushPose();
                            ps.translate(0.0, stand.getBbHeight() + 0.35, 0.0);
                            ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
                            ps.scale(0.025F, -0.025F, 0.025F);
                            Matrix4f matrix4f = ps.last().pose();
                            float bgOpacity = mc.options.getBackgroundOpacity(0.25F);
                            int bgColor = (int) (bgOpacity * 255.0F) << 24;
                            Font font = mc.font;
                            Component nameComp = Component.literal(overheadName);
                            float xOffset = (float) (-font.width(nameComp) / 2);
                            font.drawInBatch(nameComp, xOffset, 0.0F, 553648127, false, matrix4f, event.getMultiBufferSource(), Font.DisplayMode.SEE_THROUGH, bgColor, event.getPackedLight());
                            font.drawInBatch(nameComp, xOffset, 0.0F, -1, false, matrix4f, event.getMultiBufferSource(), Font.DisplayMode.NORMAL, 0, event.getPackedLight());
                            ps.popPose();
                        }
                    }
                }
            }
        }
    }

    private static void hideRestrictedShopWidgets(Screen screen) {
        if (screen == null) return;
        for (GuiEventListener child : new java.util.ArrayList<>(screen.children())) {
            YsmBridge.SelectedModelInfo info = YsmBridge.extractFromModelCardWidget(child);
            if (info != null && YsmModelCatalog.isShopHiddenModel(info.modelId(), info.displayName())) {
                if (child instanceof AbstractWidget aw) {
                    aw.visible = false;
                    aw.active = false;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        Screen screen = event.getScreen();
        if (isYsmMainOrPreviewScreen(screen)) {
            hideRestrictedShopWidgets(screen);
        }
    }

    private static void triggerPurchaseAction() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || selectedModelId == null || selectedModelId.isEmpty()) return;
        if (YsmModelCatalog.isShopHiddenModel(selectedModelId, selectedDisplayName)) return;

        boolean alreadyOwned = ClientPacketHandler.clientPurchasedOwners.containsKey(selectedModelId);
        boolean hasWonder = clientHasWonderTotem(mc.player);

        if (!alreadyOwned || hasWonder) {
            String nameToUse = selectedDisplayName.isEmpty() ? formatModelName(selectedModelId) : selectedDisplayName;
            PacketDistributor.sendToServer(new PurchaseBodyPayload(selectedModelId, selectedTextureId, nameToUse, alreadyOwned && hasWonder));
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        invBodyButton = null;
        ysmShopActionButton = null;

        if (screen instanceof InventoryScreen invScreen) {
            int left = invScreen.getGuiLeft();
            int top = invScreen.getGuiTop();
            // Place "身体" button directly above the player portrait/head (left + 36, top - 16) so it NEVER collides with any inventory/recipe/offhand UI!
            invBodyButton = Button.builder(Component.literal("身体"), b ->
                    PacketDistributor.sendToServer(new OpenBodyMenuPayload())
            ).bounds(left + 36, Math.max(2, top - 16), 30, 15).build();

            event.addListener(invBodyButton);
        } else if (isYsmMainOrPreviewScreen(screen)) {
            PacketDistributor.sendToServer(new RequestShopStatePayload());

            if (YsmModelCatalog.isShopHiddenModel(selectedModelId, selectedDisplayName)) {
                selectedModelId = "";
                selectedTextureId = "-";
                selectedDisplayName = "";
            }

            java.util.List<GuiEventListener> toRemove = new java.util.ArrayList<>();
            for (GuiEventListener child : new java.util.ArrayList<>(screen.children())) {
                YsmBridge.SelectedModelInfo info = YsmBridge.extractFromModelCardWidget(child);
                if (info != null) {
                    YsmBridge.recordClientKnownModel(info.modelId(), info.textureId(), info.displayName());
                    if (YsmModelCatalog.isShopHiddenModel(info.modelId(), info.displayName())) {
                        if (child instanceof AbstractWidget aw) {
                            aw.visible = false;
                            aw.active = false;
                        }
                        toRemove.add(child);
                        continue;
                    }
                    if (selectedModelId.isEmpty()) {
                        selectedModelId = info.modelId();
                        selectedTextureId = info.textureId();
                        selectedDisplayName = info.displayName();
                    }
                }
            }
            for (GuiEventListener rem : toRemove) {
                event.removeListener(rem);
            }
            java.util.Map<String, String> knownNow = YsmBridge.buildClientSyncPayloadMap();
            if (!knownNow.isEmpty()) {
                lastSyncedRevision = YsmBridge.getClientModelsRevision();
                PacketDistributor.sendToServer(new SyncYsmModelsPayload(knownNow));
            }

            int btnW = 152;
            int btnX = screen.width - btnW - 8;
            int btnY = 6;
            ysmShopActionButton = Button.builder(Component.literal("§b§l★ 免费领取此身体"), b -> triggerPurchaseAction())
                    .bounds(btnX, btnY, btnW, 20)
                    .build();
            event.addListener(ysmShopActionButton);
            updateYsmOverlayButton();
        }
    }

    @SubscribeEvent
    public static void onScreenClose(ScreenEvent.Closing event) {
        if (isAnyYsmScreen(event.getScreen())) {
            ysmShopActionButton = null;
        }
    }

    private static String formatModelName(String rawId) {
        if (rawId == null || rawId.isEmpty()) return "未选择模型";
        int idx = rawId.lastIndexOf('/');
        if (idx < 0) idx = rawId.lastIndexOf(':');
        return idx >= 0 ? rawId.substring(idx + 1) : rawId;
    }

    private static void updateYsmOverlayButton() {
        if (ysmShopActionButton == null) return;
        if (selectedModelId == null || selectedModelId.isEmpty()) {
            ysmShopActionButton.setMessage(Component.literal("§7请点击左侧模型卡片"));
            ysmShopActionButton.active = false;
            return;
        }
        String owner = ClientPacketHandler.clientPurchasedOwners.get(selectedModelId);
        Minecraft mc = Minecraft.getInstance();
        boolean hasWonder = clientHasWonderTotem(mc.player);

        if (owner != null && !owner.isEmpty()) {
            if (hasWonder) {
                if (ClientPacketHandler.clientHasFreeQuota) {
                    ysmShopActionButton.setMessage(Component.literal("§d§l★ 免费领取此身体 (首具免费)"));
                } else {
                    ysmShopActionButton.setMessage(Component.literal("§d§l购买此身体 (" + ClientPacketHandler.clientCurrentPrice + " 绿宝石)"));
                }
                ysmShopActionButton.active = true;
            } else {
                ysmShopActionButton.setMessage(Component.literal("§c该身体已有主人"));
                ysmShopActionButton.active = false;
            }
        } else if (ClientPacketHandler.clientHasFreeQuota) {
            ysmShopActionButton.setMessage(Component.literal("§b§l★ 免费领取此身体 (首具免费)"));
            ysmShopActionButton.active = true;
        } else {
            ysmShopActionButton.setMessage(Component.literal("§a§l购买此身体 (" + ClientPacketHandler.clientCurrentPrice + " 绿宝石)"));
            ysmShopActionButton.active = true;
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics graphics = event.getGuiGraphics();

        if (isYsmMainOrPreviewScreen(screen)) {
            int barW = 240;
            int barX = screen.width - barW - 166;
            if (barX < 4) barX = 4;
            graphics.fill(barX, 6, barX + barW, 26, 0xDD121622);
            graphics.renderOutline(barX, 6, barW, 20, 0xFF55AAFF);

            String modelLabel = selectedDisplayName.isEmpty() ? formatModelName(selectedModelId) : selectedDisplayName;
            String priceText = ClientPacketHandler.clientHasFreeQuota
                    ? "§b首具免费"
                    : ("§a" + ClientPacketHandler.clientCurrentPrice + "绿宝石");
            graphics.drawString(mc.font, "§f选中: §e" + modelLabel + " §7| " + priceText, barX + 6, 12, 0xFFFFFF);

            if (ysmShopActionButton != null) {
                ysmShopActionButton.render(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
            }
        } else if (screen instanceof InventoryScreen invScreen) {
            int left = invScreen.getGuiLeft();
            int top = invScreen.getGuiTop();
            if (invBodyButton != null) {
                // Keep button synced with recipe book toggle (which shifts guiLeft)
                invBodyButton.setX(left + 36);
                invBodyButton.setY(Math.max(2, top - 16));
                invBodyButton.render(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
            }

            PlayerBodyAttachment att = mc.player.getData(YsmBodyMod.PLAYER_BODY);
            if (!att.hasBody()) {
                for (Slot slot : invScreen.getMenu().slots) {
                    if (slot.container == mc.player.getInventory()) {
                        int slotIdx = slot.getContainerSlot();
                        // Slots 9..39 are main bag & armor (locked); slot 40 is offhand (unlocked for slime!)
                        if (slotIdx >= 9 && slotIdx < 40) {
                            int sx = left + slot.x;
                            int sy = top + slot.y;
                            graphics.fill(sx, sy, sx + 16, sy + 16, 0xCC3A1010);
                            graphics.drawCenteredString(mc.font, "§c×", sx + 8, sy + 4, 0xFF5555);
                        }
                    }
                }
            }
        }
        // 仅在鼠标抓起物品时覆盖悬空物品图标（此时不会显示 Tooltip，不会遮挡装备介绍）
        if (screen instanceof AbstractContainerScreen<?> cs
                && !cs.getMenu().getCarried().isEmpty()
                && (HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD)) || getPlayerTrainingPod(mc.player) != null)) {
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 350.0F);
            renderBigHeartSlotOverlay(graphics, mc.font, event.getMouseX() - 8, event.getMouseY() - 8);
            graphics.pose().popPose();
            graphics.flush();
        }
    }

    @SubscribeEvent
    public static void onContainerRenderForeground(ContainerScreenEvent.Render.Foreground event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD))
                && getPlayerTrainingPod(mc.player) == null) {
            return;
        }
        AbstractContainerScreen<?> cs = event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        // 槽位物品与数量/耐久条最高渲染在 Z=300，Tooltip 渲染在 Z=400；
        // 在 Foreground 阶段将爱心绘制在 Z=350，即可完全遮住所有物品图标与数字，同时绝不遮挡装备介绍框
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 350.0F);
        for (Slot slot : cs.getMenu().slots) {
            if (slot.hasItem()) {
                renderBigHeartSlotOverlay(graphics, mc.font, slot.x, slot.y);
            }
        }
        graphics.pose().popPose();
        graphics.flush();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (isAnyYsmScreen(screen) && event.getButton() == 0) {
            double mx = event.getMouseX();
            double my = event.getMouseY();

            if (ysmShopActionButton != null && ysmShopActionButton.active
                    && mx >= ysmShopActionButton.getX() && mx <= ysmShopActionButton.getX() + ysmShopActionButton.getWidth()
                    && my >= ysmShopActionButton.getY() && my <= ysmShopActionButton.getY() + ysmShopActionButton.getHeight()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                triggerPurchaseAction();
                event.setCanceled(true);
                return;
            }

            Optional<GuiEventListener> clickedChild = screen.getChildAt(mx, my);
            if (clickedChild.isPresent()) {
                YsmBridge.SelectedModelInfo info = YsmBridge.extractFromModelCardWidget(clickedChild.get());
                if (info != null) {
                    if (YsmModelCatalog.isShopHiddenModel(info.modelId(), info.displayName())) {
                        event.setCanceled(true);
                        return;
                    }
                    selectedModelId = info.modelId();
                    selectedTextureId = info.textureId();
                    selectedDisplayName = info.displayName();
                    updateYsmOverlayButton();
                }
            }
        } else if (screen instanceof AbstractContainerScreen<?> containerScreen && !(screen instanceof BodyStatusScreen)) {
            PlayerBodyAttachment att = mc.player.getData(YsmBodyMod.PLAYER_BODY);
            if (!att.hasBody()) {
                Slot hovered = containerScreen.getSlotUnderMouse();
                if (hovered != null && hovered.container == mc.player.getInventory() && hovered.getContainerSlot() >= 9 && hovered.getContainerSlot() < 40) {
                    event.setCanceled(true);
                }
            }
        }
    }

    private static void renderBigHeartSlotOverlay(GuiGraphics graphics, Font font, int sx, int sy) {
        // 深紫粉底色，完全遮盖下方原物品图标
        graphics.fill(sx, sy, sx + 16, sy + 16, 0xFF2E1226);

        int ox = sx + 2;
        int oy = sy + 3;
        int outline = 0xFFB01E6A; // 深粉描边
        int fill = 0xFFFF66B2;    // 亮粉主体
        int shine = 0xFFFFD6EC;   // 左上高光

        // 12x10 对称像素心形外框
        graphics.fill(ox + 2, oy,     ox + 4,  oy + 1, outline);
        graphics.fill(ox + 8, oy,     ox + 10, oy + 1, outline);
        graphics.fill(ox + 1, oy + 1, ox + 5,  oy + 2, outline);
        graphics.fill(ox + 7, oy + 1, ox + 11, oy + 2, outline);
        graphics.fill(ox,     oy + 2, ox + 12, oy + 5, outline);
        graphics.fill(ox + 1, oy + 5, ox + 11, oy + 6, outline);
        graphics.fill(ox + 2, oy + 6, ox + 10, oy + 7, outline);
        graphics.fill(ox + 3, oy + 7, ox + 9,  oy + 8, outline);
        graphics.fill(ox + 4, oy + 8, ox + 8,  oy + 9, outline);
        graphics.fill(ox + 5, oy + 9, ox + 7,  oy + 10, outline);

        // 亮粉内部填充
        graphics.fill(ox + 2, oy + 1, ox + 4,  oy + 2, fill);
        graphics.fill(ox + 8, oy + 1, ox + 10, oy + 2, fill);
        graphics.fill(ox + 1, oy + 2, ox + 11, oy + 5, fill);
        graphics.fill(ox + 2, oy + 5, ox + 10, oy + 6, fill);
        graphics.fill(ox + 3, oy + 6, ox + 9,  oy + 7, fill);
        graphics.fill(ox + 4, oy + 7, ox + 8,  oy + 8, fill);
        graphics.fill(ox + 5, oy + 8, ox + 7,  oy + 9, fill);

        // 左上角高光点
        graphics.fill(ox + 2, oy + 2, ox + 4, oy + 3, shine);
        graphics.fill(ox + 2, oy + 3, ox + 3, oy + 4, shine);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onBrainwashArmorTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        Component desc = null;
        if (HollowBodyEntity.isBrainwashHelmet(stack)) {
            desc = Component.literal("§d带上之后就会开始进行洗脑，洗脑头盔能隔绝外部大部分声音，让你更不想离开身体，高潮的时候也会持续更久。");
        } else if (HollowBodyEntity.isBrainwashChestplate(stack)) {
            desc = Component.literal("§d穿着时活动会更容易高潮。");
        } else if (HollowBodyEntity.isBrainwashLeggings(stack)) {
            desc = Component.literal("§d穿上后高潮会更舒服，而且会拿不出放进小穴内的物品。");
        } else if (HollowBodyEntity.isBrainwashBoots(stack)) {
            desc = Component.literal("§d非常限制行动的鞋子。");
        }
        if (desc != null) {
            var lines = event.getToolTip();
            // 插入到物品名称正下方（简介栏），位于“穿在头上/身上/腿上/脚上时”属性栏之前
            int insertIdx = Math.min(1, lines.size());
            lines.add(insertIdx, desc);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemTooltip(ItemTooltipEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean brainwashed = HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD))
                || getPlayerTrainingPod(mc.player) != null;
        if (!brainwashed) return;

        var lines = event.getToolTip();
        int baseSeed = event.getItemStack().getItem().hashCode() ^ event.getItemStack().getCount() * 31;
        for (int i = 0; i < lines.size(); i++) {
            int h = Math.abs((baseSeed ^ (i * 1103515245 + 12345)));
            int heartCount = (i == 0) ? (3 + (h % 6)) : (4 + (h % 10));
            lines.set(i, Component.literal("§d" + "♡".repeat(heartCount)));
        }
    }
}
