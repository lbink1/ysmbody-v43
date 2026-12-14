package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.GoblinEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class BodyLocatorItem extends Item {
    public BodyLocatorItem(Properties properties) {
        super(properties);
    }

    private static boolean belongsToPlayer(BodyContents c, String playerName) {
        if (c == null || c.hollowBody()) return false;
        return playerName.equalsIgnoreCase(c.buyerName());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MinecraftServer server = sp.server;
            WildBodySavedData wildData = WildBodySavedData.get(server);
            String myName = sp.getGameProfile().getName();
            List<String> entries = new ArrayList<>();
            Set<UUID> seenUuids = new HashSet<>();

            // 1. 扫描当前已加载维度的野外身体并同步持久化记录
            for (ServerLevel srvLevel : server.getAllLevels()) {
                String dimName = UniversalBodyFinderItem.formatDimName(srvLevel.dimension());
                for (Entity entity : srvLevel.getAllEntities()) {
                    if (entity instanceof BodyEntity bodyEnt && bodyEnt.isAlive()) {
                        if (wildData.isConsumed(bodyEnt.getUUID())) continue;
                        ItemStack bs = bodyEnt.getBodyStack();
                        BodyContents c = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                        if (c != null && !c.hollowBody()) {
                            wildData.trackBodyEntity(srvLevel, bodyEnt);
                        }
                        boolean owned = sp.getUUID().equals(bodyEnt.getOwnerUUID()) || belongsToPlayer(c, myName);
                        if (owned && c != null && !c.hollowBody()) {
                            seenUuids.add(bodyEnt.getUUID());
                            entries.add(String.format("§e[%s] §f%s §7(地上) §bX:%d Y:%d Z:%d",
                                    dimName, c.modelDisplayName(),
                                    bodyEnt.blockPosition().getX(), bodyEnt.blockPosition().getY(), bodyEnt.blockPosition().getZ()));
                        }
                    } else if (entity instanceof GoblinEntity goblin && goblin.isAlive() && !goblin.getPossessedBodyStack().isEmpty()) {
                        ItemStack bs = goblin.getPossessedBodyStack();
                        BodyContents c = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                        if (c != null && !c.hollowBody()) {
                            wildData.trackGoblinBody(srvLevel, goblin);
                        }
                        boolean owned = sp.getUUID().equals(goblin.getVictimPlayerUuid()) || belongsToPlayer(c, myName);
                        if (owned && c != null && !c.hollowBody()) {
                            seenUuids.add(goblin.getUUID());
                            entries.add(String.format("§e[%s] §f%s §c(被哥布林控制) §bX:%d Y:%d Z:%d",
                                    dimName, c.modelDisplayName(),
                                    goblin.blockPosition().getX(), goblin.blockPosition().getY(), goblin.blockPosition().getZ()));
                        }
                    } else if (entity instanceof ItemEntity itemEnt && itemEnt.isAlive()) {
                        if (wildData.isConsumed(itemEnt.getUUID())) continue;
                        ItemStack is = itemEnt.getItem();
                        if (is.is(YsmBodyMod.BODY_SHELL.get())) {
                            BodyContents c = is.get(YsmBodyMod.BODY_CONTENTS.get());
                            if (c != null && !c.hollowBody()) {
                                wildData.trackBodyItem(srvLevel, itemEnt);
                            }
                            if (belongsToPlayer(c, myName)) {
                                seenUuids.add(itemEnt.getUUID());
                                entries.add(String.format("§e[%s] §f%s §7(掉落物) §bX:%d Y:%d Z:%d",
                                        dimName, c.modelDisplayName(),
                                        itemEnt.blockPosition().getX(), itemEnt.blockPosition().getY(), itemEnt.blockPosition().getZ()));
                            }
                        }
                    }
                }
            }

            // 2. 补齐未加载维度/区块（如末地、下界）的持久化身体记录
            for (WildBodySavedData.WildBodyEntry entry : wildData.getAllEntries()) {
                if (seenUuids.contains(entry.entityUuid())) continue;
                ItemStack bs = entry.bodyStack();
                if (bs == null || bs.isEmpty() || !bs.is(YsmBodyMod.BODY_SHELL.get())) {
                    wildData.removeEntity(entry.entityUuid());
                    continue;
                }
                BodyContents c = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c == null || c.hollowBody()) {
                    wildData.removeEntity(entry.entityUuid());
                    continue;
                }
                ResourceLocation dimLoc = ResourceLocation.tryParse(entry.dimId());
                ServerLevel srcLevel = dimLoc == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
                if (srcLevel != null) {
                    long chunkKey = ChunkPos.asLong(entry.pos().getX() >> 4, entry.pos().getZ() >> 4);
                    if (srcLevel.areEntitiesLoaded(chunkKey) && srcLevel.getEntity(entry.entityUuid()) == null) {
                        wildData.removeEntity(entry.entityUuid());
                        continue;
                    }
                }
                boolean owned = sp.getUUID().equals(entry.ownerUuid()) || belongsToPlayer(c, myName);
                if (owned) {
                    String dimName = UniversalBodyFinderItem.formatDimName(entry.dimId());
                    String kindTag = "G".equals(entry.kind())
                            ? "§c(被哥布林控制)"
                            : ("I".equals(entry.kind()) ? "§7(掉落物)" : "§7(地上)");
                    BlockPos p = entry.pos();
                    entries.add(String.format("§e[%s] §f%s %s §bX:%d Y:%d Z:%d",
                            dimName, c.modelDisplayName(), kindTag,
                            p.getX(), p.getY(), p.getZ()));
                }
            }

            // 3. 检查是否被在线玩家穿戴且正处于哥布林控制状态
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (!other.isAlive()) continue;
                PlayerBodyAttachment oAtt = other.getData(YsmBodyMod.PLAYER_BODY);
                if (!oAtt.hasBody()) continue;
                BodyContents oc = oAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (belongsToPlayer(oc, myName) && BodyLogicHandler.isGoblinControlling(other)) {
                    String dimName = UniversalBodyFinderItem.formatDimName(other.serverLevel().dimension());
                    BlockPos op = other.blockPosition();
                    entries.add(String.format("§e[%s] §f%s §c(被哥布林控制) §bX:%d Y:%d Z:%d",
                            dimName, oc.modelDisplayName(),
                            op.getX(), op.getY(), op.getZ()));
                }
            }

            sp.level().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.3F);
            if (entries.isEmpty()) {
                sp.sendSystemMessage(Component.literal("§7[身体搜寻器] 未找到在地上丢失或被哥布林控制的属于你的身体。"));
            } else {
                sp.sendSystemMessage(Component.literal("§b§l=== [身体搜寻器] 共找到 " + entries.size() + " 具属于你的身体 ==="));
                for (int i = 0; i < entries.size(); i++) {
                    sp.sendSystemMessage(Component.literal("§7" + (i + 1) + ". " + entries.get(i)));
                }
            }
            sp.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("右键查看自己在地上丢失或被哥布林控制的身体坐标（不含舱内/展示柜/盔甲架）").withStyle(ChatFormatting.AQUA));
    }
}
