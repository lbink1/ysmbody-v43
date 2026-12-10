package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.BodyEntity;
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
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BodyLocatorItem extends Item {
    public BodyLocatorItem(Properties properties) {
        super(properties);
    }

    private static String formatDimName(ResourceKey<Level> dim) {
        if (dim == Level.OVERWORLD) return "主世界";
        if (dim == Level.NETHER) return "下界";
        if (dim == Level.END) return "末地";
        return dim.location().toString();
    }

    private static boolean belongsToPlayer(BodyContents c, String playerName) {
        if (c == null || c.hollowBody()) return false;
        return playerName.equalsIgnoreCase(c.buyerName());
    }

    private static void preloadNearbyChunks(ServerLevel level, BlockPos center, Set<Long> visitedChunks) {
        if (level == null || center == null) return;
        int baseCx = center.getX() >> 4;
        int baseCz = center.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = baseCx + dx;
                int cz = baseCz + dz;
                long key = (((long) cx) << 32) ^ (cz & 0xffffffffL);
                if (visitedChunks.add(key)) {
                    level.getChunkSource().getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                }
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MinecraftServer server = sp.server;
            String myName = sp.getGameProfile().getName();
            List<String> entries = new ArrayList<>();

            // Preload 3x3 chunks around player's last recorded body/safe coordinates so lost bodies on the ground can be found
            Set<Long> visitedChunks = new HashSet<>();
            String lastDimStr = sp.getPersistentData().getString("YsmLastBodyDim");
            if (lastDimStr != null && !lastDimStr.isBlank() && sp.getPersistentData().contains("YsmLastBodyPos")) {
                ResourceLocation dimLoc = ResourceLocation.tryParse(lastDimStr);
                if (dimLoc != null) {
                    ServerLevel targetLvl = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
                    if (targetLvl != null) {
                        preloadNearbyChunks(targetLvl, BlockPos.of(sp.getPersistentData().getLong("YsmLastBodyPos")), visitedChunks);
                    }
                }
            }
            PlayerBodyAttachment selfAtt = sp.getData(YsmBodyMod.PLAYER_BODY);
            if (!selfAtt.getLastSafePos().equals(BlockPos.ZERO)) {
                ResourceLocation safeDimLoc = ResourceLocation.tryParse(selfAtt.getLastSafeDim());
                if (safeDimLoc != null) {
                    ServerLevel safeLvl = server.getLevel(ResourceKey.create(Registries.DIMENSION, safeDimLoc));
                    if (safeLvl != null) {
                        preloadNearbyChunks(safeLvl, selfAtt.getLastSafePos(), visitedChunks);
                    }
                }
            }

            // 仅搜寻在地上被丢失的身体（BodyEntity 与 BODY_SHELL 掉落物），不搜寻洗脑舱、展示柜、盔甲架或穿戴中的身体
            for (ServerLevel srvLevel : server.getAllLevels()) {
                String dimName = formatDimName(srvLevel.dimension());
                for (Entity entity : srvLevel.getAllEntities()) {
                    if (entity instanceof BodyEntity bodyEnt && bodyEnt.isAlive()) {
                        ItemStack bs = bodyEnt.getBodyStack();
                        BodyContents c = bs.get(YsmBodyMod.BODY_CONTENTS.get());
                        boolean owned = sp.getUUID().equals(bodyEnt.getOwnerUUID()) || belongsToPlayer(c, myName);
                        if (owned && c != null && !c.hollowBody()) {
                            entries.add(String.format("§e[%s] §f%s §7(地上) §bX:%d Y:%d Z:%d",
                                    dimName, c.modelDisplayName(),
                                    bodyEnt.blockPosition().getX(), bodyEnt.blockPosition().getY(), bodyEnt.blockPosition().getZ()));
                        }
                    } else if (entity instanceof ItemEntity itemEnt && itemEnt.isAlive()) {
                        ItemStack is = itemEnt.getItem();
                        if (is.is(YsmBodyMod.BODY_SHELL.get())) {
                            BodyContents c = is.get(YsmBodyMod.BODY_CONTENTS.get());
                            if (belongsToPlayer(c, myName)) {
                                entries.add(String.format("§e[%s] §f%s §7(掉落物) §bX:%d Y:%d Z:%d",
                                        dimName, c.modelDisplayName(),
                                        itemEnt.blockPosition().getX(), itemEnt.blockPosition().getY(), itemEnt.blockPosition().getZ()));
                            }
                        }
                    }
                }
            }

            sp.level().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.3F);
            if (entries.isEmpty()) {
                sp.sendSystemMessage(Component.literal("§7[身体搜寻器] 未找到在地上丢失的属于你的身体。"));
            } else {
                sp.sendSystemMessage(Component.literal("§b§l=== [身体搜寻器] 共找到 " + entries.size() + " 具地上丢失的身体 ==="));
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
        tooltip.add(Component.literal("右键查看自己在地上丢失的身体坐标（不含舱内/展示柜/盔甲架）").withStyle(ChatFormatting.AQUA));
    }
}
