package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.WildBodySavedData;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.network.OpenUniversalTeleporterPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class UniversalBodyFinderItem extends Item {
    public UniversalBodyFinderItem(Properties properties) {
        super(properties);
    }

    public static String formatDimName(ResourceKey<Level> dim) {
        if (dim == Level.OVERWORLD) return "主世界";
        if (dim == Level.NETHER) return "下界";
        if (dim == Level.END) return "末地";
        return dim.location().toString();
    }

    public static String formatDimName(String dimId) {
        if ("minecraft:overworld".equals(dimId)) return "主世界";
        if ("minecraft:the_nether".equals(dimId)) return "下界";
        if ("minecraft:the_end".equals(dimId)) return "末地";
        return dimId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MinecraftServer server = sp.server;
            WildBodySavedData wildData = WildBodySavedData.get(server);
            List<String> keys = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            Set<UUID> seenUuids = new HashSet<>();

            // 1. 扫描所有已加载维度中的实体并同步登记到持久化索引，排除空体怪、展示柜、盔甲架、洗脑舱和穿戴中的身体
            for (ServerLevel srvLevel : server.getAllLevels()) {
                String dimId = srvLevel.dimension().location().toString();
                String dimName = formatDimName(srvLevel.dimension());
                for (Entity entity : srvLevel.getAllEntities()) {
                    if (entity instanceof BodyEntity bodyEnt && bodyEnt.isAlive()) {
                        if (wildData.isConsumed(bodyEnt.getUUID())) continue;
                        BodyContents c = bodyEnt.getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                        if (c != null && c.hollowBody()) continue;
                        wildData.trackBodyEntity(srvLevel, bodyEnt);
                        seenUuids.add(bodyEnt.getUUID());
                        String modelName = (c != null && !c.modelDisplayName().isBlank()) ? c.modelDisplayName() : "未知身体";
                        String ownerName = (c != null && !c.getEffectiveOverheadName().isBlank()) ? c.getEffectiveOverheadName() : "无署名";
                        keys.add("E|" + dimId + "|" + bodyEnt.getUUID());
                        labels.add(String.format("§e[%s] §f%s §7(%s) §b%d,%d,%d",
                                dimName, modelName, ownerName,
                                bodyEnt.blockPosition().getX(), bodyEnt.blockPosition().getY(), bodyEnt.blockPosition().getZ()));
                    } else if (entity instanceof ItemEntity itemEnt && itemEnt.isAlive()) {
                        if (wildData.isConsumed(itemEnt.getUUID())) continue;
                        ItemStack is = itemEnt.getItem();
                        if (is.is(YsmBodyMod.BODY_SHELL.get())) {
                            BodyContents c = is.get(YsmBodyMod.BODY_CONTENTS.get());
                            if (c != null && c.hollowBody()) continue;
                            wildData.trackBodyItem(srvLevel, itemEnt);
                            seenUuids.add(itemEnt.getUUID());
                            String modelName = (c != null && !c.modelDisplayName().isBlank()) ? c.modelDisplayName() : "未知身体";
                            String ownerName = (c != null && !c.getEffectiveOverheadName().isBlank()) ? c.getEffectiveOverheadName() : "无署名";
                            keys.add("I|" + dimId + "|" + itemEnt.getUUID());
                            labels.add(String.format("§e[%s] §f%s §7(%s·掉落物) §b%d,%d,%d",
                                    dimName, modelName, ownerName,
                                    itemEnt.blockPosition().getX(), itemEnt.blockPosition().getY(), itemEnt.blockPosition().getZ()));
                        }
                    }
                }
            }

            // 2. 合并来自未加载区块/维度（例如末地、下界、主世界远处）的持久化记录
            for (WildBodySavedData.WildBodyEntry entry : wildData.getAllEntries()) {
                if (seenUuids.contains(entry.entityUuid())) continue;
                if ("G".equals(entry.kind())) continue;
                ItemStack bs = entry.bodyStack();
                if (bs == null || bs.isEmpty() || !bs.is(YsmBodyMod.BODY_SHELL.get())) {
                    wildData.removeEntity(entry.entityUuid());
                    continue;
                }
                BodyContents c = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                if (c != null && c.hollowBody()) {
                    wildData.removeEntity(entry.entityUuid());
                    continue;
                }

                // 如果目标区块的实体列表已经处于加载状态但实体已不存在，说明该身体已被取走或销毁，清理失效记录
                ResourceLocation dimLoc = ResourceLocation.tryParse(entry.dimId());
                ServerLevel srcLevel = dimLoc == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
                if (srcLevel != null) {
                    long chunkKey = ChunkPos.asLong(entry.pos().getX() >> 4, entry.pos().getZ() >> 4);
                    if (srcLevel.areEntitiesLoaded(chunkKey) && srcLevel.getEntity(entry.entityUuid()) == null) {
                        wildData.removeEntity(entry.entityUuid());
                        continue;
                    }
                }

                String dimName = formatDimName(entry.dimId());
                String modelName = (c != null && !c.modelDisplayName().isBlank()) ? c.modelDisplayName() : "未知身体";
                String ownerName = (c != null && !c.getEffectiveOverheadName().isBlank()) ? c.getEffectiveOverheadName() : "无署名";
                String suffix = "I".equals(entry.kind()) ? "·掉落物" : "";
                BlockPos p = entry.pos();
                keys.add(entry.kind() + "|" + entry.dimId() + "|" + entry.entityUuid());
                labels.add(String.format("§e[%s] §f%s §7(%s%s) §b%d,%d,%d",
                        dimName, modelName, ownerName, suffix,
                        p.getX(), p.getY(), p.getZ()));
            }

            if (keys.isEmpty()) {
                sp.displayClientMessage(Component.literal("§7当前野外未发现任何遗落在外的身体"), true);
            } else {
                PacketDistributor.sendToPlayer(sp, new OpenUniversalTeleporterPayload(hand == InteractionHand.MAIN_HAND, keys, labels));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ysmbody.universal_body_finder_hint").withStyle(ChatFormatting.GOLD));
    }
}
