package com.example.ysmbody.logic;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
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

import java.util.Iterator;

@EventBusSubscriber(modid = YsmBodyMod.MODID)
public class ToyMerchantTrades {
    public static final int MYSTERY_JUICE_PRICE = 10;
    public static final int BLANK_MODULE_MIN_PRICE = 20;
    public static final int BLANK_MODULE_MAX_PRICE = 25;
    public static final int HOLLOW_EGG_BASE_MIN_PRICE = 35;
    public static final int HOLLOW_EGG_BASE_MAX_PRICE = 45;
    public static final int MAX_POTION_OFFERS_PER_VILLAGER = 2;

    private static final Item[] WOOL_BY_COLOR = {
            Items.WHITE_WOOL, Items.ORANGE_WOOL, Items.MAGENTA_WOOL, Items.LIGHT_BLUE_WOOL,
            Items.YELLOW_WOOL, Items.LIME_WOOL, Items.PINK_WOOL, Items.GRAY_WOOL,
            Items.LIGHT_GRAY_WOOL, Items.CYAN_WOOL, Items.PURPLE_WOOL, Items.BLUE_WOOL,
            Items.BROWN_WOOL, Items.GREEN_WOOL, Items.RED_WOOL, Items.BLACK_WOOL
    };

    private static final Item[] TERRACOTTA_BY_COLOR = {
            Items.WHITE_TERRACOTTA, Items.ORANGE_TERRACOTTA, Items.MAGENTA_TERRACOTTA, Items.LIGHT_BLUE_TERRACOTTA,
            Items.YELLOW_TERRACOTTA, Items.LIME_TERRACOTTA, Items.PINK_TERRACOTTA, Items.GRAY_TERRACOTTA,
            Items.LIGHT_GRAY_TERRACOTTA, Items.CYAN_TERRACOTTA, Items.PURPLE_TERRACOTTA, Items.BLUE_TERRACOTTA,
            Items.BROWN_TERRACOTTA, Items.GREEN_TERRACOTTA, Items.RED_TERRACOTTA, Items.BLACK_TERRACOTTA
    };

    private static int rollPrice(RandomSource random, int min, int max) {
        return min + random.nextInt(Math.max(1, max - min + 1));
    }

    private static int getOrAssignMerchantColor(Villager villager) {
        int stored = villager.getPersistentData().getInt("YsmToyMerchantColor");
        if (stored >= 1 && stored <= 16) {
            return stored - 1;
        }
        int picked = villager.getRandom().nextInt(16);
        villager.getPersistentData().putInt("YsmToyMerchantColor", picked + 1);
        return picked;
    }

    private static boolean isAnyWool(Item item) {
        for (Item w : WOOL_BY_COLOR) {
            if (w == item) return true;
        }
        return false;
    }

    private static boolean isAnyTerracotta(Item item) {
        for (Item t : TERRACOTTA_BY_COLOR) {
            if (t == item) return true;
        }
        return false;
    }

    private static int countPotionOffers(MerchantOffers offers) {
        int count = 0;
        for (MerchantOffer o : offers) {
            if (o.getResult().is(Items.POTION)) count++;
        }
        return count;
    }

    private static boolean hasWoolOffer(MerchantOffers offers) {
        for (MerchantOffer o : offers) {
            if (isAnyWool(o.getResult().getItem())) return true;
        }
        return false;
    }

    private static boolean hasTerracottaOffer(MerchantOffers offers) {
        for (MerchantOffer o : offers) {
            if (isAnyTerracotta(o.getResult().getItem())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != YsmBodyMod.TOY_MERCHANT_PROFESSION.get()) return;

        var trades = event.getTrades();

        // ==================== Lv.1 新手 ====================
        // 收购（矿物收购价格压低：红石24->1、紫水晶碎片16->1、金锭8->1；史莱姆球10->1；普通淫水1->3）
        trades.get(1).add(buyOffer(new ItemCost(Items.REDSTONE, 24), 1, 16, 2));
        trades.get(1).add(buyOffer(new ItemCost(Items.AMETHYST_SHARD, 16), 1, 16, 2));
        trades.get(1).add(buyOffer(new ItemCost(Items.GOLD_INGOT, 8), 1, 12, 2));
        trades.get(1).add(buyOffer(new ItemCost(Items.SLIME_BALL, 10), 1, 12, 2));
        trades.get(1).add(buyOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), 3, 12, 3));
        // 基础原料与装饰方块（每个玩具商仅固定一种颜色的羊毛与陶瓦）
        trades.get(1).add(sellOffer(1, new ItemStack(Items.PINK_DYE, 4), 16, 1));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.CACTUS, 4), 16, 1));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.REDSTONE, 4), 16, 1));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.AMETHYST_SHARD, 4), 16, 2));
        trades.get(1).add(sellOffer(2, new ItemStack(Items.SLIME_BALL, 3), 16, 2));
        trades.get(1).add(woolSellOffer(1, 4, 16, 1));
        trades.get(1).add(terracottaSellOffer(1, 4, 16, 1));
        // 基础玩具与入门符文
        trades.get(1).add(sellOffer(4, new ItemStack(YsmBodyMod.APHRODISIAC_CHARM_1.get()), 10, 2));
        trades.get(1).add(sellOffer(5, new ItemStack(YsmBodyMod.NIPPLE_BELL_CLAMPS.get()), 10, 2));
        trades.get(1).add(sellOffer(6, new ItemStack(YsmBodyMod.VIBRATOR_EGG.get()), 10, 2));
        trades.get(1).add(sellOffer(7, new ItemStack(YsmBodyMod.DILDO.get()), 10, 3));
        trades.get(1).add(sellOffer(7, new ItemStack(YsmBodyMod.DISPEL_CHARM.get()), 10, 2));
        trades.get(1).add(sellOffer(8, new ItemStack(YsmBodyMod.REMOTE_CONTROLLER.get()), 8, 3));
        trades.get(1).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 3));

        // ==================== Lv.2 学徒 ====================
        // 收购（普通淫水、混合淫水高价收购、史莱姆球、紫水晶碎片、金锭）
        trades.get(2).add(buyOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), 3, 12, 5));
        trades.get(2).add(buyOffer(createMixedJuiceCost(), 7, 12, 8));
        trades.get(2).add(buyOffer(new ItemCost(Items.SLIME_BALL, 10), 1, 12, 5));
        trades.get(2).add(buyOffer(new ItemCost(Items.AMETHYST_SHARD, 16), 1, 12, 5));
        trades.get(2).add(buyOffer(new ItemCost(Items.GOLD_INGOT, 8), 1, 12, 5));
        // 进阶玩具 / 贞操带 / 药水（受单村民药水上限控制）/ 同色羊毛陶瓦 / 不明淫水
        trades.get(2).add(woolSellOffer(1, 4, 16, 3));
        trades.get(2).add(terracottaSellOffer(1, 4, 16, 3));
        trades.get(2).add(sellOffer(2, new ItemStack(Items.AMETHYST_SHARD, 4), 16, 4));
        trades.get(2).add(sellOffer(2, new ItemStack(Items.SLIME_BALL, 3), 16, 4));
        trades.get(2).add(sellOffer(8, new ItemStack(YsmBodyMod.CHASTITY_KEY.get()), 8, 5));
        trades.get(2).add(potionSellOffer(8, PotionContents.createItemStack(Items.POTION, Potions.HEALING), 12, 5));
        trades.get(2).add(potionSellOffer(9, PotionContents.createItemStack(Items.POTION, Potions.HARMING), 12, 5));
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
        // 哭泣黑曜石 / 进阶符文 / 恢复药水 / 较高概率刷出空体怪空白升级模组 (20-25绿宝石)
        trades.get(3).add(sellOffer(4, new ItemStack(Items.CRYING_OBSIDIAN, 2), 12, 8));
        trades.get(3).add(sellOffer(12, new ItemStack(YsmBodyMod.APHRODISIAC_CHARM_2.get()), 6, 10));
        trades.get(3).add(sellOffer(12, new ItemStack(YsmBodyMod.FORCED_APHRODISIAC_CHARM_1.get()), 6, 10));
        trades.get(3).add(potionSellOffer(12, PotionContents.createItemStack(Items.POTION, Potions.REGENERATION), 10, 10));
        trades.get(3).add(sellOffer(26, new ItemStack(YsmBodyMod.CLIMAX_CLARITY_CHARM.get()), 6, 14));
        trades.get(3).add(sellOffer(20, new ItemStack(YsmBodyMod.FORCED_APHRODISIAC_CHARM_2.get()), 6, 15));
        trades.get(3).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 15));
        trades.get(3).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 15));
        trades.get(3).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 10));

        // ==================== Lv.4 专家 ====================
        // 收购（钻石2->1 矿物压价、不限标签圣水、混合淫水）
        trades.get(4).add(buyOffer(new ItemCost(Items.DIAMOND, 2), 1, 12, 15));
        trades.get(4).add(buyOffer(new ItemCost(YsmBodyMod.CUSTOM_HOLY_WATER.get(), 1), 6, 12, 15));
        trades.get(4).add(buyOffer(createMixedJuiceCost(), 7, 12, 15));
        // 哭泣黑曜石 / 强效药水（受单村民药水上限控制）/ 较高权重空体怪空白升级模组 (20-25绿宝石)
        trades.get(4).add(sellOffer(4, new ItemStack(Items.CRYING_OBSIDIAN, 2), 12, 12));
        trades.get(4).add(potionSellOffer(14, PotionContents.createItemStack(Items.POTION, Potions.STRONG_HEALING), 10, 14));
        trades.get(4).add(potionSellOffer(15, PotionContents.createItemStack(Items.POTION, Potions.STRONG_HARMING), 10, 14));
        trades.get(4).add(potionSellOffer(18, PotionContents.createItemStack(Items.POTION, Potions.STRONG_REGENERATION), 8, 16));
        trades.get(4).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 20));
        trades.get(4).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 20));
        trades.get(4).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 14));

        // ==================== Lv.5 大师 (最高等级) ====================
        // 空体怪蛋基础：仅限最高等级生成，定价 35-45 绿宝石
        trades.get(5).add(sellOfferRange(HOLLOW_EGG_BASE_MIN_PRICE, HOLLOW_EGG_BASE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_BODY_EGG_BASE.get()), 4, 30));
        // 淫乱清醒符（需下界之星+3钻+2绿宝石块+高潮清醒符，定价 64 绿宝石）
        trades.get(5).add(sellOffer(64, new ItemStack(YsmBodyMod.LEWDNESS_CLARITY_CHARM.get()), 2, 30));
        trades.get(5).add(sellOfferRange(BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE,
                new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 25));
        trades.get(5).add(sellOffer(MYSTERY_JUICE_PRICE, new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 20));
        trades.get(5).add(buyOffer(new ItemCost(Items.DIAMOND, 2), 1, 12, 20));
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

    private static VillagerTrades.ItemListing potionSellOffer(int emeraldCost, ItemStack potionResult, int maxUses, int xp) {
        return (trader, random) -> {
            if (trader instanceof Villager v && countPotionOffers(v.getOffers()) >= MAX_POTION_OFFERS_PER_VILLAGER) {
                return null;
            }
            return new MerchantOffer(
                    new ItemCost(Items.EMERALD, emeraldCost),
                    potionResult.copy(),
                    maxUses,
                    xp,
                    0.05F
            );
        };
    }

    private static VillagerTrades.ItemListing woolSellOffer(int emeraldCost, int count, int maxUses, int xp) {
        return (trader, random) -> {
            int colorIdx;
            if (trader instanceof Villager v) {
                if (hasWoolOffer(v.getOffers())) return null;
                colorIdx = getOrAssignMerchantColor(v);
            } else {
                colorIdx = random.nextInt(WOOL_BY_COLOR.length);
            }
            return new MerchantOffer(
                    new ItemCost(Items.EMERALD, emeraldCost),
                    new ItemStack(WOOL_BY_COLOR[colorIdx], count),
                    maxUses,
                    xp,
                    0.05F
            );
        };
    }

    private static VillagerTrades.ItemListing terracottaSellOffer(int emeraldCost, int count, int maxUses, int xp) {
        return (trader, random) -> {
            int colorIdx;
            if (trader instanceof Villager v) {
                if (hasTerracottaOffer(v.getOffers())) return null;
                colorIdx = getOrAssignMerchantColor(v);
            } else {
                colorIdx = random.nextInt(TERRACOTTA_BY_COLOR.length);
            }
            return new MerchantOffer(
                    new ItemCost(Items.EMERALD, emeraldCost),
                    new ItemStack(TERRACOTTA_BY_COLOR[colorIdx], count),
                    maxUses,
                    xp,
                    0.05F
            );
        };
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

    private static boolean hasBuyOfferForItem(MerchantOffers offers, Item item, boolean requireMixed) {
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

    private static boolean hasSellOfferForItem(MerchantOffers offers, Item item) {
        for (MerchantOffer o : offers) {
            if (o.getResult().is(item)) return true;
        }
        return false;
    }

    /**
     * 强制保障玩具商交易规则：
     * 1. 必然拥有收购选项；
     * 2. 同一个玩具商不会同时贩卖超过 2 种药水（绝不会出现 3 种以上药水）；
     * 3. 同一个玩具商只会贩卖一种颜色的羊毛与陶瓦；
     * 4. 较容易在 Lv.3~4 出现空体怪空白升级模组；
     * 5. 空体怪蛋基础仅限 Lv.5 最高等级生成且定价 35-45 绿宝石。
     */
    public static void ensureGuaranteedOffers(Villager villager) {
        if (villager == null || villager.isBaby() || villager.level().isClientSide) return;
        if (villager.getVillagerData().getProfession() != YsmBodyMod.TOY_MERCHANT_PROFESSION.get()) return;

        MerchantOffers offers = villager.getOffers();
        int curLv = Math.max(1, Math.min(5, villager.getVillagerData().getLevel()));
        int colorIdx = getOrAssignMerchantColor(villager);
        int ensuredLv = villager.getPersistentData().getInt("YsmToyMerchantEnsuredLv");
        RandomSource rand = villager.getRandom();

        // 1. 清理超限的药水与重复/异色羊毛陶瓦，确保始终满足规则
        int keptPotions = 0;
        boolean keptWool = false;
        boolean keptTerracotta = false;
        Iterator<MerchantOffer> it = offers.iterator();
        while (it.hasNext()) {
            MerchantOffer o = it.next();
            Item resItem = o.getResult().getItem();
            if (resItem == Items.POTION) {
                if (keptPotions >= MAX_POTION_OFFERS_PER_VILLAGER) {
                    it.remove();
                    continue;
                }
                keptPotions++;
            } else if (isAnyWool(resItem)) {
                if (keptWool || resItem != WOOL_BY_COLOR[colorIdx]) {
                    it.remove();
                    continue;
                }
                keptWool = true;
            } else if (isAnyTerracotta(resItem)) {
                if (keptTerracotta || resItem != TERRACOTTA_BY_COLOR[colorIdx]) {
                    it.remove();
                    continue;
                }
                keptTerracotta = true;
            } else if (resItem == YsmBodyMod.HOLLOW_BODY_EGG_BASE.get() && curLv < 5) {
                it.remove();
            }
        }

        // 2. 按等级补齐保底商品
        if (ensuredLv < curLv) {
            for (int lv = ensuredLv + 1; lv <= curLv; lv++) {
                switch (lv) {
                    case 1 -> {
                        boolean hasAnyBuy = offers.stream().anyMatch(o -> o.getResult().is(Items.EMERALD));
                        if (!hasAnyBuy) {
                            int pick = rand.nextInt(5);
                            if (pick == 0) {
                                offers.add(new MerchantOffer(new ItemCost(Items.REDSTONE, 24), new ItemStack(Items.EMERALD, 1), 16, 2, 0.05F));
                            } else if (pick == 1) {
                                offers.add(new MerchantOffer(new ItemCost(Items.AMETHYST_SHARD, 16), new ItemStack(Items.EMERALD, 1), 16, 2, 0.05F));
                            } else if (pick == 2) {
                                offers.add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 8), new ItemStack(Items.EMERALD, 1), 12, 2, 0.05F));
                            } else if (pick == 3) {
                                offers.add(new MerchantOffer(new ItemCost(Items.SLIME_BALL, 10), new ItemStack(Items.EMERALD, 1), 12, 2, 0.05F));
                            } else {
                                offers.add(new MerchantOffer(new ItemCost(YsmBodyMod.LOVE_JUICE_BOTTLE.get(), 1), new ItemStack(Items.EMERALD, 3), 12, 3, 0.05F));
                            }
                        }
                        if (!hasSellOfferForItem(offers, YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get())) {
                            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, MYSTERY_JUICE_PRICE), new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get()), 12, 3, 0.05F));
                        }
                        if (!hasWoolOffer(offers)) {
                            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(WOOL_BY_COLOR[colorIdx], 4), 16, 1, 0.05F));
                        }
                    }
                    case 2 -> {
                        if (!hasBuyOfferForItem(offers, YsmBodyMod.LOVE_JUICE_BOTTLE.get(), true)) {
                            offers.add(new MerchantOffer(createMixedJuiceCost(), new ItemStack(Items.EMERALD, 7), 12, 8, 0.05F));
                        }
                        if (!hasTerracottaOffer(offers)) {
                            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(TERRACOTTA_BY_COLOR[colorIdx], 4), 16, 3, 0.05F));
                        }
                    }
                    case 3 -> {
                        if (!hasBuyOfferForItem(offers, YsmBodyMod.CUSTOM_HOLY_WATER.get(), false)) {
                            offers.add(new MerchantOffer(new ItemCost(YsmBodyMod.CUSTOM_HOLY_WATER.get(), 1), new ItemStack(Items.EMERALD, 6), 12, 12, 0.05F));
                        }
                        if (!hasSellOfferForItem(offers, YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get())) {
                            offers.add(new MerchantOffer(
                                    new ItemCost(Items.EMERALD, rollPrice(rand, BLANK_MODULE_MIN_PRICE, BLANK_MODULE_MAX_PRICE)),
                                    new ItemStack(YsmBodyMod.HOLLOW_UPGRADE_BLANK_MODULE.get()), 6, 15, 0.05F));
                        }
                    }
                    case 4 -> {
                        if (!hasBuyOfferForItem(offers, Items.DIAMOND, false)) {
                            offers.add(new MerchantOffer(new ItemCost(Items.DIAMOND, 2), new ItemStack(Items.EMERALD, 1), 12, 15, 0.05F));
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
