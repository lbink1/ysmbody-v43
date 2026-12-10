package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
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
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    private static void preloadRecordedPositionsForLevel(MinecraftServer server, ServerLevel srvLevel) {
        if (server == null || srvLevel == null) return;
        String dimId = srvLevel.dimension().location().toString();
        Set<Long> visited = new HashSet<>();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            String recDim = online.getPersistentData().getString("YsmLastBodyDim");
            if (dimId.equals(recDim) && online.getPersistentData().contains("YsmLastBodyPos")) {
                BodyLogicHandler.preloadChunksAround(srvLevel, BlockPos.of(online.getPersistentData().getLong("YsmLastBodyPos")), 1);
            }
            PlayerBodyAttachment att = online.getData(YsmBodyMod.PLAYER_BODY);
            if (dimId.equals(att.getLastSafeDim()) && !att.getLastSafePos().equals(BlockPos.ZERO)) {
                BlockPos sp = att.getLastSafePos();
                long cKey = (((long) (sp.getX() >> 4)) << 32) ^ ((sp.getZ() >> 4) & 0xffffffffL);
                if (visited.add(cKey)) {
                    BodyLogicHandler.preloadChunksAround(srvLevel, sp, 1);
                }
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MinecraftServer server = sp.server;
            List<String> keys = new ArrayList<>();
            List<String> labels = new ArrayList<>();

            // 发现全服所有遗落在外的身体（BodyEntity 与 BODY_SHELL 掉落物），排除空体怪、展示柜、盔甲架、洗脑舱和穿戴中的身体
            for (ServerLevel srvLevel : server.getAllLevels()) {
                preloadRecordedPositionsForLevel(server, srvLevel);
                String dimId = srvLevel.dimension().location().toString();
                String dimName = formatDimName(srvLevel.dimension());
                for (Entity entity : srvLevel.getAllEntities()) {
                    if (entity instanceof BodyEntity bodyEnt && bodyEnt.isAlive()) {
                        BodyContents c = bodyEnt.getBodyStack().get(YsmBodyMod.BODY_CONTENTS.get());
                        if (c != null && c.hollowBody()) continue;
                        String modelName = (c != null && !c.modelDisplayName().isBlank()) ? c.modelDisplayName() : "未知身体";
                        String ownerName = (c != null && !c.getEffectiveOverheadName().isBlank()) ? c.getEffectiveOverheadName() : "无署名";
                        keys.add("E|" + dimId + "|" + bodyEnt.getUUID());
                        labels.add(String.format("§e[%s] §f%s §7(%s) §b%d,%d,%d",
                                dimName, modelName, ownerName,
                                bodyEnt.blockPosition().getX(), bodyEnt.blockPosition().getY(), bodyEnt.blockPosition().getZ()));
                    } else if (entity instanceof ItemEntity itemEnt && itemEnt.isAlive()) {
                        ItemStack is = itemEnt.getItem();
                        if (is.is(YsmBodyMod.BODY_SHELL.get())) {
                            BodyContents c = is.get(YsmBodyMod.BODY_CONTENTS.get());
                            if (c != null && c.hollowBody()) continue;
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
