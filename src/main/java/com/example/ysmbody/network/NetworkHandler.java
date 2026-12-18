package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.block.LoveJuiceCollectorBlockEntity;
import com.example.ysmbody.entity.PodSeatEntity;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.entity.GoblinEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.neoforged.fml.loading.FMLEnvironment;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.ShopSavedData;
import com.example.ysmbody.data.WildBodySavedData;
import net.minecraft.world.level.ChunkPos;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.logic.BodyLogicHandler;
import com.example.ysmbody.logic.YsmModelCatalog;
import com.example.ysmbody.menu.BodyStatusMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(SyncBodyStatePayload.TYPE, SyncBodyStatePayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleSyncBodyState(payload, ctx);
        });
        registrar.playToClient(SyncArmorStandPayload.TYPE, SyncArmorStandPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleSyncArmorStand(payload, ctx);
        });
        registrar.playToClient(OpenArmorStandPosePayload.TYPE, OpenArmorStandPosePayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenArmorStandPose(payload, ctx);
        });
        registrar.playToClient(SyncShopStatePayload.TYPE, SyncShopStatePayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleSyncShopState(payload, ctx);
        });
        registrar.playToClient(OpenRemoteControllerPayload.TYPE, OpenRemoteControllerPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenRemoteController(payload, ctx);
        });
        registrar.playToClient(OpenBlackHoleTotemPayload.TYPE, OpenBlackHoleTotemPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenBlackHoleTotem(payload, ctx);
        });
        registrar.playToClient(OpenBrainwashRemotePayload.TYPE, OpenBrainwashRemotePayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenBrainwashRemote(payload, ctx);
        });
        registrar.playToClient(SyncPostTrainStatePayload.TYPE, SyncPostTrainStatePayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleSyncPostTrainState(payload, ctx);
        });
        registrar.playToClient(OpenUniversalTeleporterPayload.TYPE, OpenUniversalTeleporterPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenUniversalTeleporter(payload, ctx);
        });
        registrar.playToServer(RequestShopStatePayload.TYPE, RequestShopStatePayload.STREAM_CODEC, NetworkHandler::handleRequestShopState);
        registrar.playToServer(PurchaseBodyPayload.TYPE, PurchaseBodyPayload.STREAM_CODEC, NetworkHandler::handlePurchaseBody);
        registrar.playToServer(DetachBodyPayload.TYPE, DetachBodyPayload.STREAM_CODEC, NetworkHandler::handleDetachBody);
        registrar.playToServer(RestoreEquippedBodyPayload.TYPE, RestoreEquippedBodyPayload.STREAM_CODEC, NetworkHandler::handleRestoreEquippedBody);
        registrar.playToServer(UpdateArmorStandPosePayload.TYPE, UpdateArmorStandPosePayload.STREAM_CODEC, NetworkHandler::handleUpdateArmorStandPose);
        registrar.playToServer(OpenBodyMenuPayload.TYPE, OpenBodyMenuPayload.STREAM_CODEC, NetworkHandler::handleOpenBodyMenu);
        registrar.playToServer(UpdateRemoteControllerPayload.TYPE, UpdateRemoteControllerPayload.STREAM_CODEC, NetworkHandler::handleUpdateRemoteController);
        registrar.playToServer(SyncYsmModelsPayload.TYPE, SyncYsmModelsPayload.STREAM_CODEC, NetworkHandler::handleSyncYsmModels);
        registrar.playToServer(UpdateBlackHoleTotemPayload.TYPE, UpdateBlackHoleTotemPayload.STREAM_CODEC, NetworkHandler::handleUpdateBlackHoleTotem);
        registrar.playToServer(UpdateBrainwashRemotePayload.TYPE, UpdateBrainwashRemotePayload.STREAM_CODEC, NetworkHandler::handleUpdateBrainwashRemote);
        registrar.playToServer(PodStrugglePayload.TYPE, PodStrugglePayload.STREAM_CODEC, NetworkHandler::handlePodStruggle);
        registrar.playToServer(TeleportWildBodyPayload.TYPE, TeleportWildBodyPayload.STREAM_CODEC, NetworkHandler::handleTeleportWildBody);
        registrar.playToServer(UpdateLoveJuiceCollectorPayload.TYPE, UpdateLoveJuiceCollectorPayload.STREAM_CODEC, NetworkHandler::handleUpdateLoveJuiceCollector);
        registrar.playToClient(OpenLewdnessTotemPayload.TYPE, OpenLewdnessTotemPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenLewdnessTotem(payload, ctx);
        });
        registrar.playToServer(UpdateLewdnessTotemPayload.TYPE, UpdateLewdnessTotemPayload.STREAM_CODEC, NetworkHandler::handleUpdateLewdnessTotem);
        registrar.playToServer(LeaveFixedDildoPayload.TYPE, LeaveFixedDildoPayload.STREAM_CODEC, NetworkHandler::handleLeaveFixedDildo);
        registrar.playToClient(OpenBodyBeaconPayload.TYPE, OpenBodyBeaconPayload.STREAM_CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) ClientPayloadBridge.handleOpenBodyBeacon(payload, ctx);
        });
        registrar.playToServer(TeleportToBodyBeaconPayload.TYPE, TeleportToBodyBeaconPayload.STREAM_CODEC, NetworkHandler::handleTeleportToBodyBeacon);
    }

    private static void handleUpdateLewdnessTotem(UpdateLewdnessTotemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof net.minecraft.server.level.ServerPlayer sender)) return;
            com.example.ysmbody.item.LewdnessTotemItem.applyLewdnessLevelFromPending(sender, payload.targetLevel());
        });
    }

    private static void handleLeaveFixedDildo(LeaveFixedDildoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            BodyLogicHandler.leaveFixedDildo(sender, true);
        });
    }


    private static void handleUpdateLoveJuiceCollector(UpdateLoveJuiceCollectorPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            BlockPos pos = BlockPos.of(payload.posLong());
            if (sender.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return;
            if (!(sender.level().getBlockEntity(pos) instanceof LoveJuiceCollectorBlockEntity be)) return;
            if (payload.action() == 0) {
                be.setCollectEnabled(!be.isCollectEnabled());
            } else if (payload.action() == 1) {
                be.emptyFluid();
            } else if (payload.action() == 2) {
                be.emptyHalfFluid();
            }
        });
    }

    private static ItemStack findUniversalFinderStack(ServerPlayer sender, boolean mainHand) {
        ItemStack preferred = sender.getItemInHand(mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (preferred.is(YsmBodyMod.UNIVERSAL_BODY_FINDER.get())) {
            return preferred;
        }
        ItemStack alt = sender.getItemInHand(mainHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (alt.is(YsmBodyMod.UNIVERSAL_BODY_FINDER.get())) {
            return alt;
        }
        Inventory inv = sender.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(YsmBodyMod.UNIVERSAL_BODY_FINDER.get())) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void handleTeleportWildBody(TeleportWildBodyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            ItemStack held = findUniversalFinderStack(sender, payload.mainHand());
            if (held.isEmpty()) return;

            String key = payload.targetKey();
            if (key == null || key.isBlank()) return;
            String[] parts = key.split("\\|", 3);
            if (parts.length != 3) return;
            String kind = parts[0];
            ResourceLocation dimLoc = ResourceLocation.tryParse(parts[1]);
            UUID targetUuid;
            try {
                targetUuid = UUID.fromString(parts[2]);
            } catch (IllegalArgumentException e) {
                return;
            }
            if (dimLoc == null) return;

            ServerLevel srcLevel = sender.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
            WildBodySavedData wildData = WildBodySavedData.get(sender.server);

            ServerLevel destLevel = sender.serverLevel();
            Vec3 destPos = sender.position();
            BodyLogicHandler.preloadChunksAround(destLevel, BlockPos.containing(destPos), 1);

            String modelName = "未知身体";
            String ownerName = "无署名";

            Entity target = srcLevel != null ? srcLevel.getEntity(targetUuid) : null;
            if (target != null && target.isAlive()) {
                if ("E".equals(kind) && target instanceof BodyEntity oldEnt) {
                    BodyContents c = oldEnt.getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && c.hollowBody()) return;
                    if (c != null) {
                        if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                        if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                    }
                    if (oldEnt.level() == destLevel) {
                        oldEnt.moveTo(destPos.x, destPos.y, destPos.z, sender.getYRot(), 0.0F);
                        oldEnt.setDeltaMovement(0.0, 0.0, 0.0);
                        wildData.trackBodyEntity(destLevel, oldEnt);
                    } else {
                        BodyEntity cloned = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), destLevel);
                        cloned.moveTo(destPos.x, destPos.y, destPos.z, sender.getYRot(), 0.0F);
                        cloned.setBodyStack(oldEnt.getBodyStack().copy());
                        cloned.setPoseVariant(oldEnt.getPoseVariant());
                        if (oldEnt.getOwnerUUID() != null) {
                            cloned.setOwnerUUID(oldEnt.getOwnerUUID());
                        }
                        destLevel.addFreshEntity(cloned);
                        wildData.removeEntity(oldEnt.getUUID());
                        oldEnt.discard();
                        wildData.trackBodyEntity(destLevel, cloned);
                    }
                } else if ("I".equals(kind) && target instanceof ItemEntity oldItem && oldItem.getItem().is(YsmBodyMod.BODY_SHELL.get())) {
                    BodyContents c = oldItem.getItem().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && c.hollowBody()) return;
                    if (c != null) {
                        if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                        if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                    }
                    if (oldItem.level() == destLevel) {
                        oldItem.moveTo(destPos.x, destPos.y, destPos.z, 0.0F, 0.0F);
                        oldItem.setDeltaMovement(Vec3.ZERO);
                        wildData.trackBodyItem(destLevel, oldItem);
                    } else {
                        ItemEntity cloned = new ItemEntity(destLevel, destPos.x, destPos.y, destPos.z, oldItem.getItem().copy());
                        cloned.setDeltaMovement(Vec3.ZERO);
                        destLevel.addFreshEntity(cloned);
                        wildData.removeEntity(oldItem.getUUID());
                        oldItem.discard();
                        wildData.trackBodyItem(destLevel, cloned);
                    }
                } else {
                    sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                    return;
                }
            } else {
                // 目标维度或区块未加载（例如在末地死亡后回到主世界）：从持久化野生身体索引恢复并标记旧实体已消耗，防止复制
                WildBodySavedData.WildBodyEntry entry = wildData.getEntry(targetUuid);
                if (entry == null || entry.bodyStack() == null || entry.bodyStack().isEmpty()) {
                    sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                    return;
                }
                if (srcLevel != null) {
                    long chunkKey = ChunkPos.asLong(entry.pos().getX() >> 4, entry.pos().getZ() >> 4);
                    if (srcLevel.areEntitiesLoaded(chunkKey)) {
                        wildData.removeEntity(targetUuid);
                        sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                        return;
                    }
                }
                ItemStack savedStack = entry.bodyStack().copyWithCount(1);
                BodyContents c = savedStack.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && c.hollowBody()) {
                    wildData.removeEntity(targetUuid);
                    return;
                }
                if (c != null) {
                    if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                    if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                }

                // 标记原未加载实体的 UUID 已消耗，待将来重新进入末地/原区块加载时自动销毁旧实体，绝不产生双份身体
                wildData.markConsumedAndRemove(targetUuid);

                if ("I".equals(entry.kind())) {
                    ItemEntity spawned = new ItemEntity(destLevel, destPos.x, destPos.y, destPos.z, savedStack);
                    spawned.setDeltaMovement(Vec3.ZERO);
                    destLevel.addFreshEntity(spawned);
                    wildData.trackBodyItem(destLevel, spawned);
                } else {
                    BodyEntity spawned = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), destLevel);
                    spawned.moveTo(destPos.x, destPos.y, destPos.z, sender.getYRot(), 0.0F);
                    spawned.setBodyStack(savedStack);
                    spawned.setPoseVariant(entry.poseVariant());
                    if (entry.ownerUuid() != null) {
                        spawned.setOwnerUUID(entry.ownerUuid());
                    }
                    destLevel.addFreshEntity(spawned);
                    wildData.trackBodyEntity(destLevel, spawned);
                }
            }

            if (!sender.getAbilities().instabuild) {
                held.shrink(1);
            }

            // 全服聊天栏广播
            Component broadcast = Component.literal(
                    "§d[万能传送器] §e" + sender.getGameProfile().getName()
                            + " §f将遗落在外的身体 §b" + modelName + " §7(" + ownerName + ") §f传送到了自己脚下！"
            );
            sender.server.getPlayerList().broadcastSystemMessage(broadcast, false);
        });
    }

    private static void handleTeleportToBodyBeacon(TeleportToBodyBeaconPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            ItemStack held = sender.getItemInHand(hand);
            if (!held.is(YsmBodyMod.BODY_BEACON_TELEPORTER.get())) return;
            if (BodyLogicHandler.isInTrainingPod(sender) || BodyLogicHandler.isGoblinControlling(sender)) {
                sender.displayClientMessage(Component.literal("§c当前状态无法使用信标装置进行传送"), true);
                return;
            }

            String[] parts = payload.targetKey().split("\\|", 3);
            if (parts.length != 3) return;
            String kind = parts[0];
            ResourceLocation dimLoc = ResourceLocation.tryParse(parts[1]);
            UUID targetUuid;
            try {
                targetUuid = UUID.fromString(parts[2]);
            } catch (IllegalArgumentException e) {
                return;
            }
            if (dimLoc == null) return;
            ServerLevel targetLevel = sender.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
            if (targetLevel == null) return;

            WildBodySavedData wildData = WildBodySavedData.get(sender.server);
            Entity loadedTarget = targetLevel.getEntity(targetUuid);
            BlockPos rawTargetPos = null;
            String modelName = "未知身体";
            String ownerName = "无署名";
            boolean goblinControlled = false;

            if (loadedTarget != null && loadedTarget.isAlive()) {
                if ("E".equals(kind) && loadedTarget instanceof BodyEntity bodyEnt) {
                    BodyContents c = bodyEnt.getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && c.hollowBody()) return;
                    if (c != null) {
                        if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                        if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                    }
                    rawTargetPos = bodyEnt.blockPosition();
                } else if ("I".equals(kind) && loadedTarget instanceof ItemEntity itemEnt && itemEnt.getItem().is(YsmBodyMod.BODY_SHELL.get())) {
                    BodyContents c = itemEnt.getItem().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && c.hollowBody()) return;
                    if (c != null) {
                        if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                        if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                    }
                    rawTargetPos = itemEnt.blockPosition();
                } else if ("G".equals(kind) && loadedTarget instanceof GoblinEntity goblin && !goblin.getPossessedBodyStack().isEmpty()) {
                    BodyContents c = goblin.getPossessedBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && c.hollowBody()) return;
                    if (c != null) {
                        if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                        if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                    }
                    rawTargetPos = goblin.blockPosition();
                    goblinControlled = true;
                }
            } else {
                WildBodySavedData.WildBodyEntry entry = wildData.getEntry(targetUuid);
                if (entry == null || entry.bodyStack() == null || entry.bodyStack().isEmpty()) {
                    sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                    return;
                }
                long chunkKey = ChunkPos.asLong(entry.pos().getX() >> 4, entry.pos().getZ() >> 4);
                if (targetLevel.areEntitiesLoaded(chunkKey)) {
                    wildData.removeEntity(targetUuid);
                    sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                    return;
                }
                BodyContents c = entry.bodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && c.hollowBody()) {
                    wildData.removeEntity(targetUuid);
                    return;
                }
                if (c != null) {
                    if (!c.modelDisplayName().isBlank()) modelName = c.modelDisplayName();
                    if (!c.getEffectiveOverheadName().isBlank()) ownerName = c.getEffectiveOverheadName();
                }
                rawTargetPos = entry.pos();
                goblinControlled = "G".equals(entry.kind());
            }

            if (rawTargetPos == null) {
                sender.displayClientMessage(Component.literal("§c目标身体已不在原地或已被取走"), true);
                return;
            }

            BodyLogicHandler.preloadChunksAround(targetLevel, rawTargetPos, 1);
            BlockPos preferred = rawTargetPos.offset(1, 0, 1);
            BlockPos safePos = BodyLogicHandler.findNearestSafeGround(targetLevel, preferred);

            if (!sender.getAbilities().instabuild) {
                held.shrink(1);
            }

            sender.stopRiding();
            sender.fallDistance = 0.0F;
            sender.teleportTo(
                    targetLevel,
                    safePos.getX() + 0.5,
                    safePos.getY() + 0.05,
                    safePos.getZ() + 0.5,
                    sender.getYRot(),
                    sender.getXRot()
            );

            targetLevel.playSound(null, safePos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
            targetLevel.playSound(null, safePos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85F, 1.05F);
            targetLevel.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.PORTAL,
                    safePos.getX() + 0.5, safePos.getY() + 1.0, safePos.getZ() + 0.5,
                    28, 0.45, 0.8, 0.45, 0.25
            );
            String stateTag = goblinControlled ? " §c(被哥布林控制)" : "";
            sender.sendSystemMessage(Component.literal(
                    "§3[信标装置] §f已传送至身体 §b" + modelName + " §7(" + ownerName + ")" + stateTag
                            + " §f附近 (" + safePos.getX() + ", " + safePos.getY() + ", " + safePos.getZ() + ")！"
            ));
        });
    }

    private static void handlePodStruggle(PodStrugglePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            if (sender.getVehicle() instanceof PodSeatEntity seat && seat.isLockedTraining()) {
                if (sender.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe) {
                    podBe.handleStruggle(sender);
                }
            }
        });
    }

    private static void handleUpdateBrainwashRemote(UpdateBrainwashRemotePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            BlockPos pos = BlockPos.of(payload.podPosLong());
            if (!(sender.level().getBlockEntity(pos) instanceof BodyPodBlockEntity podBe)) return;
            switch (payload.action()) {
                case 0 -> podBe.setLocked(!podBe.isLocked());
                case 1 -> podBe.setAutoStart(!podBe.isAutoStart());
                case 2 -> {
                    if (podBe.isTrainingActive()) {
                        podBe.stopTraining(false);
                    } else {
                        podBe.startTraining();
                    }
                }
                case 3 -> {
                    boolean curOpen = podBe.getBlockState().getValue(BodyPodBlock.OPEN);
                    if (!curOpen && podBe.isTrainingActive()) {
                        podBe.stopTraining(false);
                    }
                    BodyPodBlock.setDoorOpen(sender.level(), pos, podBe.getBlockState(), !curOpen);
                }
                case 4 -> {
                    int nextMin = podBe.getTrainingDurationMinutes() >= 8 ? 3 : podBe.getTrainingDurationMinutes() + 1;
                    podBe.setTrainingDurationMinutes(nextMin);
                }
            }
        });
    }

    private static void handleUpdateBlackHoleTotem(UpdateBlackHoleTotemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            ItemStack totemStack = payload.mainHand() ? sender.getMainHandItem() : sender.getOffhandItem();
            if (!totemStack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get()) || !YsmBodyMod.isValidNewTotem(totemStack)) return;
            int normalized = BlackHoleTotemItem.normalizeMode(payload.mode());
            BlackHoleTotemItem.setTotemMode(totemStack, normalized);
            TotemBindingData binding = totemStack.get(YsmBodyMod.TOTEM_BINDING.get());
            BlackHoleTotemItem.updateTotemDisplayName(totemStack, binding);
            if (binding != null && binding.isBound()) {
                BodyLogicHandler.syncBoundBlackHoleModeAcrossServer(sender.server, binding.boundBodyUuid(), normalized);
            }
        });
    }

    private static void handleSyncYsmModels(SyncYsmModelsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (payload.models() != null && !payload.models().isEmpty()) {
                YsmModelCatalog.registerDiscoveredModels(payload.models());
                if (context.player() instanceof ServerPlayer sp) {
                    BodyLogicHandler.upgradeDefaultHollowBodies(sp.server);
                }
            }
        });
    }

    private static void handleUpdateRemoteController(UpdateRemoteControllerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;
            ItemStack controllerStack = payload.mainHand() ? sender.getMainHandItem() : sender.getOffhandItem();
            if (!controllerStack.is(YsmBodyMod.REMOTE_CONTROLLER.get())) return;
            RemoteEggData oldData = controllerStack.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (oldData == null || !oldData.isBound()) return;

            RemoteEggData newData = new RemoteEggData(
                    oldData.linkUuid(),
                    payload.data().enabled(),
                    payload.data().locked(),
                    payload.data().clampedGear(),
                    payload.data().aphrodisiac()
            );
            controllerStack.set(YsmBodyMod.REMOTE_EGG_DATA.get(), newData);
            BodyLogicHandler.syncLinkedRemoteEggAcrossServer(sender.server, newData);
        });
    }

    private static void handleOpenBodyMenu(OpenBodyMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                BodyLogicHandler.flushDynamicBodyState(player, true);
                BodyLogicHandler.syncPostTrainState(player);
                player.openMenu(new SimpleMenuProvider(
                        (containerId, playerInv, p) -> new BodyStatusMenu(containerId, playerInv),
                        Component.translatable("gui.ysmbody.body_menu_title")
                ));
            }
        });
    }

    private static void handleRequestShopState(RequestShopStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                BodyLogicHandler.syncShopState(player);
            }
        });
    }

    private static void handleRestoreEquippedBody(RestoreEquippedBodyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
                if (att.hasBody()) {
                    BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (contents != null) {
                        BodyLogicHandler.applyBodyVisuals(player, contents);
                    }
                }
            }
        });
    }

    private static void handleUpdateArmorStandPose(UpdateArmorStandPosePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                BodyLogicHandler.handleArmorStandPoseUpdate(player, payload);
            }
        });
    }

    private static void handleDetachBody(DetachBodyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                BodyLogicHandler.detachBodyToWorldEntity(player, player.position());
            }
        });
    }

    private static int findWonderTotemSlot(Inventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(YsmBodyMod.WONDER_TOTEM.get()) && YsmBodyMod.isValidNewTotem(st)) {
                return i;
            }
        }
        return -1;
    }

    private static void handlePurchaseBody(PurchaseBodyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            String modelId = payload.modelId();
            if (modelId == null || modelId.isBlank()) {
                player.displayClientMessage(Component.translatable("message.ysmbody.select_model_first").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            if (YsmModelCatalog.isShopHiddenModel(modelId, payload.modelDisplayName())) {
                player.displayClientMessage(Component.literal("§c该模型未在玩家商店上架"), true);
                return;
            }

            ShopSavedData shop = ShopSavedData.get(player.serverLevel());
            boolean alreadyOwned = shop.isPurchased(modelId);
            Inventory inv = player.getInventory();
            int totemSlot = -1;

            if (alreadyOwned) {
                if (!payload.useWonderTotem()) {
                    player.displayClientMessage(Component.translatable("message.ysmbody.already_purchased").withStyle(ChatFormatting.RED), true);
                    return;
                }
                totemSlot = findWonderTotemSlot(inv);
                if (totemSlot < 0) {
                    player.displayClientMessage(Component.translatable("message.ysmbody.already_purchased").withStyle(ChatFormatting.RED), true);
                    return;
                }
            }

            boolean isFree = !shop.hasClaimedFree(player.getUUID());
            int price = shop.getPriceForPlayer(player.getUUID());

            if (!isFree) {
                int emeraldCount = 0;
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(Items.EMERALD)) {
                        emeraldCount += s.getCount();
                    }
                }
                if (emeraldCount < price) {
                    player.displayClientMessage(Component.translatable("message.ysmbody.not_enough_emeralds", price).withStyle(ChatFormatting.RED), true);
                    return;
                }
            }

            boolean acquired;
            if (alreadyOwned) {
                shop.forceAcquireWithWonderTotem(modelId, player.getUUID(), player.getGameProfile().getName(), isFree);
                inv.getItem(totemSlot).shrink(1);
                acquired = true;
            } else {
                acquired = shop.tryAcquire(modelId, player.getUUID(), player.getGameProfile().getName(), isFree);
            }

            if (acquired) {
                if (!isFree) {
                    int remaining = price;
                    for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                        ItemStack s = inv.getItem(i);
                        if (s.is(Items.EMERALD)) {
                            int take = Math.min(remaining, s.getCount());
                            s.shrink(take);
                            remaining -= take;
                        }
                    }
                }

                String displayName = (payload.modelDisplayName() == null || payload.modelDisplayName().isBlank())
                        ? modelId
                        : payload.modelDisplayName();

                ItemStack newBody = new ItemStack(YsmBodyMod.BODY_SHELL.get());
                BodyContents contents = BodyContents.createFresh(
                        modelId,
                        payload.textureId(),
                        displayName,
                        player.getGameProfile().getName()
                );
                newBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
                newBody.set(DataComponents.CUSTOM_NAME, Component.literal(displayName).withStyle(ChatFormatting.LIGHT_PURPLE));

                inv.placeItemBackInInventory(newBody);
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);

                if (isFree) {
                    player.displayClientMessage(Component.translatable("message.ysmbody.free_claim_success", displayName).withStyle(ChatFormatting.AQUA), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.ysmbody.purchase_success", displayName).withStyle(ChatFormatting.GREEN), true);
                }

                PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
                if (att.hasBody()) {
                    BodyContents worn = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    if (worn != null) BodyLogicHandler.applyBodyVisuals(player, worn);
                }

                for (ServerPlayer sp : player.server.getPlayerList().getPlayers()) {
                    BodyLogicHandler.syncShopState(sp);
                }
            }
        });
    }
}
