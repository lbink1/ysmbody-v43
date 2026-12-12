package com.example.ysmbody.logic;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

@EventBusSubscriber(modid = YsmBodyMod.MODID)
public class ToyMerchantTrades {
    public static final int MYSTERY_JUICE_PRICE = 10;
    public static final int BLANK_MODULE_MIN_PRICE = 20;
    public static final int BLANK_MODULE_MAX_PRICE = 25;
    public static final int HOLLOW_EGG_BASE_MIN_PRICE = 35;
    public static final int HOLLOW_EGG_BASE_MAX_PRICE = 45;

    private static int rollPrice(RandomSource random, int min, int max) {
        return min + random.nextInt(Math.max(1, max - min + 1));
    }

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != YsmBodyMod.TOY_MERCHANT_PROFESSION.get()) return;

        var trades = event.getTrades();

        // ==================== Lv.1 新手 ====================
        // 收购（红石、金锭、普通淫水）
        trades.get(1).add(buyOffer(new ItemCost(Items.REDSTONE, 12), 1, 16, 2));
        trades.get(1).add(buyOffer(new ItemCost(Items.GOLD_INGOT, 3), 1, 12, 2));
        trades.get(1).add(buyOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), 3, 12, 3));
        // 基础原料（价格按获取难度制定）
        trades.get(1).add(sellOffer(1, new ItemStack(Items.PINK_DYE, 4), 16, 1));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.CACTUS, 4), 16, 1));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.REDSTONE, 4), 16, 1));
        // 基础玩具与入门符文（按合成成本定价）
        trades.get(1).add(sellOffer(4, new ItemStack(YsmBodyMod.APHRODISIAC_CHARM_1.get()), 10, 2));
        trades.get(1).add(sellOffer(5, new ItemStack(YsmBodyMod.NIPPLE_BELL_CLAMPS.get()), 10, 2));
        trades.get(1).add(sellOffer(6, new ItemStack(YsmBodyMod.VIBRATOR_EGG.get()), 10, 2));
        trades.get(1).add(sellOffer(7, new ItemStack(YsmBodyMod.DILDO.get()), 10, 3));
        trades.get(1).add(sellOffer(7, new ItemStack(YsmBodyMod.DISPEL_CHARM.get()), 10, 2));
        trades.get(1).add(sellOffer(8, new ItemStack(YsmBodyMod.REMOTE_CONTROLLER.get()), 8, 3));
        trades.get(1).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 3));

        // ==================== Lv.2 学徒 ====================
        // 收购（普通淫水、混合淫水高价收购、金锭）
        trades.get(2).add(buyOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), 3, 12, 5));
        trades.get(2).add(buyOffer(createMixedJuiceCost(), 7, 12, 8));
        trades.get(2).add(buyOffer(new ItemCost(Items.GOLD_INGOT, 3), 1, 12, 5));
        // 进阶玩具 / 贞操带 / 基础药水 / 不明淫水
        trades.get(2).add(sellOffer(8, new ItemStack(YsmBodyMod.CHASTITY_KEY.get()), 8, 5));
        trades.get(2).add(sellOffer(8, PotionContents.createItemStack(Items.POTION, Potions.HEALING), 12, 5));
        trades.get(2).add(sellOffer(9, PotionContents.createItemStack(Items.POTION, Potions.HARMING), 12, 5));
        trades.get(2).add(sellOffer(10, new ItemStack(YsmBodyMod.CHASTITY_LOCK.get()), 8, 6));
        trades.get(2).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 6));
        trades.get(2).add(sellOffer(12, new ItemStack(YsmBodyMod.FIXED_DILDO_ITEM.get()), 8, 6));
        trades.get(2).add(sellOffer(12, new ItemStack(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()), 8, 6));
        trades.get(2).add(sellOffer(12, new ItemStack(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get()), 8, 6));
        trades.get(2).add(sellOffer(14, new ItemStack(YsmBodyMod.VIBRATING_DILDO.get()), 8, 8));

        // ==================== Lv.3 老手 ====================
        // 收购（不限标签圣水、混合淫水、浓厚淫水）
        trades.get(3).add(buyOffer(new ItemCost(YsmBodyMod.CUSTOM_HOLY_WATER.get(), 1), 6, 12, 12));
        trades.get(3).add(buyOffer(new ItemCost(YsmBodyMod.HOLY_WATER.get(), 1), 5, 12, 10));
        trades.get(3).add(buyOffer(createMixedJuiceCost(), 7, 12, 12));
        trades.get(3).add(buyOffer(new ItemCost(YsmBodyMod.THICK_LOVE_JUICE_BOTTLE.get(), 1), 6, 12, 12));
        // 进阶符文 / 恢复药水 / 不明淫水
        trades.get(3).add(sellOffer(12, new ItemStack(YsmBodyMod.APHRODISIAC_CHARM_2.get()), 6, 10));
        trades.get(3).add(sellOffer(12, new ItemStack(YsmBodyMod.FORCED_APHRODISIAC_CHARM_1.get()), 6, 10));
        trades.get(3).add(sellOffer(12, PotionContents.createItemStack(Items.POTION, Potions.REGENERATION), 10, 10));
        trades.get(3).add(sellOffer(18, new ItemStack(YsmBodyMod.CLIMAX_CLARITY_CHARM.get()), 6, 12));
        trades.get(3).add(sellOffer(20, new ItemStack(YsmBodyMod.FORCED_APHRODISIAC_CHARM_2.get()), 6, 15));
        trades.get(3).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 10));

        // ==================== Lv.4 专家 ====================
        // 收购（钻石、不限标签圣水、混合淫水）
        trades.get(4).add(buyOffer(new ItemCost(Items.DIAMOND, 1), 3, 12, 15));
        trades.get(4).add(buyOffer(new ItemCost(YsmBodyMod.CUSTOM_HOLY_WATER.get(), 1), 6, 12, 15));
        trades.get(4).add(buyOffer(createMixedJuiceCost(), 7, 12, 15));
        // 强效药水 / 空体怪升级空白模组 (20-25绿宝石) / 不明淫水
        trades.get(4).add(sellOffer(14, PotionContents.createItemStack(Items.POTION, Potions.STRONG_HEALING), 10, 14));
        trades.get(4).add(sellOffer(15, PotionContents.createItemStack(Items.POTION, Potions.STRONG_HARMING), 10, 14));
        trades.get(4).add(sellOffer(18, PotionContents.createItemStack(Items.POTION, Potions.STRONG_REGENERATION), 8, 16));
        trades.get(4).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 20));
        trades.get(4).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 14));

        // ==================== Lv.5 大师 (最高等级) ====================
        // 空体怪蛋基础：仅限最高等级生成，定价 35-45 绿宝石
        trades.get(5).add(sellOfferRange(HOLLOW_EGG_BASE_MIN_PRICE, HOLLOW_EGG_BASE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_BODY_EGG_BASE.get()), 4, 30));
        // 淫乱清醒符（需圣水+3钻+2绿宝石块+高潮清醒符，定价 42 绿宝石）
        trades.get(5).add(sellOffer(42, new ItemStack(YsmBodyMod.LEWDNESS_CLARITY_CHARM.get()), 2, 30));
        trades.get(5).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 25));
        trades.get(5).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 20));
        trades.get(5).add(buyOffer(new ItemCost(Items.DIAMOND, 1), 3, 12, 20));
    }

    public static ItemCost createMixedJuiceCost() {
        return new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1)
                .withComponents(b -> b.expect(YsmBodyMod.MIXED_JUICE.get(), true));
    }

    private static VillagerTrades.ItemListing sellOffer(int emeraldCost, ItemStack result, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, emeraldCost),
                result.copy(),
                maxUses,
                xp,
                0.05F
        );
    }

    private static VillagerTrades.ItemListing sellOfferRange(int minCost, int maxCost, ItemStack result, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, rollPrice(random, minCost, maxCost)),
                result.copy(),
                maxUses,
                xp,
                0.05F
        );
    }

    private static VillagerTrades.ItemListing buyOffer(ItemCost itemToBuy, int emeraldPayout, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(
                itemToBuy,
                new ItemStack(Items.EMERALD, emeraldPayout),
                maxUses,
                xp,
                0.05F
        );
    }

    private static boolean hasBuyOfferForItem(MerchantOffers offers, net.minecraft.world.item.Item item, boolean requireMixed) {
        for (MerchantOffer o : offers) {
            if (!o.getResult().is(Items.EMERALD)) continue;
            ItemStack costStack = o.getCostA();
            if (!costStack.is(item)) continue;
            if (requireMixed) {
                if (Boolean.TRUE.equals(costStack.get(YsmBodyMod.MIXED_JUICE.get()))) return true;
            } else {
                if (!Boolean.TRUE.equals(costStack.get(YsmBodyMod.MIXED_JUICE.get()))) return true;
            }
        }
        return false;
    }

    private static boolean hasSellOfferForItem(MerchantOffers offers, net.minecraft.world.item.Item item) {
        for (MerchantOffer o : offers) {
            if (o.getResult().is(item)) return true;
        }
        return false;
    }

    /**
     * 确保每个玩具商村民必然拥有收购选项，并在升至最高等级 (Lv.5) 时必然出现空体怪蛋基础购买项（且绝不在 Lv.1~4 出现）。
     */
    public static void ensureGuaranteedOffers(Villager villager) {
        if (villager == null || villager.isBaby() || villager.level().isClientSide) return;
        if (villager.getVillagerData().getProfession() != YsmBodyMod.TOY_MERCHANT_PROFESSION.get()) return;

        MerchantOffers offers = villager.getOffers();
        int curLv = Math.max(1, Math.min(5, villager.getVillagerData().getLevel()));
        int ensuredLv = villager.getPersistentData().getInt("YsmToyMerchantEnsuredLv");
        RandomSource rand = villager.getRandom();

        if (ensuredLv < curLv) {
            for (int lv = ensuredLv + 1; lv <= curLv; lv++) {
                switch (lv) {
                    case 1 -> {
                        boolean hasAnyBuy = offers.stream().anyMatch(o -> o.getResult().is(Items.EMERALD));
                        if (!hasAnyBuy) {
                            int pick = rand.nextInt(3);
                            if (pick == 0) {
                                offers.add(new MerchantOffer(new ItemCost(Items.REDSTONE, 12), new ItemStack(Items.EMERALD, 1), 16, 2, 0.05F));
                            } else if (pick == 1) {
                                offers.add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 3), new ItemStack(Items.EMERALD, 1), 12, 2, 0.05F));
                            } else {
                                offers.add(new MerchantOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), new ItemStack(Items.EMERALD, 3), 12, 3, 0.05F));
                            }
                        }
                        if (!hasSellOfferForItem(offers, YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get())) {
                            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, MYSTERY_JUICE_PRICE), new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 3, 0.05F));
                        }
                    }
                    case 2 -> {
                        if (!hasBuyOfferForItem(offers, YsmBodyMod.LOVE_JUICE_BOTTLE.get(), true)) {
                            offers.add(new MerchantOffer(createMixedJuiceCost(), new ItemStack(Items.EMERALD, 7), 12, 8, 0.05F));
                        }
                    }
                    case 3 -> {
                        if (!hasBuyOfferForItem(offers, YsmBodyMod.CUSTOM_HOLY_WATER.get(), false)) {
                            offers.add(new MerchantOffer(new ItemCost(YsmBodyMod.CUSTOM_HOLY_WATER.get(), 1), new ItemStack(Items.EMERALD, 6), 12, 12, 0.05F));
                        }
                    }
                    case 4 -> {
                        if (!hasBuyOfferForItem(offers, Items.DIAMOND, false)) {
                            offers.add(new MerchantOffer(new ItemCost(Items.DIAMOND, 1), new ItemStack(Items.EMERALD, 3), 12, 15, 0.05F));
                        }
                        if (!hasSellOfferForItem(offers, YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get())) {
                            offers.add(new MerchantOffer(
                                    new ItemCost(Items.EMERALD, rollPrice(rand, BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE)),
                                    new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 20, 0.05F));
                        }
                    }
                    case 5 -> {
                        if (!hasSellOfferForItem(offers, YsmBodyMod.HOLLOW_BODY_EGG_BASE.get())) {
                            offers.add(new MerchantOffer(
                                    new ItemCost(Items.EMERALD, rollPrice(rand, HOLLOW_EGG_BASE_MIN_PRICE, HOLLOW_EGG_BASE_MAX_PRICE)),
                                    new ItemStack(YsmBodyMod.HOLLOW_BODY_EGG_BASE.get()), 4, 30, 0.05F));
                        }
                    }
                }
            }
            villager.getPersistentData().putInt("YsmToyMerchantEnsuredLv", curLv);
        }

        // 兜底保障：任何等级的玩具商都必然至少拥有 1 条收购选项
        if (offers.stream().noneMatch(o -> o.getResult().is(Items.EMERALD))) {
            offers.add(new MerchantOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), new ItemStack(Items.EMERALD, 3), 12, 3, 0.05F));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractToyMerchant(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) return;
        if (event.getTarget() instanceof Villager villager
                && villager.getVillagerData().getProfession() == YsmBodyMod.TOY_MERCHANT_PROFESSION.get()) {
            ensureGuaranteedOffers(villager);
        }
    }

    public static String formatModelDisplayName(String rawId) {
        if (rawId == null || rawId.isBlank()) return "未知角色";
        String cleaned = rawId.trim();
        int slash = Math.max(cleaned.lastIndexOf('/'), cleaned.lastIndexOf('\\'));
        if (slash >= 0) cleaned = cleaned.substring(slash + 1);
        int colon = cleaned.lastIndexOf(':');
        if (colon >= 0) cleaned = cleaned.substring(colon + 1);
        if (cleaned.endsWith(".ysm")) cleaned = cleaned.substring(0, cleaned.length() - 4);
        return cleaned.isBlank() ? rawId : cleaned;
    }
}
