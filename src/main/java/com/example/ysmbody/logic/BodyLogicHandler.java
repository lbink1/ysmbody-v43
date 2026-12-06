package com.example.ysmbody.logic;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.ShopSavedData;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.entity.HollowBodyEntity;
import com.example.ysmbody.entity.PodSeatEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.item.LewdTotemItem;
import com.example.ysmbody.item.MysticTotemItem;
import com.example.ysmbody.menu.BodyStatusMenu;
import com.example.ysmbody.network.OpenArmorStandPosePayload;
import com.example.ysmbody.network.SyncArmorStandPayload;
import com.example.ysmbody.network.SyncBodyStatePayload;
import com.example.ysmbody.network.SyncShopStatePayload;
import com.example.ysmbody.network.SyncPostTrainStatePayload;
import com.example.ysmbody.network.UpdateArmorStandPosePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.example.ysmbody.entity.ClimaxArcherEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = YsmBodyMod.MODID)
public class BodyLogicHandler {
    private static final ResourceLocation SLIME_SCALE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "slime_scale");
    private static final ResourceLocation CLIMAX1_SLOW_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax1_slow");
    private static final ResourceLocation CLIMAX_IMMOBILIZE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_immobilize");
    private static final ResourceLocation CLIMAX_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_jump");
    private static final ResourceLocation CLIMAX_WEAKNESS_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_weakness");
    private static final ResourceLocation CLIMAX_FATIGUE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "climax_fatigue");
    private static final ResourceLocation HEELS_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "heels_jump");
    private static final ResourceLocation HEELS_SPRINT_NEGATE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "heels_sprint_negate");
    private static final ResourceLocation POST_TRAIN_JUMP_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "post_train_jump");
    private static final ThreadLocal<Boolean> INTERNAL_CLIMAX_ANNOUNCED = ThreadLocal.withInitial(() -> false);

    public static void broadcastClimaxActionBar(ServerPlayer player, String reason, boolean intensified) {
        if (player == null || reason == null || reason.isBlank()) return;
        boolean inHollow = isWearingHollowBody(player);
        String name = inHollow ? player.getGameProfile().getName() : player.getDisplayName().getString();
        String msg;
        if (inHollow) {
            msg = intensified
                    ? ("§d§l" + name + "在空体怪体内因为" + reason + "而快感加剧♡")
                    : ("§d" + name + "在空体怪体内因为" + reason + "而高潮♡");
        } else {
            msg = intensified
                    ? ("§d§l" + name + "因为" + reason + "而快感加剧♡")
                    : ("§d" + name + "因为" + reason + "而高潮♡");
        }
        Component comp = Component.literal(msg);
        // 仅发送给高潮玩家本人，服务器里其他人看不到非本人的高潮提示
        player.displayClientMessage(comp, true);
    }

    public static void applyClimaxWithReason(ServerPlayer player, int duration, int amplifier,
                                             boolean ambient, boolean visible, boolean showIcon, String reason) {
        if (player == null || player.isSpectator()) return;
        MobEffectInstance prev = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        int finalAmp = amplifier;
        if (finalAmp == 0 && HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS))) {
            finalAmp = 1;
        }
        boolean wasNone = (prev == null);
        boolean wasUpgraded = (prev != null && prev.getAmplifier() == 0 && finalAmp >= 1);
        if (wasNone) {
            incrementClimaxScore(player);
        }

        INTERNAL_CLIMAX_ANNOUNCED.set(true);
        UPGRADING_CLIMAX_GUARD.set(true);
        try {
            if (prev != null && prev.getAmplifier() != finalAmp) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
            player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, Math.max(1, duration), finalAmp, ambient, visible, showIcon));
        } finally {
            UPGRADING_CLIMAX_GUARD.set(false);
            INTERNAL_CLIMAX_ANNOUNCED.set(false);
        }

        if (wasNone) {
            broadcastClimaxActionBar(player, reason, false);
        } else if (wasUpgraded) {
            broadcastClimaxActionBar(player, reason, true);
        }
    }

    public static boolean hasLewdSpeech(Player player) {
        if (HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) {
            return true;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.lewdSpeechActive();
    }

    public static boolean hasSoulBinding(Player player) {
        return player.hasEffect(YsmBodyMod.SOUL_BINDING_EFFECT);
    }

    public static boolean isInTrainingPod(Player player) {
        if (player.getVehicle() instanceof PodSeatEntity seat) {
            if (player.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe) {
                return podBe.isTrainingActive();
            }
        }
        return false;
    }

    public static boolean hasPostTrainBinding(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        return att.getPostTrainAfterglowTicks() > 0;
    }

    public static boolean cannotLeaveBody(Player player) {
        return hasBindingCurse(player) || hasSoulBinding(player) || isInTrainingPod(player) || hasPostTrainBinding(player);
    }

    public static void syncPostTrainState(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        PacketDistributor.sendToPlayer(player, new SyncPostTrainStatePayload(
                att.getPostTrainWeakTicks(),
                att.getPostTrainAfterglowTicks()
        ));
    }

    public static boolean isWearingHollowBody(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.hollowBody();
    }

    public static boolean hasBindingCurse(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null && contents.bindingCursed();
    }

    public static RemoteEggData getActiveEggData(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return null;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.specialSlot().isEmpty()) return null;
        ItemStack special = contents.specialSlot();
        if (special.is(YsmBodyMod.VIBRATOR_EGG.get())) {
            // Default Vibrator Egg operates permanently at Gear 2
            return new RemoteEggData("", true, false, 2, false);
        }
        if (special.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
            RemoteEggData data = special.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (data != null && data.enabled()) {
                return data;
            }
        }
        return null;
    }

    public static boolean hasEquippedVibratorEgg(Player player) {
        return getActiveEggData(player) != null;
    }

    public static int getEquippedCharmLevel(Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return 0;
        BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null || contents.specialSlot().isEmpty()) return 0;
        if (contents.specialSlot().getItem() instanceof AphrodisiacCharmItem charm) {
            return charm.getClimaxLevel();
        }
        return 0;
    }

    public static float getWearerBuzzVolume(int gear) {
        return switch (gear) {
            case 1 -> 0.03F;
            case 3 -> 0.20F;
            default -> 0.09F;
        };
    }

    public static void stopBuzzSoundAround(ServerPlayer player) {
        if (player == null) return;
        ServerLevel srvLevel = player.serverLevel();
        ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                SoundEvents.BEE_LOOP.getLocation(),
                SoundSource.PLAYERS
        );
        ClientboundStopSoundPacket stopAmbient = new ClientboundStopSoundPacket(
                SoundEvents.BEE_LOOP.getLocation(),
                SoundSource.AMBIENT
        );
        for (ServerPlayer listener : srvLevel.players()) {
            if (listener == player || listener.distanceToSqr(player) <= 36.0) {
                listener.connection.send(stopPlayers);
                listener.connection.send(stopAmbient);
            }
        }
    }

    private static boolean tryUnbindTotemStack(ItemStack stack, String bodyUuid) {
        if (stack == null || stack.isEmpty()) return false;
        boolean isTotem = stack.is(YsmBodyMod.MYSTIC_TOTEM.get())
                || stack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get())
                || stack.is(YsmBodyMod.LEWD_TOTEM.get());
        if (!isTotem) return false;
        TotemBindingData binding = stack.get(YsmBodyMod.TOTEM_BINDING.get());
        if (binding == null || !binding.isBound() || !bodyUuid.equals(binding.boundBodyUuid())) {
            return false;
        }
        stack.remove(YsmBodyMod.TOTEM_BINDING.get());
        if (stack.is(YsmBodyMod.BLACK_HOLE_TOTEM.get())) {
            BlackHoleTotemItem.updateTotemDisplayName(stack, null);
        } else {
            stack.remove(DataComponents.CUSTOM_NAME);
        }
        return true;
    }

    private static boolean unbindTotemsInsideBodyStack(ItemStack bodyStack, String bodyUuid) {
        if (bodyStack == null || bodyStack.isEmpty() || !bodyStack.is(YsmBodyMod.BODY_SHELL.get())) return false;
        BodyContents c = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c == null) return false;
        boolean changed = false;
        List<ItemStack> slots = new ArrayList<>(c.storedSlots());
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i).copy();
            if (tryUnbindTotemStack(s, bodyUuid)) {
                slots.set(i, s);
                changed = true;
            }
        }
        ItemStack spec = c.specialSlot().copy();
        if (tryUnbindTotemStack(spec, bodyUuid)) {
            changed = true;
        }
        if (changed) {
            bodyStack.set(YsmBodyMod.BODY_CONTENTS.get(), c.withStoredSlots(slots).withSpecialSlot(spec));
        }
        return changed;
    }

    public static void unbindAllTotemsForBody(MinecraftServer server, String bodyUuid) {
        if (server == null || bodyUuid == null || bodyUuid.isBlank()) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean changed = false;
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                    changed = true;
                }
            }
            var ender = sp.getEnderChestInventory();
            for (int i = 0; i < ender.getContainerSize(); i++) {
                ItemStack st = ender.getItem(i);
                if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                    changed = true;
                }
            }
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack eq = att.getEquippedBody().copy();
                if (unbindTotemsInsideBodyStack(eq, bodyUuid)) {
                    att.setEquippedBody(eq);
                    syncPlayerState(sp);
                    changed = true;
                }
            }
            if (changed) {
                sp.inventoryMenu.broadcastChanges();
            }
        }
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof ItemEntity itemEnt) {
                    ItemStack st = itemEnt.getItem();
                    if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        itemEnt.setItem(st);
                    }
                } else if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    if (unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        bodyEnt.setBodyStack(st);
                    }
                } else if (entity instanceof ArmorStand stand) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        ItemStack st = stand.getItemBySlot(slot);
                        if (tryUnbindTotemStack(st, bodyUuid)) {
                            stand.setItemSlot(slot, st);
                        }
                    }
                } else if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame) {
                    ItemStack st = frame.getItem().copy();
                    if (tryUnbindTotemStack(st, bodyUuid) || unbindTotemsInsideBodyStack(st, bodyUuid)) {
                        frame.setItem(st, false);
                    }
                }
            }
        }
    }

    public static void syncBoundBlackHoleModeAcrossServer(MinecraftServer server, String bodyUuid, int newMode) {
        if (server == null || bodyUuid == null || bodyUuid.isBlank()) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean changed = false;
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents c = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                    ItemStack updated = body.copy();
                    updated.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                    att.setEquippedBody(updated);
                    changed = true;
                }
            }
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.is(YsmBodyMod.BODY_SHELL.get())) {
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        changed = true;
                    }
                }
            }
            if (changed) {
                syncPlayerState(sp);
                sp.inventoryMenu.broadcastChanges();
            }
        }
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        bodyEnt.setBodyStack(st);
                    }
                } else if (entity instanceof ArmorStand stand && stand.getPersistentData().contains("YsmBodyItem")) {
                    ItemStack st = ItemStack.parseOptional(lvl.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    BodyContents c = st.get(YsmBodyMod.BODY_CONTENTS.get());
                    if (c != null && bodyUuid.equals(c.bodyUuid()) && c.blackHoleActive()) {
                        st.set(YsmBodyMod.BODY_CONTENTS.get(), c.withBlackHoleMode(newMode));
                        stand.getPersistentData().put("YsmBodyItem", st.save(lvl.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, st, anim, frame);
                    }
                }
            }
        }
    }

    public static int getRandomCooldownForGear(ServerLevel level, int gear) {
        return switch (gear) {
            // Gear 1: 3 - 5 minutes (3600 - 6000 ticks)
            case 1 -> 3600 + level.random.nextInt(2401);
            // Gear 3: within 30 seconds (1 - 600 ticks)
            case 3 -> 1 + level.random.nextInt(600);
            // Gear 2: 30 seconds - 3 minutes (600 - 3600 ticks)
            default -> 600 + level.random.nextInt(3001);
        };
    }

    public static void syncLinkedRemoteEggAcrossServer(MinecraftServer server, RemoteEggData updatedData) {
        if (server == null || updatedData == null || !updatedData.isBound()) return;
        String targetUuid = updatedData.linkUuid();

        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean playerChanged = false;

            // 1. Check player's currently equipped body's special accessory slot
            PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                ItemStack body = att.getEquippedBody();
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null && !contents.specialSlot().isEmpty()
                        && contents.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                    RemoteEggData cur = contents.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                    if (cur != null && targetUuid.equals(cur.linkUuid())) {
                        ItemStack newEgg = contents.specialSlot().copy();
                        newEgg.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                        ItemStack newBody = body.copy();
                        newBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withSpecialSlot(newEgg));
                        att.setEquippedBody(newBody);
                        playerChanged = true;

                        // Always stop old BEE_LOOP instance immediately when power or gear changes
                        stopBuzzSoundAround(sp);
                        // If aphrodisiac was turned off, immediately clear permanent Climax II
                        if (!updatedData.aphrodisiac()) {
                            MobEffectInstance cInst = sp.getEffect(YsmBodyMod.CLIMAX_EFFECT);
                            if (cInst != null && cInst.getAmplifier() >= 1) {
                                sp.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                            }
                        }
                        // If turned off, clear active climax & reset cooldown immediately
                        if (!updatedData.enabled()) {
                            att.setClimaxCooldownTicks(-1);
                            att.setEggClimaxSustained(false);
                            sp.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                        }
                    }
                }
            }

            // 2. Check player's inventory (loose Remote Egg or BodyShell containing the Remote Egg)
            Inventory inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (updateEggInItemStack(st, targetUuid, updatedData)) {
                    playerChanged = true;
                }
            }
            if (updateEggInItemStack(sp.containerMenu.getCarried(), targetUuid, updatedData)) {
                playerChanged = true;
            }

            if (playerChanged) {
                syncPlayerState(sp);
                if (sp.containerMenu instanceof BodyStatusMenu bsm) {
                    bsm.refreshFromAttachment();
                    bsm.broadcastChanges();
                } else {
                    sp.inventoryMenu.broadcastChanges();
                }
            }
        }

        // 3. Also check dropped BodyEntity and ArmorStand entities in all loaded levels
        for (ServerLevel lvl : server.getAllLevels()) {
            for (Entity entity : lvl.getAllEntities()) {
                if (entity instanceof BodyEntity bodyEnt) {
                    ItemStack st = bodyEnt.getBodyStack().copy();
                    if (updateEggInItemStack(st, targetUuid, updatedData)) {
                        bodyEnt.setBodyStack(st);
                        if (!updatedData.enabled()) {
                            ClientboundStopSoundPacket stopPlayers = new ClientboundStopSoundPacket(
                                    SoundEvents.BEE_LOOP.getLocation(),
                                    SoundSource.PLAYERS
                            );
                            for (ServerPlayer listener : lvl.players()) {
                                if (listener.distanceToSqr(bodyEnt) <= 36.0) {
                                    listener.connection.send(stopPlayers);
                                }
                            }
                        }
                    }
                } else if (entity instanceof ArmorStand stand && stand.getPersistentData().contains("YsmBodyItem")) {
                    ItemStack st = ItemStack.parseOptional(lvl.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    if (updateEggInItemStack(st, targetUuid, updatedData)) {
                        stand.getPersistentData().put("YsmBodyItem", st.save(lvl.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, st, anim, frame);
                    }
                }
            }
        }
    }

    private static boolean updateEggInItemStack(ItemStack stack, String targetUuid, RemoteEggData updatedData) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
            RemoteEggData cur = stack.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            if (cur != null && targetUuid.equals(cur.linkUuid())) {
                stack.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                return true;
            }
        } else if (stack.is(YsmBodyMod.BODY_SHELL.get())) {
            BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null && !contents.specialSlot().isEmpty()
                    && contents.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())) {
                RemoteEggData cur = contents.specialSlot().get(YsmBodyMod.REMOTE_EGG_DATA.get());
                if (cur != null && targetUuid.equals(cur.linkUuid())) {
                    ItemStack newEgg = contents.specialSlot().copy();
                    newEgg.set(YsmBodyMod.REMOTE_EGG_DATA.get(), updatedData);
                    stack.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withSpecialSlot(newEgg));
                    return true;
                }
            }
        }
        return false;
    }

    public static void playBlackHoleAbsorbSound(ServerPlayer player) {
        // Wet, tight, erotic suction & slurp sound combination when a black-hole body sucks in a slime player
        player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 1.25F, 1.15F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.15F, 1.38F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1.35F, 0.82F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 1.0F, 0.90F);
    }

    public static void playEnterBodySlimeSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.0F, 1.35F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.85F, 1.45F);
    }

    public static void playDetachBodySlimeSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.1F, 0.72F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 0.85F);
    }

    @SubscribeEvent
    public static void onRegisterBrewing(RegisterBrewingRecipesEvent event) {
        // Awkward Potion + Slime Ball -> Personality Excretion Potion
        event.getBuilder().addMix(Potions.AWKWARD, Items.SLIME_BALL, YsmBodyMod.PERSONALITY_EXCRETION_POTION);
        // Personality Excretion Potion + Fermented Spider Eye -> Prank Personality Excretion Potion (no blockage)
        event.getBuilder().addMix(YsmBodyMod.PERSONALITY_EXCRETION_POTION, Items.FERMENTED_SPIDER_EYE, YsmBodyMod.PRANK_EXCRETION_POTION);
        // Awkward Potion + Pink Dye -> Aphrodisiac Potion 1 (30s Climax I)
        event.getBuilder().addMix(Potions.AWKWARD, Items.PINK_DYE, YsmBodyMod.APHRODISIAC_POTION_1);
        // Aphrodisiac Potion 1 + Glowstone Dust -> Aphrodisiac Potion 2 (30s Climax II)
        event.getBuilder().addMix(YsmBodyMod.APHRODISIAC_POTION_1, Items.GLOWSTONE_DUST, YsmBodyMod.APHRODISIAC_POTION_2);
    }

    @SubscribeEvent
    public static void onExcretionEffectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst != null && (inst.getEffect().equals(YsmBodyMod.EXCRETION_EFFECT) || inst.getEffect().equals(YsmBodyMod.PRANK_EXCRETION_EFFECT))) {
            if (cannotLeaveBody(player)) {
                player.sendSystemMessage(Component.translatable("message.ysmbody.excretion_cursed_ineffective").withStyle(ChatFormatting.DARK_PURPLE));
            }
        }
    }

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.MILK_BUCKET)) {
            RemoteEggData egg = getActiveEggData(player);
            if (egg != null) {
                int slowAmp = egg.clampedGear() - 1;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, true));
            }
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN)) {
            RemoteEggData egg = getActiveEggData(player);
            if (egg != null) {
                int slowAmp = egg.clampedGear() - 1;
                player.server.execute(() -> {
                    RemoteEggData curEgg = getActiveEggData(player);
                    if (curEgg != null) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, curEgg.clampedGear() - 1, true, false, true));
                    }
                });
            }
        }
    }

    public static boolean isBlackHoleEjecting(ServerPlayer player) {
        return player != null && player.getPersistentData().getInt("YsmBlackHoleEjectTicks") > 0;
    }

    public static void enterBody(ServerPlayer player, ItemStack bodyStack) {
        if (bodyStack == null || bodyStack.isEmpty()) return;
        if (player.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
            player.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
            return;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) return;

        ItemStack bodySingle = bodyStack.copyWithCount(1);
        BodyContents contents = bodySingle.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
            bodySingle.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
        }

        loadBodySlotsIntoPlayer(player, contents);
        att.setEquippedBody(bodySingle);
        applyBodyVisuals(player, contents);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        playEnterBodySlimeSound(player);
    }

    public static boolean detachBodyToWorldEntity(ServerPlayer player, Vec3 spawnPos) {
        return detachBodyInternal(player, spawnPos, false);
    }

    public static boolean forceExcreteBodyToWorldEntity(ServerPlayer player, Vec3 spawnPos) {
        return detachBodyInternal(player, spawnPos, false);
    }

    private static boolean detachBodyInternal(ServerPlayer player, Vec3 spawnPos, boolean ignoreCurse) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ItemStack bodyStack = att.getEquippedBody();
        if (bodyStack.isEmpty()) return false;

        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (!ignoreCurse && (hasSoulBinding(player) || isInTrainingPod(player) || hasPostTrainBinding(player) || (contents != null && contents.bindingCursed()))) {
            return false;
        }

        att.setEquippedBody(ItemStack.EMPTY);
        att.setClimaxCooldownTicks(-1);

        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
        }

        Inventory inv = player.getInventory();
        List<ItemStack> savedSlots = new ArrayList<>(BodyContents.STORED_SIZE);
        for (int i = 0; i < 27; i++) {
            savedSlots.add(inv.getItem(9 + i).copy());
            inv.setItem(9 + i, ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            savedSlots.add(inv.armor.get(i).copy());
            inv.armor.set(i, ItemStack.EMPTY);
        }
        // Slime can equip items in offhand, so leave player's offhand intact and store empty placeholder in slot 31
        savedSlots.add(ItemStack.EMPTY);

        // Preserve the body's special accessory slot item on the detached BodyStack
        ItemStack packedBody = bodyStack.copyWithCount(1);
        packedBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withStoredSlots(savedSlots));

        applySlimeVisuals(player);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        playDetachBodySlimeSound(player);

        ServerLevel level = player.serverLevel();
        if (contents.hollowBody()) {
            // Remove hollow-body permanent debuffs immediately upon detaching
            player.removeEffect(MobEffects.WEAKNESS);
            player.removeEffect(MobEffects.DIG_SLOWDOWN);
            // Hollow body vanishes and drops normal stored items (brainwash cursed armor & fixed egg vanish and cannot be obtained)
            for (ItemStack slotItem : savedSlots) {
                if (!slotItem.isEmpty() && !HollowBodyEntity.isBrainwashArmor(slotItem)) {
                    ItemEntity drop = new ItemEntity(level, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, slotItem.copy());
                    drop.setDefaultPickUpDelay();
                    level.addFreshEntity(drop);
                }
            }
            level.sendParticles(ParticleTypes.POOF, spawnPos.x, spawnPos.y + 0.9, spawnPos.z, 18, 0.35, 0.5, 0.35, 0.04);
            return true;
        }

        if (player.getVehicle() instanceof PodSeatEntity seat
                && level.getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe
                && podBe.getStoredBody().isEmpty()) {
            podBe.setStoredBody(packedBody);
            player.stopRiding();
            if (contents.blackHoleActive()) {
                float yawRad = (float) Math.toRadians(player.getYRot());
                double ejectX = -Math.sin(yawRad) * 0.28;
                double ejectZ = Math.cos(yawRad) * 0.28;
                player.setDeltaMovement(ejectX, 0.22, ejectZ);
                player.hurtMarked = true;
                player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 8);
            }
            return true;
        }

        BodyEntity entity = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), level);
        entity.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
        entity.setBodyStack(packedBody);
        entity.setOwnerUUID(player.getUUID());
        level.addFreshEntity(entity);

        // 若该身体带有黑洞图腾效果，先让史莱姆完整弹出身体，再在缓冲结束后被平滑拉回吸收
        if (contents.blackHoleActive()) {
            float yawRad = (float) Math.toRadians(player.getYRot());
            double ejectX = -Math.sin(yawRad) * 0.28;
            double ejectZ = Math.cos(yawRad) * 0.28;
            player.setDeltaMovement(ejectX, 0.22, ejectZ);
            player.hurtMarked = true;
            player.getPersistentData().putInt("YsmBlackHoleEjectTicks", 8);
        }
        return true;
    }

    private static void loadBodySlotsIntoPlayer(ServerPlayer player, BodyContents contents) {
        Inventory inv = player.getInventory();
        List<ItemStack> stored = contents.storedSlots();
        for (int i = 0; i < 27; i++) {
            inv.setItem(9 + i, i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            int idx = 27 + i;
            inv.armor.set(i, idx < stored.size() ? stored.get(idx).copy() : ItemStack.EMPTY);
        }
        ItemStack savedOffhand = 31 < stored.size() ? stored.get(31).copy() : ItemStack.EMPTY;
        if (!savedOffhand.isEmpty()) {
            if (inv.offhand.get(0).isEmpty()) {
                inv.offhand.set(0, savedOffhand);
            } else {
                inv.placeItemBackInInventory(savedOffhand);
            }
        }
    }

    public static void applyBodyVisuals(ServerPlayer player, BodyContents contents) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(SLIME_SCALE_ID);
        }
        player.refreshDisplayName();
        player.refreshTabListName();
        YsmBridge.applyModelToPlayer(player, contents.modelId(), contents.textureId());
    }

    public static void applySlimeVisuals(ServerPlayer player) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && !scaleAttr.hasModifier(SLIME_SCALE_ID)) {
            scaleAttr.addTransientModifier(new AttributeModifier(SLIME_SCALE_ID, -0.62, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    public static void syncPlayerState(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player,
                new SyncBodyStatePayload(player.getId(), att.getEquippedBody())
        );
    }

    public static void syncShopState(ServerPlayer player) {
        ShopSavedData shop = ShopSavedData.get(player.serverLevel());
        PacketDistributor.sendToPlayer(player, new SyncShopStatePayload(
                shop.getPriceForPlayer(player.getUUID()),
                !shop.hasClaimedFree(player.getUUID()),
                shop.getPurchasedOwners()
        ));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ServerLevel srvLevel = player.serverLevel();

        // Handle Personality Excretion Potion countdown (5s Blindness + Nausea -> eject uncursed body + 15s Blockage buff)
        MobEffectInstance excretionInst = player.getEffect(YsmBodyMod.EXCRETION_EFFECT);
        if (excretionInst != null) {
            att.setExcretionActive(true);
            att.setExcretionLastDuration(excretionInst.getDuration());
        } else if (att.isExcretionActive()) {
            boolean completedNaturally = att.getExcretionLastDuration() <= 2;
            att.setExcretionActive(false);
            att.setExcretionLastDuration(0);
            if (completedNaturally && att.hasBody() && !cannotLeaveBody(player)) {
                if (detachBodyToWorldEntity(player, player.position())) {
                    player.addEffect(new MobEffectInstance(YsmBodyMod.BLOCKAGE_EFFECT, 300, 0));
                }
            }
        }

        // Handle Prank Personality Excretion Potion countdown (same as above, NO Blockage buff)
        MobEffectInstance prankInst = player.getEffect(YsmBodyMod.PRANK_EXCRETION_EFFECT);
        if (prankInst != null) {
            att.setPrankExcretionActive(true);
            att.setPrankExcretionLastDuration(prankInst.getDuration());
        } else if (att.isPrankExcretionActive()) {
            boolean completedNaturally = att.getPrankExcretionLastDuration() <= 2;
            att.setPrankExcretionActive(false);
            att.setPrankExcretionLastDuration(0);
            if (completedNaturally && att.hasBody() && !cannotLeaveBody(player)) {
                detachBodyToWorldEntity(player, player.position());
            }
        }

        // Permanent Weakness V (amp 4) and Mining Fatigue V (amp 4) while wearing a Hollow Body
        if (isWearingHollowBody(player)) {
            MobEffectInstance weak = player.getEffect(MobEffects.WEAKNESS);
            if (weak == null || weak.getAmplifier() < 4 || weak.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 4, true, false, true));
            }
            MobEffectInstance fatigue = player.getEffect(MobEffects.DIG_SLOWDOWN);
            if (fatigue == null || fatigue.getAmplifier() < 4 || fatigue.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4, true, false, true));
            }
        }
        // 记录真实水平位移（供高跟鞋按速度发声与战斗服走动/奔跑触发判定共用）
        double prevMoveX = player.getPersistentData().contains("YsmPrevMoveX") ? player.getPersistentData().getDouble("YsmPrevMoveX") : player.getX();
        double prevMoveZ = player.getPersistentData().contains("YsmPrevMoveZ") ? player.getPersistentData().getDouble("YsmPrevMoveZ") : player.getZ();
        double moveDx = player.getX() - prevMoveX;
        double moveDz = player.getZ() - prevMoveZ;
        double moveDist = Math.sqrt(moveDx * moveDx + moveDz * moveDz);
        player.getPersistentData().putDouble("YsmPrevMoveX", player.getX());
        player.getPersistentData().putDouble("YsmPrevMoveZ", player.getZ());
        if (moveDist > 1.5) moveDist = 0.0; // 忽略传送

        // 洗脑员高跟鞋: 奔跑无加速效果 + 跳跃高度上限 0.5 格 + 脚步频率与行走速度一致且奔跑时频率加快
        boolean wearingHeels = HollowBodyEntity.isBrainwashBoots(player.getItemBySlot(EquipmentSlot.FEET));
        AttributeInstance heelsSprintAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (heelsSprintAttr != null) {
            if (wearingHeels && player.isSprinting()) {
                if (!heelsSprintAttr.hasModifier(HEELS_SPRINT_NEGATE_ID)) {
                    // 抵消原版奔跑的 +30% 移速加成 (1.3 * (1 - 0.23077) = 1.0)，实现奔跑无加速效果
                    heelsSprintAttr.addTransientModifier(new AttributeModifier(HEELS_SPRINT_NEGATE_ID, -0.23077, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (heelsSprintAttr.hasModifier(HEELS_SPRINT_NEGATE_ID)) {
                heelsSprintAttr.removeModifier(HEELS_SPRINT_NEGATE_ID);
            }
        }
        if (wearingHeels) {
            boolean wasOnGround = player.getPersistentData().getBoolean("YsmHeelsPrevGround");
            boolean onGround = player.onGround();

            if (onGround && moveDist > 0.005) {
                double distAcc = player.getPersistentData().getDouble("YsmHeelsDistAcc") + moveDist;
                // 正常行走按步距 1.55 格发声（与原版步频一致），奔跑时（无加速）步距缩至 1.05 格使频率加快
                double stepThreshold = player.isSprinting() ? 1.05 : 1.55;
                if (distAcc >= stepThreshold) {
                    distAcc = distAcc % stepThreshold;
                    boolean leftFoot = !player.getPersistentData().getBoolean("YsmHeelsLeftFoot");
                    player.getPersistentData().putBoolean("YsmHeelsLeftFoot", leftFoot);
                    float pitch = leftFoot ? 0.96F : 1.02F;
                    srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                            YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.50F, pitch);
                }
                player.getPersistentData().putDouble("YsmHeelsDistAcc", distAcc);
            } else if (wasOnGround && !onGround && player.getDeltaMovement().y > 0.12) {
                // 轻盈起跳木跟声 (柔和版)
                srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.42F, 1.05F);
            } else if (!wasOnGround && onGround) {
                // 轻盈落地木跟声 (柔和版)
                srvLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.56F, 0.92F);
            }
            player.getPersistentData().putBoolean("YsmHeelsPrevGround", onGround);
        }
        AttributeInstance heelsJumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (heelsJumpAttr != null) {
            if (wearingHeels) {
                if (!heelsJumpAttr.hasModifier(HEELS_JUMP_ID)) {
                    heelsJumpAttr.addTransientModifier(new AttributeModifier(HEELS_JUMP_ID, -0.4086, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (heelsJumpAttr.hasModifier(HEELS_JUMP_ID)) {
                heelsJumpAttr.removeModifier(HEELS_JUMP_ID);
            }
        }

        // 洗脑员下装：穿着在空体怪身体时，往身体特殊栏加入不可摘下的跳蛋
        if (isWearingHollowBody(player) && HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS))) {
            ItemStack eqBody = att.getEquippedBody();
            BodyContents eqContents = eqBody.get(YsmBodyMod.BODY_CONTENTS.get());
            if (eqContents != null && eqContents.specialSlot().isEmpty()) {
                ItemStack updatedBody = eqBody.copy();
                updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(), eqContents.withSpecialSlot(new ItemStack(YsmBodyMod.VIBRATOR_EGG.get())));
                att.setEquippedBody(updatedBody);
                syncPlayerState(player);
            }
        }

        // 调教结束后 25 秒：缓慢1、强制下蹲、不能跳跃和奔跑
        int weakTicks = att.getPostTrainWeakTicks();
        AttributeInstance postJumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (weakTicks > 0) {
            att.setPostTrainWeakTicks(weakTicks - 1);
            if (!(player.getVehicle() instanceof PodSeatEntity)) {
                player.setShiftKeyDown(true);
            }
            if (player.isSprinting()) player.setSprinting(false);
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false, true));
            }
            if (postJumpAttr != null && !postJumpAttr.hasModifier(POST_TRAIN_JUMP_ID)) {
                postJumpAttr.addTransientModifier(new AttributeModifier(POST_TRAIN_JUMP_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (weakTicks == 1) {
                player.setShiftKeyDown(false);
                player.setPose(net.minecraft.world.entity.Pose.STANDING);
                syncPostTrainState(player);
            }
        } else if (postJumpAttr != null && postJumpAttr.hasModifier(POST_TRAIN_JUMP_ID)) {
            postJumpAttr.removeModifier(POST_TRAIN_JUMP_ID);
        }

        // 调教结束后 5 分钟：走路冒爱心粒子 + 即使没跳蛋也会滴水 + 隐形身体绑定诅咒
        int afterglowTicks = att.getPostTrainAfterglowTicks();
        if (afterglowTicks > 0) {
            att.setPostTrainAfterglowTicks(afterglowTicks - 1);
            double horizSpeedSq = player.getDeltaMovement().horizontalDistanceSqr();
            if (horizSpeedSq > 0.002 && player.tickCount % 12 == 0) {
                srvLevel.sendParticles(ParticleTypes.HEART,
                        player.getX(), player.getY() + 0.4, player.getZ(),
                        1, 0.25, 0.15, 0.25, 0.02);
            }
            if (player.tickCount % 22 == 0) {
                double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);
                srvLevel.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER,
                        player.getX(), crotchY, player.getZ(),
                        1, 0.06, 0.01, 0.06, 0.0);
                if (player.tickCount % 44 == 0) {
                    srvLevel.playSound(null, player.getX(), crotchY, player.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS, 0.35F, 1.05F);
                }
            }
            if (afterglowTicks == 1 || afterglowTicks % 100 == 0) {
                syncPostTrainState(player);
            }
        }

        RemoteEggData activeEgg = getActiveEggData(player);
        int charmLevel = getEquippedCharmLevel(player);
        MobEffectInstance climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);

        // Req 3: 10-second (200 ticks) post-climax refractory cooldown after every climax ends
        int immunityTicks = att.getPostClimaxImmunityTicks();
        if (immunityTicks > 0) {
            att.setPostClimaxImmunityTicks(immunityTicks - 1);
            if (climaxInst != null) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        } else if (immunityTicks == -1 && climaxInst == null) {
            // Climax just ended -> start 10-second (200 ticks) post-climax cooldown!
            att.setPostClimaxImmunityTicks(200);
            immunityTicks = 200;
        }
        boolean inPostClimaxCooldown = att.getPostClimaxImmunityTicks() > 0;

        // 1. Handle Aphrodisiac Charm (催情符): immediately grant & sustain Climax I/II while equipped (outside 10s post-climax cooldown); remove immediately when unequipped
        if (charmLevel > 0 && !inPostClimaxCooldown) {
            int targetAmp = charmLevel - 1;
            att.setCharmClimaxActive(true);
            if (climaxInst == null || climaxInst.getAmplifier() != targetAmp || climaxInst.getDuration() <= 40) {
                if (climaxInst != null && climaxInst.getAmplifier() != targetAmp) {
                    player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                }
                BodyContents bcCharm = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                boolean isForcedCharm = bcCharm != null && bcCharm.specialSlot().getItem() instanceof AphrodisiacCharmItem ac && ac.isForced();
                applyClimaxWithReason(player, 400, targetAmp, false, true, true, isForcedCharm ? "强制催情符" : "催情符");
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (att.isCharmClimaxActive()) {
            att.setCharmClimaxActive(false);
            if (climaxInst != null) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        }

        // 2. If egg was unequipped or turned off while under sustained Gear 3 / Remote Aphrodisiac mode, clear sustained climax
        if (climaxInst != null && activeEgg == null && charmLevel == 0 && att.isEggClimaxSustained()) {
            att.setEggClimaxSustained(false);
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            climaxInst = null;
        }

        // 3. Remote Egg Aphrodisiac Mode / Gear 3 sustained climax (ONLY sustained while egg is active and mode/gear is on!)
        if (activeEgg != null && activeEgg.aphrodisiac() && climaxInst != null) {
            att.setEggClimaxSustained(true);
            if (climaxInst.getAmplifier() < 1 || climaxInst.getDuration() <= 40) {
                applyClimaxWithReason(player, 400, 1, false, true, true, "远程跳蛋的催情模式");
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (activeEgg != null && activeEgg.clampedGear() == 3 && climaxInst != null) {
            att.setEggClimaxSustained(true);
            if (climaxInst.getDuration() <= 40) {
                INTERNAL_CLIMAX_ANNOUNCED.set(true);
                try {
                    player.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 400, climaxInst.getAmplifier(), false, true, true));
                } finally {
                    INTERNAL_CLIMAX_ANNOUNCED.set(false);
                }
                climaxInst = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
            }
        } else if (att.isEggClimaxSustained()) {
            att.setEggClimaxSustained(false);
            if (climaxInst != null && charmLevel == 0) {
                player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
                climaxInst = null;
            }
        }

        if (player.isSpectator() && climaxInst != null) {
            player.removeEffect(YsmBodyMod.CLIMAX_EFFECT);
            climaxInst = null;
        }
        boolean isClimaxing = climaxInst != null && !player.isSpectator();
        boolean isClimaxLevel2 = climaxInst != null && climaxInst.getAmplifier() >= 1;
        player.getPersistentData().putInt("YsmLastClimaxAmp", isClimaxing ? climaxInst.getAmplifier() : -1);
        if (isClimaxing) {
            // Sentinel -1 indicates climax is currently active so ending triggers the 10s cooldown
            att.setPostClimaxImmunityTicks(-1);
        }
        // 高潮内置隐藏效果：等效虚弱 V（攻击力 -20）与挖掘疲劳 V（攻速 -50%，挖矿速度在 BreakSpeed 中大幅降低），不显示额外药水图标
        AttributeInstance atkDmgAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkDmgAttr != null) {
            if (isClimaxing) {
                if (!atkDmgAttr.hasModifier(CLIMAX_WEAKNESS_ID)) {
                    atkDmgAttr.addTransientModifier(new AttributeModifier(CLIMAX_WEAKNESS_ID, -20.0, AttributeModifier.Operation.ADD_VALUE));
                }
            } else if (atkDmgAttr.hasModifier(CLIMAX_WEAKNESS_ID)) {
                atkDmgAttr.removeModifier(CLIMAX_WEAKNESS_ID);
            }
        }
        AttributeInstance atkSpdAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (atkSpdAttr != null) {
            if (isClimaxing) {
                if (!atkSpdAttr.hasModifier(CLIMAX_FATIGUE_ID)) {
                    atkSpdAttr.addTransientModifier(new AttributeModifier(CLIMAX_FATIGUE_ID, -0.50, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (atkSpdAttr.hasModifier(CLIMAX_FATIGUE_ID)) {
                atkSpdAttr.removeModifier(CLIMAX_FATIGUE_ID);
            }
        }

        // 4. Forced sneaking during BOTH Climax I and Climax II
        if (isClimaxing && !player.isShiftKeyDown() && !(player.getVehicle() instanceof PodSeatEntity)) {
            player.setShiftKeyDown(true);
        }

        // 5. Movement speed control:
        //    - Climax II (amplifier >= 1): completely immobilized (-100% speed)
        //    - Climax I  (amplifier == 0): Slowness III movement speed (-45% speed, matching vanilla Slowness III)
        AttributeInstance moveSpeedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeedAttr != null) {
            if (isClimaxLevel2) {
                if (moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX1_SLOW_ID);
                }
                if (!moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.addTransientModifier(new AttributeModifier(CLIMAX_IMMOBILIZE_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                Vec3 vel = player.getDeltaMovement();
                if (vel.x != 0.0 || vel.z != 0.0) {
                    player.setDeltaMovement(0.0, vel.y, 0.0);
                    player.hurtMarked = true;
                }
            } else if (isClimaxing) {
                if (moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX_IMMOBILIZE_ID);
                }
                if (!moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.addTransientModifier(new AttributeModifier(CLIMAX1_SLOW_ID, -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else {
                if (moveSpeedAttr.hasModifier(CLIMAX_IMMOBILIZE_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX_IMMOBILIZE_ID);
                }
                if (moveSpeedAttr.hasModifier(CLIMAX1_SLOW_ID)) {
                    moveSpeedAttr.removeModifier(CLIMAX1_SLOW_ID);
                }
            }
        }

        // Climax jump height capped to ~0.1 blocks (default JUMP_STRENGTH 0.42 * 0.215 = 0.0903 -> ~0.10 block peak)
        AttributeInstance jumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            if (isClimaxing) {
                if (!jumpAttr.hasModifier(CLIMAX_JUMP_ID)) {
                    jumpAttr.addTransientModifier(new AttributeModifier(CLIMAX_JUMP_ID, -0.785, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (jumpAttr.hasModifier(CLIMAX_JUMP_ID)) {
                jumpAttr.removeModifier(CLIMAX_JUMP_ID);
            }
        }

        // Handle Climax I & Climax II particles and crotch water drip sound
        if (isClimaxing) {
            double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);
            int dropCount = isClimaxLevel2 ? 8 : 4;
            int dripSoundInterval = isClimaxLevel2 ? 4 : 7;
            float dripSoundVol = isClimaxLevel2 ? 1.0F : 0.75F;

            srvLevel.sendParticles(
                    ParticleTypes.FALLING_DRIPSTONE_WATER,
                    player.getX(), crotchY, player.getZ(),
                    dropCount, 0.16, 0.02, 0.16, 0.0
            );
            if (player.tickCount % dripSoundInterval == 0) {
                srvLevel.playSound(
                        null,
                        player.getX(), crotchY, player.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                        SoundSource.PLAYERS,
                        dripSoundVol,
                        0.95F + srvLevel.random.nextFloat() * 0.25F
                );
            }
            if (isClimaxLevel2) {
                // Continuous abundant heart particles around head & body during Climax II
                srvLevel.sendParticles(
                        ParticleTypes.HEART,
                        player.getX(), player.getY() + player.getBbHeight() + 0.35, player.getZ(),
                        4, 0.42, 0.25, 0.42, 0.03
                );
            } else if (player.tickCount % 3 == 0) {
                srvLevel.sendParticles(
                        ParticleTypes.HEART,
                        player.getX(), player.getY() + player.getBbHeight() + 0.35, player.getZ(),
                        2, 0.28, 0.18, 0.28, 0.02
                );
            }
        }

        // 洗脑员高跟鞋缓慢效果：默认缓慢 II (amp=1)，若体内有跳蛋则升级至缓慢 III (amp=2)
        if (wearingHeels) {
            int heelsSlowAmp = (activeEgg != null) ? 2 : 1;
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getAmplifier() < heelsSlowAmp || slow.getDuration() <= 10) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, heelsSlowAmp, true, false, true));
            }
        }

        // 洗脑员战斗服：走路每秒 4%、跑步每秒 8% 触发 12 秒高潮 I；高潮 I 期间再次触发则获得剩余时长的高潮 II
        if (HollowBodyEntity.isBrainwashChestplate(player.getItemBySlot(EquipmentSlot.CHEST))) {
            double walkAcc = player.getPersistentData().getDouble("YsmChestMoveAcc") + moveDist;
            if (player.tickCount % 20 == 0) {
                player.getPersistentData().putDouble("YsmChestMoveAcc", 0.0);
                if (walkAcc > 0.12) {
                    boolean sprinting = player.isSprinting();
                    float chance = sprinting ? 0.08F : 0.04F;
                    tryTriggerChestplateClimax(player, chance, sprinting ? "穿着洗脑员战斗服奔跑" : "穿着洗脑员战斗服走动");
                }
            } else {
                player.getPersistentData().putDouble("YsmChestMoveAcc", walkAcc);
            }
        }

        // Handle active Vibrator Egg / Remote Vibrator Egg equipped in current body's special accessory slot
        if (activeEgg != null) {
            int gear = activeEgg.clampedGear();
            int slowAmp = Math.max(gear - 1, wearingHeels ? 2 : 0); // Gear 1->I, 2->II, 3->III; with heels -> at least III

            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow == null || slow.getAmplifier() != slowAmp || slow.getDuration() <= 10) {
                if (slow != null && slow.getAmplifier() != slowAmp) {
                    player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                }
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, true, false, true));
            }

            double crotchY = player.getY() + (player.isShiftKeyDown() ? 0.56 : 0.72);

            // Multiplayer proximity buzzing: nearby players within 6.5 blocks hear 3D positional buzzing from the wearer's crotch position (closer = clearer, strictly capped below wearer's own volume)
            if (player.tickCount % 14 == 0) {
                float wearerVol = getWearerBuzzVolume(gear);
                float buzzPitch = 0.45F;
                double maxHearDist = 6.5;
                long seed = srvLevel.random.nextLong();
                for (ServerPlayer listener : srvLevel.players()) {
                    if (listener != player && listener.level() == srvLevel) {
                        double dist = listener.distanceTo(player);
                        if (dist <= maxHearDist) {
                            float proximity = Math.max(0.18F, 1.0F - (float) (dist / maxHearDist));
                            // Scale 3D world volume cleanly while capping strictly below wearer's own perceived volume
                            float base3dVol = switch (gear) {
                                case 1 -> 0.16F;
                                case 3 -> 0.42F;
                                default -> 0.28F;
                            };
                            float nearbyVol = Math.min(wearerVol * 0.95F, base3dVol * proximity);
                            // Ensure audible 3D volume floor so OpenAL doesn't cull it while still staying below wearerVol
                            nearbyVol = Math.min(wearerVol * 0.95F, Math.max(nearbyVol, wearerVol * 0.55F * proximity));
                            listener.connection.send(new ClientboundSoundPacket(
                                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BEE_LOOP),
                                    SoundSource.PLAYERS,
                                    player.getX(),
                                    crotchY,
                                    player.getZ(),
                                    nearbyVol,
                                    buzzPitch,
                                    seed
                            ));
                        }
                    }
                }
            }

            // Normal crotch drip particle & sound scaled by gear when not climaxing
            if (!isClimaxing) {
                int dripParticleInterval = (gear == 1) ? 16 : (gear == 3 ? 5 : 10);
                int dripSoundInterval = (gear == 1) ? 42 : (gear == 3 ? 16 : 28);
                float dripSoundVol = (gear == 1) ? 0.24F : (gear == 3 ? 0.45F : 0.32F);

                if (player.tickCount % dripParticleInterval == 0) {
                    srvLevel.sendParticles(
                            ParticleTypes.FALLING_DRIPSTONE_WATER,
                            player.getX(), crotchY, player.getZ(),
                            1, 0.05, 0.01, 0.05, 0.0
                    );
                }
                if (player.tickCount % dripSoundInterval == 0) {
                    srvLevel.playSound(
                            null,
                            player.getX(), crotchY, player.getZ(),
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                            SoundSource.PLAYERS,
                            dripSoundVol,
                            1.05F + srvLevel.random.nextFloat() * 0.2F
                    );
                }
            }

            // Climax trigger timer scaled by gear (paused during the 10s post-climax cooldown)
            if (!inPostClimaxCooldown && !isClimaxing) {
                int cd = att.getClimaxCooldownTicks();
                int maxCdForGear = (gear == 1) ? 6000 : (gear == 3 ? 600 : 3600);
                if (cd < 0 || cd > maxCdForGear) {
                    att.setClimaxCooldownTicks(getRandomCooldownForGear(srvLevel, gear));
                } else if (cd == 0) {
                    int amp = activeEgg.aphrodisiac() ? 1 : 0;
                    boolean sustained = activeEgg.aphrodisiac() || gear == 3;
                    int dur = sustained ? 400 : 200;
                    att.setEggClimaxSustained(sustained);
                    BodyContents bcEgg = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                    boolean isRemoteEgg = bcEgg != null && bcEgg.specialSlot().is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get());
                    applyClimaxWithReason(player, dur, amp, false, true, true, isRemoteEgg ? "体内的远程跳蛋" : "体内的跳蛋");
                    att.setClimaxCooldownTicks(getRandomCooldownForGear(srvLevel, gear));
                } else {
                    att.setClimaxCooldownTicks(cd - 1);
                }
            }
        } else {
            if (att.getClimaxCooldownTicks() != -1) {
                att.setClimaxCooldownTicks(-1);
                stopBuzzSoundAround(player);
            }
        }

        if (player.onGround() && player.getY() > player.level().getMinBuildHeight() + 2) {
            BlockPos below = player.blockPosition().below();
            if (!player.level().getBlockState(below).isAir()) {
                att.updateSafePos(player.blockPosition(), player.level().dimension().location().toString());
            }
        }

        if (att.hasBody()) {
            BodyContents worn = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (worn != null && player.tickCount % 20 == 0) {
                String srvModel = YsmBridge.getServerPlayerYsmModelId(player);
                // 仅在模型 ID 确实不一致时才重新同步，且每秒最多检查一次，避免高频触发 ysm model set 打断动作
                if (!srvModel.isEmpty() && !srvModel.equals(worn.modelId())) {
                    YsmBridge.applyModelToPlayer(player, worn.modelId(), worn.textureId());
                }
            }
        } else {
            String srvModel = YsmBridge.getServerPlayerYsmModelId(player);
            if (!srvModel.isEmpty() && !"default".equals(srvModel)) {
                YsmBridge.applyModelToPlayer(player, "default", "-");
            }
            applySlimeVisuals(player);
            Inventory inv = player.getInventory();
            boolean ejectedAny = false;
            for (int i = 9; i < 36; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            for (int i = 0; i < 4; i++) {
                ItemStack s = inv.armor.get(i);
                if (!s.isEmpty()) {
                    inv.armor.set(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            // Slime form is allowed to equip items in the offhand slot (slot 40)
            if (ejectedAny) {
                player.displayClientMessage(Component.translatable("message.ysmbody.slime_no_bag").withStyle(ChatFormatting.RED), true);
            }
            handleBlackHoleAttraction(player);
        }
    }

    private static double getRadiusForBlackHoleMode(int mode) {
        if (mode <= 0) return 0.0;
        int rangeTier = BlackHoleTotemItem.getRangeTier(mode);
        return switch (rangeTier) {
            case 1 -> 5.0;
            case 2 -> 15.0;
            case 3 -> 25.0;
            case 4 -> 40.0;
            default -> 5.0;
        };
    }

    private static int getBlackHoleModeFromStack(ItemStack stack) {
        if (stack == null || !stack.is(YsmBodyMod.BODY_SHELL.get())) return 0;
        BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        return contents != null ? contents.blackHoleMode() : 0;
    }

    private static void handleBlackHoleAttraction(ServerPlayer player) {
        if (!player.isAlive() || player.isDeadOrDying() || player.isSpectator()) {
            return;
        }
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody() || player.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
            return;
        }

        ServerLevel level = player.serverLevel();
        double maxScanRadius = 40.5;
        AABB searchBox = player.getBoundingBox().inflate(maxScanRadius);

        Entity nearestTarget = null;
        BlockPos nearestPodPos = null;
        int nearestMode = 0;
        double nearestDistSq = Double.MAX_VALUE;

        for (BodyEntity bodyEntity : level.getEntitiesOfClass(BodyEntity.class, searchBox)) {
            if (bodyEntity.isAlive()) {
                int mode = getBlackHoleModeFromStack(bodyEntity.getBodyStack());
                if (mode > 0) {
                    double r = getRadiusForBlackHoleMode(mode);
                    double dSq = bodyEntity.distanceToSqr(player);
                    if (dSq <= r * r && dSq < nearestDistSq) {
                        nearestDistSq = dSq;
                        nearestTarget = bodyEntity;
                        nearestMode = mode;
                    }
                }
            }
        }

        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, searchBox)) {
            if (stand.isAlive() && stand.getPersistentData().contains("YsmBodyItem")) {
                ItemStack body = ItemStack.parseOptional(level.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                int mode = getBlackHoleModeFromStack(body);
                if (mode > 0) {
                    double r = getRadiusForBlackHoleMode(mode);
                    double dSq = stand.distanceToSqr(player);
                    if (dSq <= r * r && dSq < nearestDistSq) {
                        nearestDistSq = dSq;
                        nearestTarget = stand;
                        nearestMode = mode;
                    }
                }
            }
        }

        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, searchBox)) {
            if (itemEntity.isAlive()) {
                int mode = getBlackHoleModeFromStack(itemEntity.getItem());
                if (mode > 0) {
                    // Prevent black-hole/gravity body item entities from despawning
                    itemEntity.setUnlimitedLifetime();
                    double r = getRadiusForBlackHoleMode(mode);
                    double dSq = itemEntity.distanceToSqr(player);
                    if (dSq <= r * r && dSq < nearestDistSq) {
                        nearestDistSq = dSq;
                        nearestTarget = itemEntity;
                        nearestMode = mode;
                    }
                }
            }
        }

        for (HollowBodyEntity hollow : level.getEntitiesOfClass(HollowBodyEntity.class, searchBox)) {
            if (hollow.isAlive() && hollow.isBlackHoleActive() && !hollow.getBodyStack().isEmpty()) {
                // 空体怪吸收范围 10 格，按距离分段递减：
                // 0~2m 超级黑洞(6), 2~3m 黑洞(5), 3~5m 强(3), 5~7m 中(2), 7~10m 弱(1)
                double r = 10.0;
                double dSq = hollow.distanceToSqr(player);
                if (dSq <= r * r && dSq < nearestDistSq) {
                    double d = Math.sqrt(dSq);
                    int dynStrength;
                    if (d <= 2.0) {
                        dynStrength = 6;
                    } else if (d <= 3.0) {
                        dynStrength = 5;
                    } else if (d <= 5.0) {
                        dynStrength = 3;
                    } else if (d <= 7.0) {
                        dynStrength = 2;
                    } else {
                        dynStrength = 1;
                    }
                    nearestDistSq = dSq;
                    nearestTarget = hollow;
                    nearestMode = BlackHoleTotemItem.encodeMode(2, dynStrength);
                }
            }
        }

        // Scan nearby OPEN BodyPodBlockEntity blocks (closed doors do NOT attract!)
        int scanR = 40;
        BlockPos pPos = player.blockPosition();
        int minCx = (pPos.getX() - scanR) >> 4;
        int maxCx = (pPos.getX() + scanR) >> 4;
        int minCz = (pPos.getZ() - scanR) >> 4;
        int maxCz = (pPos.getZ() + scanR) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                var chunk = level.getChunk(cx, cz);
                for (var be : chunk.getBlockEntities().values()) {
                    if (be instanceof BodyPodBlockEntity podBe && !podBe.getStoredBody().isEmpty()) {
                        BlockState podState = podBe.getBlockState();
                        if (podState.getBlock() instanceof BodyPodBlock && podState.getValue(BodyPodBlock.OPEN)) {
                            int mode = getBlackHoleModeFromStack(podBe.getStoredBody());
                            if (mode > 0) {
                                double r = getRadiusForBlackHoleMode(mode);
                                BlockPos bp = podBe.getBlockPos();
                                double dSq = player.distanceToSqr(bp.getX() + 0.5, bp.getY() + 0.8, bp.getZ() + 0.5);
                                if (dSq <= r * r && dSq < nearestDistSq) {
                                    nearestDistSq = dSq;
                                    nearestTarget = null;
                                    nearestPodPos = bp;
                                    nearestMode = mode;
                                }
                            }
                        }
                    }
                }
            }
        }

        if ((nearestTarget == null && nearestPodPos == null) || nearestMode <= 0) return;

        int strengthTier = BlackHoleTotemItem.getStrengthTier(nearestMode);
        double pullRadius = getRadiusForBlackHoleMode(nearestMode);
        double enterRadius = switch (strengthTier) {
            case 6 -> 2.15;
            case 5 -> 1.65;
            case 4 -> 1.35;
            default -> 1.15;
        };

        Vec3 targetPos = (nearestPodPos != null)
                ? new Vec3(nearestPodPos.getX() + 0.5, nearestPodPos.getY() + 0.8, nearestPodPos.getZ() + 0.5)
                : nearestTarget.position().add(0.0, Math.max(0.2, nearestTarget.getBbHeight() * 0.4), 0.0);
        Vec3 diff = targetPos.subtract(player.position());
        double dist = diff.length();
        if (dist > pullRadius) return;

        int ejectTicks = player.getPersistentData().getInt("YsmBlackHoleEjectTicks");
        if (ejectTicks > 0) {
            player.getPersistentData().putInt("YsmBlackHoleEjectTicks", ejectTicks - 1);
            // 前 3 tick 让史莱姆短促弹出，不施加吸力
            if (ejectTicks > 5) {
                return;
            }
            // 后 5 tick 快速拉回吸收，动画更短促利落
            Vec3 pullDir = diff.normalize();
            double pullRatio = (6 - ejectTicks) / 5.0;
            Vec3 pullMotion = player.getDeltaMovement().scale(0.55).add(pullDir.scale(0.24 + 0.36 * pullRatio));
            player.setDeltaMovement(pullMotion);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 0.25, player.getZ(), 2, 0.1, 0.1, 0.1, 0.05);
            return;
        }

        if (dist <= enterRadius) {
            boolean absorbed = false;
            if (nearestPodPos != null) {
                if (level.getBlockEntity(nearestPodPos) instanceof BodyPodBlockEntity podBe && !podBe.getStoredBody().isEmpty()) {
                    BlockState podState = podBe.getBlockState();
                    if (podState.getBlock() instanceof BodyPodBlock && podState.getValue(BodyPodBlock.OPEN)) {
                        ItemStack stack = podBe.extractStoredBody();
                        enterBody(player, stack);
                        BodyPodBlock.seatPlayerInPod(level, nearestPodPos, podState, player);
                        if (podBe.isBrainwashPod()) {
                            BodyPodBlock.setDoorOpen(level, nearestPodPos, podState, false);
                            if (podBe.isAutoStart()) {
                                podBe.startTraining();
                            }
                        }
                        absorbed = true;
                    }
                }
            } else if (nearestTarget instanceof BodyEntity bodyEntity) {
                ItemStack stack = bodyEntity.getBodyStack().copy();
                bodyEntity.discard();
                enterBody(player, stack);
                absorbed = true;
            } else if (nearestTarget instanceof ArmorStand stand) {
                ItemStack body = ItemStack.parseOptional(level.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    enterBody(player, body);
                    absorbed = true;
                }
            } else if (nearestTarget instanceof ItemEntity itemEntity) {
                ItemStack stack = itemEntity.getItem().copyWithCount(1);
                itemEntity.getItem().shrink(1);
                if (itemEntity.getItem().isEmpty()) {
                    itemEntity.discard();
                }
                enterBody(player, stack);
                absorbed = true;
            } else if (nearestTarget instanceof HollowBodyEntity hollow) {
                hollow.setBlackHoleActive(false);
                ItemStack stack = hollow.getBodyStack().copy();
                BodyContents c = stack.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null) {
                    String mId = c.modelId();
                    String tId = c.textureId();
                    String dName = c.modelDisplayName();
                    if ("default".equals(mId) || YsmModelCatalog.isHollowExcludedModel(mId, dName)) {
                        YsmModelCatalog.ModelEntry picked = YsmModelCatalog.pickRandomModel(level);
                        mId = picked.modelId();
                        tId = picked.textureId();
                        dName = mId;
                    }
                    BodyContents updatedContents = BodyContents.createFresh(mId, tId, dName, c.buyerName())
                            .withStoredSlots(c.storedSlots())
                            .withSpecialSlot(c.specialSlot())
                            .withBlackHoleMode(0)
                            .withHollowBody(true);
                    stack.set(YsmBodyMod.BODY_CONTENTS.get(), updatedContents);
                }
                hollow.discard();
                enterBody(player, stack);
                boolean hasBrainwashHelmet = HollowBodyEntity.isBrainwashHelmet(player.getItemBySlot(EquipmentSlot.HEAD));
                boolean hasBrainwashLegs = HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS));
                int climaxDur = hasBrainwashHelmet ? 600 : 300;
                int soulBindDur = hasBrainwashHelmet ? 1200 : 600;
                int climaxAmp = hasBrainwashLegs ? 1 : 0;
                applyClimaxWithReason(player, climaxDur, climaxAmp, false, true, true, "被空体怪强行吸入");
                player.addEffect(new MobEffectInstance(YsmBodyMod.SOUL_BINDING_EFFECT, soulBindDur, 0, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 4, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4, true, false, true));
                absorbed = true;
            }
            if (absorbed) {
                playBlackHoleAbsorbSound(player);
            }
            return;
        }

        Vec3 dir = diff.normalize();
        double closeness = 1.0 - Math.min(dist / pullRadius, 1.0);
        double damping;
        double pullStrength;
        switch (strengthTier) {
            case 1 -> { // 弱
                damping = 0.88;
                pullStrength = 0.025 + closeness * 0.03;
            }
            case 2 -> { // 中（对应原引力）
                damping = 0.82;
                pullStrength = 0.055 + closeness * 0.055;
            }
            case 3 -> { // 强
                damping = 0.72;
                pullStrength = 0.13 + closeness * 0.20;
            }
            case 4 -> { // 极强（对应原黑洞）
                damping = 0.60;
                pullStrength = 0.25 + closeness * 0.45;
            }
            case 5 -> { // 黑洞
                damping = 0.45;
                pullStrength = 0.50 + closeness * 0.75;
            }
            default -> { // 6: 超级黑洞（玩家能察觉瞬间剧烈拉扯，但完全反应不过来、无法反制即被吸入）
                damping = 0.22;
                pullStrength = 1.25 + closeness * 1.65;
            }
        }
        Vec3 newMotion = player.getDeltaMovement().scale(damping).add(dir.scale(pullStrength));
        player.setDeltaMovement(newMotion);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
    }


    private static final ThreadLocal<Boolean> UPGRADING_CLIMAX_GUARD = ThreadLocal.withInitial(() -> false);
    private static final String CLIMAX_SCOREBOARD_OBJ = "ysm_climax_count";
    private static boolean pendingRestoreDeathMessages = false;

    private static void clearHollowBodyClimaxScore(MinecraftServer server) {
        if (server == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(CLIMAX_SCOREBOARD_OBJ);
        if (obj != null) {
            scoreboard.resetSinglePlayerScore(ScoreHolder.forNameOnly("空体怪"), obj);
        }
    }

    private static void incrementClimaxScore(ServerPlayer player) {
        if (player == null || player.server == null) return;
        Scoreboard scoreboard = player.server.getScoreboard();
        Objective obj = scoreboard.getObjective(CLIMAX_SCOREBOARD_OBJ);
        if (obj == null) {
            obj = scoreboard.addObjective(
                    CLIMAX_SCOREBOARD_OBJ,
                    ObjectiveCriteria.DUMMY,
                    Component.literal("§d高潮次数"),
                    ObjectiveCriteria.RenderType.INTEGER,
                    true,
                    null
            );
            if (scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR) == null) {
                scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, obj);
            }
        }
        // 清理服务器内残留的“空体怪”高潮计分项
        scoreboard.resetSinglePlayerScore(ScoreHolder.forNameOnly("空体怪"), obj);
        // 始终使用玩家真实游戏名作为 ScoreHolder，即使在空体怪身体里也计入玩家本人名下
        String realName = player.getGameProfile().getName();
        scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly(realName), obj).increment();
    }

    @SubscribeEvent
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        if (pendingRestoreDeathMessages) {
            pendingRestoreDeathMessages = false;
            event.getServer().getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES).set(true, event.getServer());
        }
    }

    @SubscribeEvent
    public static void onClimaxShieldBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getBlocked()) return;
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            // 高潮期间使用护盾被攻击后立马破盾
            player.getCooldowns().addCooldown(Items.SHIELD, 100);
            player.stopUsingItem();
            player.level().broadcastEntityEvent(player, (byte) 30);
        }
    }


    @SubscribeEvent
    public static void onPodInWallDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getVehicle() instanceof PodSeatEntity
                && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        // 记录箭矢高潮来源（供屏幕下方提示使用）
        if (event.getEntity() instanceof ServerPlayer hitPlayer
                && event.getSource().getDirectEntity() instanceof AbstractArrow hitArrow) {
            if (hitArrow.getPersistentData().getBoolean("YsmClimaxArcherArrow")) {
                hitPlayer.getPersistentData().putString("YsmPendingClimaxReason", "被高潮射手射中");
                hitPlayer.getPersistentData().putLong("YsmPendingClimaxTick", hitPlayer.level().getGameTime());
            } else if (hitArrow instanceof Arrow regularArrow) {
                ItemStack pickup = regularArrow.getPickupItemStackOrigin();
                PotionContents pc = pickup.isEmpty() ? null : pickup.get(DataComponents.POTION_CONTENTS);
                if (pc != null && (pc.is(YsmBodyMod.APHRODISIAC_POTION_1) || pc.is(YsmBodyMod.APHRODISIAC_POTION_2))) {
                    hitPlayer.getPersistentData().putString("YsmPendingClimaxReason", "被催情之箭射中");
                    hitPlayer.getPersistentData().putLong("YsmPendingClimaxTick", hitPlayer.level().getGameTime());
                }
            }
        }
        // 仅当玩家被命中时“已经处于高潮状态”，才标记拦截刷新/叠加；冷却期或非高潮状态绝不拦截
        if (event.getEntity() instanceof ServerPlayer player
                && event.getSource().getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentData().getBoolean("YsmClimaxArcherArrow")
                && player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            player.getPersistentData().putLong("YsmArcherBlockClimaxTick", player.level().getGameTime());
        }
        // 高潮射手对处于高潮状态的玩家伤害翻倍
        if (event.getEntity() instanceof ServerPlayer targetPlayer
                && targetPlayer.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            boolean fromClimaxArcher = event.getSource().getEntity() instanceof ClimaxArcherEntity
                    || (event.getSource().getDirectEntity() instanceof AbstractArrow arr
                        && arr.getPersistentData().getBoolean("YsmClimaxArcherArrow"));
            if (fromClimaxArcher) {
                event.setAmount(event.getAmount() * 2.0F);
            }
        }
    }

    public static boolean isInBrainwashPodSeat(Player player) {
        if (player != null && player.getVehicle() instanceof PodSeatEntity seat) {
            if (player.level().getBlockEntity(seat.getPodPos()) instanceof BodyPodBlockEntity podBe) {
                return podBe.isBrainwashPod();
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerLoggedInClearHollowScore(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearHollowBodyClimaxScore(player.server);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOutPodCleanup(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getVehicle() instanceof PodSeatEntity seat) {
            BlockPos podPos = seat.getPodPos();
            Level lvl = player.level();
            player.stopRiding();
            seat.discard();
            if (lvl.getBlockEntity(podPos) instanceof BodyPodBlockEntity podBe) {
                if (!podBe.hasOccupant() && podBe.isTrainingActive()) {
                    podBe.stopTraining(false);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodBlockBreak(BlockEvent.BreakEvent event) {
        if (isInBrainwashPodSeat(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (isInBrainwashPodSeat(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isInBrainwashPodSeat(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!isInBrainwashPodSeat(player)) return;
        PodSeatEntity seat = (PodSeatEntity) player.getVehicle();
        BlockPos clickedPos = event.getPos();
        BlockState clickedState = event.getLevel().getBlockState(clickedPos);
        boolean isOwnPod = clickedState.getBlock() instanceof BodyPodBlock
                && BodyPodBlock.getBasePos(clickedPos, clickedState).equals(seat.getPodPos());
        if (!isOwnPod) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        // 在洗脑舱内右键自己的洗脑舱：仅允许开关门，禁止触发手持物品效果
        if (!event.getItemStack().isEmpty()) {
            if (!event.getLevel().isClientSide && player instanceof ServerPlayer sp
                    && event.getHand() == InteractionHand.MAIN_HAND) {
                BlockPos basePos = seat.getPodPos();
                BlockState baseState = event.getLevel().getBlockState(basePos);
                if (event.getLevel().getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe) {
                    if (podBe.isLocked() && podBe.isTrainingActive()) {
                        sp.displayClientMessage(Component.literal("§c洗脑舱门已锁定，调教进行中无法打开！"), true);
                    } else {
                        boolean nextOpen = !baseState.getValue(BodyPodBlock.OPEN);
                        BodyPodBlock.setDoorOpen(event.getLevel(), basePos, baseState, nextOpen);
                    }
                }
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isInBrainwashPodSeat(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBrainwashPodEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isInBrainwashPodSeat(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClimaxBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player == null) return;
        if (isInBrainwashPodSeat(player)) {
            event.setNewSpeed(0.0F);
            event.setCanceled(true);
            return;
        }
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            // 等效挖掘疲劳 V 的挖掘减速（内置于高潮效果，不显示额外状态图标）
            event.setNewSpeed(event.getNewSpeed() * 0.0027F);
        }
    }

    @SubscribeEvent
    public static void onClimaxArcherEffectApplicable(MobEffectEvent.Applicable event) {
        if (UPGRADING_CLIMAX_GUARD.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || !inst.is(YsmBodyMod.CLIMAX_EFFECT)) return;
        long hitTick = player.getPersistentData().getLong("YsmArcherBlockClimaxTick");
        if (hitTick > 0 && Math.abs(player.level().getGameTime() - hitTick) <= 1) {
            player.getPersistentData().remove("YsmArcherBlockClimaxTick");
            if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerShootAphrodisiacArrow(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(arrow.getOwner() instanceof Player)) return;
        ItemStack pickup = arrow.getPickupItemStackOrigin();
        if (pickup.isEmpty()) return;
        PotionContents pc = pickup.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return;
        // 玩家射出的催情之箭 I / II 均延长至 10 秒 (200 ticks)
        if (pc.is(YsmBodyMod.APHRODISIAC_POTION_2)) {
            arrow.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 200, 1));
        } else if (pc.is(YsmBodyMod.APHRODISIAC_POTION_1)) {
            arrow.addEffect(new MobEffectInstance(YsmBodyMod.CLIMAX_EFFECT, 200, 0));
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof PodSeatEntity seat) {
            if (seat.isLockedTraining() && event.getEntityMounting() instanceof ServerPlayer) {
                event.setCanceled(true);
            }
        }
    }


    private static void tryTriggerChestplateClimax(ServerPlayer player, float chance, String reason) {
        if (player == null || player.isSpectator()) return;
        if (!HollowBodyEntity.isBrainwashChestplate(player.getItemBySlot(EquipmentSlot.CHEST))) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.getPostClimaxImmunityTicks() > 0) return;
        MobEffectInstance existing = player.getEffect(YsmBodyMod.CLIMAX_EFFECT);
        if (existing != null && existing.getAmplifier() >= 1) return; // 已是高潮 II 不再重复触发
        if (player.getRandom().nextFloat() < chance) {
            if (existing == null) {
                // 首次触发：12 秒 (240 ticks) 高潮 I
                applyClimaxWithReason(player, 240, 0, false, true, true, reason);
            } else {
                // 高潮 I 期间再次触发：获得剩余时长的高潮 II
                applyClimaxWithReason(player, Math.max(1, existing.getDuration()), 1, false, true, true, reason);
            }
        }
    }

    @SubscribeEvent
    public static void onChestplateAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.10F, "穿着洗脑员战斗服攻击");
        }
    }

    @SubscribeEvent
    public static void onChestplateRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSecretTotemRedeem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.isShiftKeyDown()) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.PAPER)) return;
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName == null) return;
        String code = customName.getString().trim();
        java.util.List<ItemStack> rewards = new java.util.ArrayList<>();
        switch (code) {
            case "ysmt1" -> rewards.add(new ItemStack(YsmBodyMod.MYSTIC_TOTEM.get()));
            case "ysmt2" -> rewards.add(new ItemStack(YsmBodyMod.WONDER_TOTEM.get()));
            case "ysmt3" -> rewards.add(new ItemStack(YsmBodyMod.BLACK_HOLE_TOTEM.get()));
            case "ysmt4" -> rewards.add(new ItemStack(YsmBodyMod.LEWD_TOTEM.get()));
            case "ysmtall" -> {
                rewards.add(new ItemStack(YsmBodyMod.MYSTIC_TOTEM.get()));
                rewards.add(new ItemStack(YsmBodyMod.WONDER_TOTEM.get()));
                rewards.add(new ItemStack(YsmBodyMod.BLACK_HOLE_TOTEM.get()));
                rewards.add(new ItemStack(YsmBodyMod.LEWD_TOTEM.get()));
            }
            default -> {
                return;
            }
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        for (ItemStack reward : rewards) {
            if (!player.getInventory().add(reward)) {
                player.drop(reward, false);
            }
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onChestplateRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent
    public static void onChestplateInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服交互");
        }
    }

    @SubscribeEvent
    public static void onChestplateJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide) {
            tryTriggerChestplateClimax(player, 0.15F, "穿着洗脑员战斗服跳跃");
        }
    }

    @SubscribeEvent
    public static void onBrainwashArmorEquipped(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getSlot().isArmor()) return;
        ItemStack to = event.getTo();
        ItemStack from = event.getFrom();
        if (HollowBodyEntity.isBrainwashHelmet(to) && !ItemStack.isSameItem(from, to)) {
            // 穿戴洗脑头盔改为金属头盔穿戴音效
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.95F);
        } else if (HollowBodyEntity.isBrainwashBoots(to) && !ItemStack.isSameItem(from, to)) {
            // 高跟鞋穿戴轻盈木跟声 (07A)
            player.level().playSound(null, player.blockPosition(), YsmBodyMod.HEELS_STEP_SOUND.get(), SoundSource.PLAYERS, 0.82F, 1.00F);
        } else if (HollowBodyEntity.isBrainwashArmor(to) && !ItemStack.isSameItem(from, to)) {
            // 色气紧身胶衣穿戴音效：柔和贴身滑动 + 轻微湿润紧致吸附声
            player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.85F, 1.35F);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.45F, 1.45F);
        }
    }

    @SubscribeEvent
    public static void onBrainwashLeggingsClimaxUpgrade(MobEffectEvent.Added event) {
        if (UPGRADING_CLIMAX_GUARD.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || !inst.is(YsmBodyMod.CLIMAX_EFFECT)) return;

        int prevAmp = player.getPersistentData().contains("YsmLastClimaxAmp")
                ? player.getPersistentData().getInt("YsmLastClimaxAmp") : -1;
        if (prevAmp < 0) {
            incrementClimaxScore(player);
        }

        // 外部来源（催情药水、催情之箭、高潮射手等）的高潮播报
        if (!INTERNAL_CLIMAX_ANNOUNCED.get()) {
            String reason = "催情药水";
            long pendingTick = player.getPersistentData().getLong("YsmPendingClimaxTick");
            if (Math.abs(player.level().getGameTime() - pendingTick) <= 3) {
                String pending = player.getPersistentData().getString("YsmPendingClimaxReason");
                if (!pending.isBlank()) {
                    reason = pending;
                }
                player.getPersistentData().remove("YsmPendingClimaxReason");
            }
            if (prevAmp < 0) {
                broadcastClimaxActionBar(player, reason, false);
            } else if (prevAmp == 0 && inst.getAmplifier() >= 1) {
                broadcastClimaxActionBar(player, reason, true);
            }
        }

        // 洗脑员下装：无论是否为空体怪，只要穿着下装，高潮 I 均自动升级为高潮 II
        if (inst.getAmplifier() == 0 && HollowBodyEntity.isBrainwashLeggings(player.getItemBySlot(EquipmentSlot.LEGS))) {
            UPGRADING_CLIMAX_GUARD.set(true);
            INTERNAL_CLIMAX_ANNOUNCED.set(true);
            try {
                player.addEffect(new MobEffectInstance(
                        YsmBodyMod.CLIMAX_EFFECT,
                        inst.getDuration(),
                        1,
                        inst.isAmbient(),
                        inst.isVisible(),
                        inst.showIcon()
                ));
            } finally {
                INTERNAL_CLIMAX_ANNOUNCED.set(false);
                UPGRADING_CLIMAX_GUARD.set(false);
            }
            if (prevAmp == 0) {
                broadcastClimaxActionBar(player, "洗脑员下装", true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null) return;
        if (player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
            String raw = event.getRawText();
            int len = (raw == null) ? 1 : Math.max(1, raw.codePointCount(0, raw.length()));
            String transformed = buildClimaxMoanText(player.getRandom(), len);
            event.setCanceled(true);
            PlayerChatMessage sysMsg = PlayerChatMessage.system(transformed);
            player.server.getPlayerList().broadcastChatMessage(sysMsg, player, ChatType.bind(ChatType.CHAT, player));
        } else if (hasLewdSpeech(player)) {
            String transformed = LewdSpeechData.getRandomLine(player.getRandom());
            event.setCanceled(true);
            PlayerChatMessage sysMsg = PlayerChatMessage.system(transformed);
            player.server.getPlayerList().broadcastChatMessage(sysMsg, player, ChatType.bind(ChatType.CHAT, player));
        }
    }

    public static String buildClimaxMoanText(net.minecraft.util.RandomSource random, int originalLen) {
        int targetLen = Math.max(4, originalLen + 3);
        StringBuilder sb = new StringBuilder();
        int remaining = targetLen;
        while (remaining > 0) {
            boolean typeA = random.nextBoolean();
            // Decide segment length (minimum 3 chars so e.g. "嗯嗯♡" or "齁哦♡" has body + '♡')
            int segLen;
            if (remaining <= 7) {
                segLen = remaining;
            } else {
                int maxSeg = Math.min(8, remaining - 3);
                segLen = 4 + random.nextInt(Math.max(1, maxSeg - 3));
            }
            if (typeA && segLen >= 3) {
                sb.append("齁");
                sb.append("哦".repeat(segLen - 2));
                sb.append("♡");
            } else if (segLen >= 2) {
                sb.append("嗯".repeat(segLen - 1));
                sb.append("♡");
            } else {
                sb.append("♡");
            }
            remaining -= segLen;
        }
        return sb.toString();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) applyBodyVisuals(player, contents);
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
            syncShopState(player);
            syncPostTrainState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) applyBodyVisuals(player, contents);
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            PlayerBodyAttachment att = target.getData(YsmBodyMod.PLAYER_BODY);
            PacketDistributor.sendToPlayer(
                    viewer,
                    new SyncBodyStatePayload(target.getId(), att.getEquippedBody())
            );
        }
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Player player = event.getEntity();
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                event.setDisplayname(Component.literal(contents.getEffectiveOverheadName()));
                return;
            }
        }
        event.setDisplayname(Component.literal(player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
        Player player = event.getEntity();
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                event.setDisplayName(Component.literal(contents.getEffectiveOverheadName()));
                return;
            }
        }
        event.setDisplayName(Component.literal(player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        if (left.is(YsmBodyMod.BODY_SHELL.get()) && event.getRight().isEmpty()) {
            String newName = event.getName();
            BodyContents contents = left.get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null && newName != null && !newName.isBlank()) {
                ItemStack out = left.copy();
                BodyContents updated = contents.withCustomName(newName);
                out.set(YsmBodyMod.BODY_CONTENTS.get(), updated);
                out.set(DataComponents.CUSTOM_NAME, Component.literal(newName).withStyle(ChatFormatting.AQUA));
                event.setOutput(out);
                event.setCost(1);
                event.setMaterialCost(0);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractArmorStandSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ArmorStand stand)) return;
        if (event.getLevel().isClientSide) return;
        if (handleArmorStandServer(event.getEntity(), stand, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractArmorStandGeneral(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ArmorStand stand)) return;
        if (event.getLevel().isClientSide) return;
        if (handleArmorStandServer(event.getEntity(), stand, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean handleArmorStandServer(Player player, ArmorStand stand, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        ItemStack held = serverPlayer.getItemInHand(hand);
        boolean hasStoredBody = stand.getPersistentData().contains("YsmBodyItem");

        // Block offhand from ever placing armor/items onto an ArmorStand that holds a body
        if (hand != InteractionHand.MAIN_HAND) {
            return hasStoredBody;
        }

        PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);

        if (held.is(YsmBodyMod.BODY_SHELL.get())) {
            ItemStack existing = hasStoredBody
                    ? ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"))
                    : ItemStack.EMPTY;

            ItemStack toPlace = held.copyWithCount(1);
            stand.getPersistentData().put("YsmBodyItem", toPlace.save(serverPlayer.registryAccess()));
            stand.getPersistentData().putString("YsmStandAnim", "idle");
            stand.getPersistentData().putInt("YsmStandFrame", 0);
            stand.setCustomName(null);
            stand.setCustomNameVisible(false);
            stand.setShowArms(true);

            if (!serverPlayer.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (!existing.isEmpty()) {
                serverPlayer.getInventory().placeItemBackInInventory(existing);
            }
            syncArmorStandToClients(stand, toPlace, "idle", 0);
            serverPlayer.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        } else if (hasStoredBody) {
            // Black Hole Totem & Lewd Totem ONLY work when equipped in OFFHAND (bind/unbind like Mystic Totem)
            ItemStack offhandStack = serverPlayer.getOffhandItem();
            if (offhandStack.getItem() instanceof BlackHoleTotemItem) {
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                ItemStack updated = BlackHoleTotemItem.tryToggleBlackHoleOnBodyStack(serverPlayer, offhandStack, body);
                if (updated != null) {
                    stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                    String anim = stand.getPersistentData().getString("YsmStandAnim");
                    if (anim.isEmpty()) anim = "idle";
                    int frame = stand.getPersistentData().getInt("YsmStandFrame");
                    syncArmorStandToClients(stand, updated, anim, frame);
                }
                return true;
            }
            if (offhandStack.getItem() instanceof LewdTotemItem) {
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                ItemStack updated = LewdTotemItem.tryToggleLewdOnBodyStack(serverPlayer, offhandStack, body);
                if (updated != null) {
                    stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                    String anim = stand.getPersistentData().getString("YsmStandAnim");
                    if (anim.isEmpty()) anim = "idle";
                    int frame = stand.getPersistentData().getInt("YsmStandFrame");
                    syncArmorStandToClients(stand, updated, anim, frame);
                }
                return true;
            }
            // Whenever the ArmorStand has a body, NEVER allow vanilla equipment/item placement onto the stand!
            if (!att.hasBody()) {
                if (serverPlayer.hasEffect(YsmBodyMod.BLOCKAGE_EFFECT)) {
                    serverPlayer.displayClientMessage(Component.translatable("message.ysmbody.blocked_enter").withStyle(ChatFormatting.RED), true);
                    return true;
                }
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                if (isBlackHoleEjecting(serverPlayer)) {
                    return true;
                }
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    enterBody(serverPlayer, body);
                }
                return true;
            } else if (serverPlayer.isShiftKeyDown()) {
                // Req 6: Sneak + right-click retrieves the body from the ArmorStand into player's inventory
                ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                stand.getPersistentData().remove("YsmStandAnim");
                stand.getPersistentData().remove("YsmStandFrame");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
                if (!body.isEmpty()) {
                    serverPlayer.getInventory().placeItemBackInInventory(body);
                }
                serverPlayer.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
                return true;
            } else {
                // Req 6: Normal right-click ONLY triggers Mystic Totem if held in offhand; otherwise no action (and blocks vanilla armor placement)
                ItemStack offhand = serverPlayer.getOffhandItem();
                if (offhand.getItem() instanceof MysticTotemItem) {
                    ItemStack body = ItemStack.parseOptional(serverPlayer.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                    ItemStack updated = MysticTotemItem.tryToggleCurseOnBodyStack(serverPlayer, offhand, body, stand.blockPosition());
                    if (updated != null) {
                        stand.getPersistentData().put("YsmBodyItem", updated.save(serverPlayer.registryAccess()));
                        String anim = stand.getPersistentData().getString("YsmStandAnim");
                        if (anim.isEmpty()) anim = "idle";
                        int frame = stand.getPersistentData().getInt("YsmStandFrame");
                        syncArmorStandToClients(stand, updated, anim, frame);
                    }
                }
                return true;
            }
        }
        return false;
    }

    public static void handleArmorStandPoseUpdate(ServerPlayer player, UpdateArmorStandPosePayload payload) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Entity target = level.getEntity(payload.entityId());
        if (!(target instanceof ArmorStand stand)) return;
        if (!stand.getPersistentData().contains("YsmBodyItem")) return;

        ItemStack body = ItemStack.parseOptional(player.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
        if (payload.retrieve()) {
            stand.getPersistentData().remove("YsmBodyItem");
            stand.getPersistentData().remove("YsmStandAnim");
            stand.getPersistentData().remove("YsmStandFrame");
            stand.setCustomName(null);
            stand.setCustomNameVisible(false);
            syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);
            if (!body.isEmpty()) {
                player.getInventory().placeItemBackInInventory(body);
            }
            level.playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        } else {
            String anim = (payload.animName() == null || payload.animName().isBlank()) ? "idle" : payload.animName();
            int frame = Math.max(0, Math.min(200, payload.frameTick()));
            stand.getPersistentData().putString("YsmStandAnim", anim);
            stand.getPersistentData().putInt("YsmStandFrame", frame);
            stand.setYRot(payload.yaw());
            stand.setYBodyRot(payload.yaw());
            stand.setYHeadRot(payload.yaw());
            syncArmorStandToClients(stand, body, anim, frame);
            level.playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.7F, 1.25F);
        }
    }

    public static void syncArmorStandToClients(ArmorStand stand, ItemStack bodyStack, String animName, int frameTick) {
        PacketDistributor.sendToPlayersTrackingEntity(
                stand,
                new SyncArmorStandPayload(stand.getId(), bodyStack, animName, frameTick)
        );
    }

    @SubscribeEvent
    public static void onTrackArmorStand(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ArmorStand stand && event.getEntity() instanceof ServerPlayer viewer) {
            if (stand.getPersistentData().contains("YsmBodyItem")) {
                ItemStack body = ItemStack.parseOptional(stand.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                String anim = stand.getPersistentData().getString("YsmStandAnim");
                if (anim.isEmpty()) anim = "idle";
                int frame = stand.getPersistentData().getInt("YsmStandFrame");
                PacketDistributor.sendToPlayer(viewer, new SyncArmorStandPayload(stand.getId(), body, anim, frame));
            }
        }
    }

    @SubscribeEvent
    public static void onArmorStandRemoved(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof ArmorStand stand)) return;
        if (stand.level().isClientSide || !(stand.level() instanceof ServerLevel serverLevel)) return;

        Entity.RemovalReason reason = stand.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return;

        if (stand.getPersistentData().contains("YsmBodyItem")) {
            ItemStack body = ItemStack.parseOptional(
                    stand.registryAccess(),
                    stand.getPersistentData().getCompound("YsmBodyItem")
            );
            stand.getPersistentData().remove("YsmBodyItem");
            stand.getPersistentData().remove("YsmStandAnim");
            stand.getPersistentData().remove("YsmStandFrame");

            if (!body.isEmpty()) {
                syncArmorStandToClients(stand, ItemStack.EMPTY, "idle", 0);

                BodyEntity bodyEntity = new BodyEntity(YsmBodyMod.BODY_ENTITY.get(), serverLevel);
                bodyEntity.moveTo(stand.getX(), stand.getY(), stand.getZ(), stand.getYRot(), 0.0F);
                bodyEntity.setBodyStack(body.copyWithCount(1));
                serverLevel.addFreshEntity(bodyEntity);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // 自定义死亡播报（在脱体前判定是否处于空体怪身体中）
        boolean inHollowBody = isWearingHollowBody(player);
        boolean killedByClimaxArcher = event.getSource().getEntity() instanceof ClimaxArcherEntity
                || (event.getSource().getDirectEntity() instanceof AbstractArrow arr
                    && arr.getPersistentData().getBoolean("YsmClimaxArcherArrow"));
        boolean isClimaxDeath = player.hasEffect(YsmBodyMod.CLIMAX_EFFECT) || killedByClimaxArcher;

        if ((inHollowBody || isClimaxDeath)
                && player.server.getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES)) {
            String playerName = player.getDisplayName().getString();
            Component customDeathMsg;
            if (inHollowBody && isClimaxDeath) {
                customDeathMsg = Component.literal(playerName + "想要用空体怪的身体体验极致的爽感时失去了自我");
            } else if (isClimaxDeath) {
                customDeathMsg = Component.literal(playerName + "在极致的潮吹中被爽死了");
            } else {
                String vanillaStr = player.getCombatTracker().getDeathMessage().getString();
                String reason = vanillaStr;
                if (reason.startsWith(playerName)) {
                    reason = reason.substring(playerName.length()).trim();
                }
                customDeathMsg = Component.literal(playerName + "使用空体怪的身体时" + reason);
            }
            player.server.getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES).set(false, player.server);
            pendingRestoreDeathMessages = true;
            player.server.getPlayerList().broadcastSystemMessage(customDeathMsg, false);
        }

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;

        // Only Mystic Totem Binding Curse keeps body attached on death; Soul Binding buff still detaches on death!
        if (hasBindingCurse(player) || hasPostTrainBinding(player)) {
            player.server.execute(() -> {
                if (player.isAlive() || player.isDeadOrDying()) {
                    player.sendSystemMessage(Component.translatable("message.ysmbody.cursed_cannot_leave").withStyle(ChatFormatting.DARK_PURPLE));
                }
            });
            return;
        }

        ServerLevel level = player.serverLevel();
        Vec3 spawnPos = player.position();
        boolean inVoid = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.getY() < level.getMinBuildHeight();

        if (inVoid) {
            BlockPos safe = att.getLastSafePos();
            if (safe.equals(BlockPos.ZERO)) {
                safe = level.getSharedSpawnPos();
            }
            spawnPos = Vec3.atBottomCenterOf(safe.above());
            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.void_recovered",
                    safe.getX(), safe.getY() + 1, safe.getZ()
            ).withStyle(ChatFormatting.GOLD));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.death_dropped",
                    (int) spawnPos.x, (int) spawnPos.y, (int) spawnPos.z
            ).withStyle(ChatFormatting.YELLOW));
        }

        detachBodyInternal(player, spawnPos, true);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        if (!(event.getOriginal() instanceof ServerPlayer oldPlayer)) return;

        PlayerBodyAttachment oldAtt = oldPlayer.getData(YsmBodyMod.PLAYER_BODY);
        PlayerBodyAttachment newAtt = newPlayer.getData(YsmBodyMod.PLAYER_BODY);
        newAtt.updateSafePos(oldAtt.getLastSafePos(), oldAtt.getLastSafeDim());

        if (event.isWasDeath() && oldAtt.hasBody() && (hasBindingCurse(oldPlayer) || hasPostTrainBinding(oldPlayer))) {
            newAtt.setEquippedBody(oldAtt.getEquippedBody().copy());
            BodyContents contents = newAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                loadBodySlotsIntoPlayer(newPlayer, contents);
                applyBodyVisuals(newPlayer, contents);
            }
        } else {
            newAtt.setEquippedBody(ItemStack.EMPTY);
            applySlimeVisuals(newPlayer);
        }
        syncPlayerState(newPlayer);
        syncShopState(newPlayer);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    applyBodyVisuals(player, contents);
                }
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
            syncShopState(player);
            syncPostTrainState(player);
        }
    }
}
