package com.example.ysmbody;

import com.example.ysmbody.block.BodyPodBlock;
import com.example.ysmbody.block.BodyPodBlockEntity;
import com.example.ysmbody.block.LoveJuiceCollectorBlock;
import com.example.ysmbody.block.FixedDildoBlock;
import com.example.ysmbody.block.LoveJuiceCollectorBlockEntity;
import com.google.common.collect.ImmutableSet;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.ChastityLockData;
import com.example.ysmbody.data.BrainwashRemoteData;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.data.TotemBindingData;
import com.example.ysmbody.effect.BlockageEffect;
import com.example.ysmbody.effect.ClimaxEffect;
import com.example.ysmbody.effect.ExcretionEffect;
import com.example.ysmbody.effect.SoulBindingEffect;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.entity.ClimaxArcherEntity;
import com.example.ysmbody.entity.GoblinEntity;
import com.example.ysmbody.entity.HollowBodyEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import com.example.ysmbody.entity.PodSeatEntity;
import net.minecraft.world.entity.EquipmentSlot;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ChastityKeyItem;
import com.example.ysmbody.item.ChastityLockItem;
import com.example.ysmbody.item.ClarityCharmItem;
import com.example.ysmbody.item.SaintessPotionItem;
import com.example.ysmbody.item.BodyShellItem;
import com.example.ysmbody.item.BrainwashRemoteItem;
import com.example.ysmbody.item.DispelCharmItem;
import com.example.ysmbody.item.BodyLocatorItem;
import com.example.ysmbody.item.CabinetKeyItem;
import com.example.ysmbody.item.CustomHolyWaterItem;
import com.example.ysmbody.item.CleansingPotionItem;
import com.example.ysmbody.item.HollowGoblinSpawnEggItem;
import com.example.ysmbody.item.HolyWaterItem;
import com.example.ysmbody.item.LoveJuiceBottleItem;
import com.example.ysmbody.item.BodyBeaconTeleporterItem;
import com.example.ysmbody.item.UniversalBodyFinderItem;
import com.example.ysmbody.item.MysticTotemItem;
import com.example.ysmbody.item.RemoteControllerItem;
import com.example.ysmbody.item.RemoteVibratorEggItem;
import com.example.ysmbody.item.SoulSalvageItem;
import com.example.ysmbody.item.DildoItem;
import com.example.ysmbody.item.VibratingDildoItem;
import com.example.ysmbody.item.HollowBodyEggBaseItem;
import com.example.ysmbody.item.HollowUpgradeBlankModuleItem;
import com.example.ysmbody.item.MysteryLoveJuiceBottleItem;
import com.example.ysmbody.item.NippleBellClampsItem;
import com.example.ysmbody.item.ThickLoveJuiceBottleItem;
import com.example.ysmbody.item.VibratingNippleBellClampsItem;
import com.example.ysmbody.item.VibratorEggItem;
import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.item.LewdTotemItem;
import com.example.ysmbody.item.LewdnessTotemItem;
import com.example.ysmbody.item.WonderTotemItem;
import com.example.ysmbody.menu.BodyStatusMenu;
import com.example.ysmbody.menu.LoveJuiceCollectorMenu;
import com.example.ysmbody.network.NetworkHandler;
import com.example.ysmbody.recipe.BlackHoleTotemRecipe;
import com.example.ysmbody.recipe.CustomHolyWaterRecipe;
import com.example.ysmbody.recipe.LewdTotemRecipe;
import com.example.ysmbody.recipe.SaintessPotionRecipe;
import com.example.ysmbody.recipe.WonderTotemRecipe;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.Item;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.EnumMap;
import java.util.List;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(YsmBodyMod.MODID)
public class YsmBodyMod {
    public static final String MODID = "ysmbody";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, MODID);
    public static final DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> HEELS_STEP_SOUND =
            SOUND_EVENTS.register("heels_step", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "heels_step")));

    public static final DeferredHolder<SoundEvent, SoundEvent> NIPPLE_BELL_SOUND =
            SOUND_EVENTS.register("nipple_bell", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "nipple_bell")));

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_AMBIENT_SOUND =
            SOUND_EVENTS.register("hollow_ambient", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "hollow_ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LAUGH_SOUND =
            SOUND_EVENTS.register("goblin_laugh", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "goblin_laugh")));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BRAINWASH_ARMOR_MATERIAL = ARMOR_MATERIALS.register("brainwash",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 0);
                        map.put(ArmorItem.Type.LEGGINGS, 0);
                        map.put(ArmorItem.Type.CHESTPLATE, 0);
                        map.put(ArmorItem.Type.HELMET, 0);
                        map.put(ArmorItem.Type.BODY, 0);
                    }),
                    0,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.EMPTY,
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "brainwash"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BodyContents>> BODY_CONTENTS =
            DATA_COMPONENTS.registerComponentType("body_contents", builder -> builder
                    .persistent(BodyContents.CODEC)
                    .networkSynchronized(BodyContents.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TotemBindingData>> TOTEM_BINDING =
            DATA_COMPONENTS.registerComponentType("totem_binding", builder -> builder
                    .persistent(TotemBindingData.CODEC)
                    .networkSynchronized(TotemBindingData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RemoteEggData>> REMOTE_EGG_DATA =
            DATA_COMPONENTS.registerComponentType("remote_egg_data", builder -> builder
                    .persistent(RemoteEggData.CODEC)
                    .networkSynchronized(RemoteEggData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BrainwashRemoteData>> BRAINWASH_REMOTE_DATA =
            DATA_COMPONENTS.registerComponentType("brainwash_remote_data", builder -> builder
                    .persistent(BrainwashRemoteData.CODEC)
                    .networkSynchronized(BrainwashRemoteData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TOTEM_V2 =
            DATA_COMPONENTS.register("totem_v2", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static boolean isValidNewTotem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(TOTEM_V2.get()));
    }

    public static ItemStack createV2TotemStack(net.minecraft.world.level.ItemLike item) {
        ItemStack stack = new ItemStack(item);
        stack.set(TOTEM_V2.get(), true);
        return stack;
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BLACK_HOLE_TOTEM_MODE =
            DATA_COMPONENTS.registerComponentType("black_hole_totem_mode", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CABINET_KEY_ID =
            DATA_COMPONENTS.registerComponentType("cabinet_key_id", builder -> builder
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LOVE_JUICE_OWNER =
            DATA_COMPONENTS.registerComponentType("love_juice_owner", builder -> builder
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HOLY_WATER_UPGRADE =
            DATA_COMPONENTS.registerComponentType("holy_water_upgrade", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DILDO_CHANCE =
            DATA_COMPONENTS.registerComponentType("dildo_chance", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BELL_CHANCE =
            DATA_COMPONENTS.registerComponentType("bell_chance", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LOVE_JUICE_MODEL_ID =
            DATA_COMPONENTS.registerComponentType("love_juice_model_id", builder -> builder
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LOVE_JUICE_TEXTURE_ID =
            DATA_COMPONENTS.registerComponentType("love_juice_texture_id", builder -> builder
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HIGH_PURITY_JUICE =
            DATA_COMPONENTS.registerComponentType("high_purity_juice", builder -> builder
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> MIXED_JUICE =
            DATA_COMPONENTS.registerComponentType("mixed_juice", builder -> builder
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChastityLockData>> CHASTITY_LOCK_DATA =
            DATA_COMPONENTS.registerComponentType("chastity_lock_data", builder -> builder
                    .persistent(ChastityLockData.CODEC)
                    .networkSynchronized(ChastityLockData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CHASTITY_KEY_ID =
            DATA_COMPONENTS.registerComponentType("chastity_key_id", builder -> builder
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));

    public static final DeferredItem<BodyShellItem> BODY_SHELL =
            ITEMS.register("body_shell", () -> new BodyShellItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Hidden items (not added to any CreativeModeTab, no tooltips)
    public static final DeferredItem<MysticTotemItem> MYSTIC_TOTEM =
            ITEMS.register("mystic_totem", () -> new MysticTotemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<WonderTotemItem> WONDER_TOTEM =
            ITEMS.register("wonder_totem", () -> new WonderTotemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlackHoleTotemItem> BLACK_HOLE_TOTEM =
            ITEMS.register("black_hole_totem", () -> new BlackHoleTotemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<LewdTotemItem> LEWD_TOTEM =
            ITEMS.register("lewd_totem", () -> new LewdTotemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<LewdnessTotemItem> LEWDNESS_TOTEM =
            ITEMS.register("lewdness_totem", () -> new LewdnessTotemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<SoulSalvageItem> SOUL_SALVAGE =
            ITEMS.register("soul_salvage", () -> new SoulSalvageItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<VibratorEggItem> VIBRATOR_EGG =
            ITEMS.register("vibrator_egg", () -> new VibratorEggItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<RemoteVibratorEggItem> REMOTE_VIBRATOR_EGG =
            ITEMS.register("remote_vibrator_egg", () -> new RemoteVibratorEggItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<DildoItem> DILDO =
            ITEMS.register("dildo", () -> new DildoItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<VibratingDildoItem> VIBRATING_DILDO =
            ITEMS.register("vibrating_dildo", () -> new VibratingDildoItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<NippleBellClampsItem> NIPPLE_BELL_CLAMPS =
            ITEMS.register("nipple_bell_clamps", () -> new NippleBellClampsItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<VibratingNippleBellClampsItem> VIBRATING_NIPPLE_BELL_CLAMPS =
            ITEMS.register("vibrating_nipple_bell_clamps", () -> new VibratingNippleBellClampsItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<HollowBodyEggBaseItem> HOLLOW_BODY_EGG_BASE =
            ITEMS.register("hollow_body_egg_base", () -> new HollowBodyEggBaseItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<HollowUpgradeBlankModuleItem> HOLLOW_UPGRADE_BLANK_MODULE =
            ITEMS.register("hollow_upgrade_blank_module", () -> new HollowUpgradeBlankModuleItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredBlock<Block> FIXED_DILDO = BLOCKS.register("fixed_dildo",
            () -> new FixedDildoBlock(BlockBehaviour.Properties.of().strength(1.5f).noOcclusion()
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));

    public static final DeferredItem<BlockItem> FIXED_DILDO_ITEM =
            ITEMS.registerSimpleBlockItem("fixed_dildo", FIXED_DILDO);

    public static final DeferredHolder<PoiType, PoiType> TOY_MERCHANT_POI = POI_TYPES.register("toy_merchant_poi",
            () -> new PoiType(ImmutableSet.copyOf(FIXED_DILDO.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> TOY_MERCHANT_PROFESSION =
            VILLAGER_PROFESSIONS.register("toy_merchant", () -> new VillagerProfession(
                    "toy_merchant",
                    holder -> holder.is(TOY_MERCHANT_POI.getKey()),
                    holder -> holder.is(TOY_MERCHANT_POI.getKey()),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_CLERIC
            ));

    public static final DeferredItem<BrainwashRemoteItem> BRAINWASH_REMOTE =
            ITEMS.register("brainwash_remote", () -> new BrainwashRemoteItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<RemoteControllerItem> REMOTE_CONTROLLER =
            ITEMS.register("remote_controller", () -> new RemoteControllerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<AphrodisiacCharmItem> APHRODISIAC_CHARM_1 =
            ITEMS.register("aphrodisiac_charm_1", () -> new AphrodisiacCharmItem(1, false, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<AphrodisiacCharmItem> APHRODISIAC_CHARM_2 =
            ITEMS.register("aphrodisiac_charm_2", () -> new AphrodisiacCharmItem(2, false, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<AphrodisiacCharmItem> FORCED_APHRODISIAC_CHARM_1 =
            ITEMS.register("forced_aphrodisiac_charm_1", () -> new AphrodisiacCharmItem(1, true, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<AphrodisiacCharmItem> FORCED_APHRODISIAC_CHARM_2 =
            ITEMS.register("forced_aphrodisiac_charm_2", () -> new AphrodisiacCharmItem(2, true, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ClarityCharmItem> CLIMAX_CLARITY_CHARM =
            ITEMS.register("climax_clarity_charm", () -> new ClarityCharmItem(false, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ClarityCharmItem> LEWDNESS_CLARITY_CHARM =
            ITEMS.register("lewdness_clarity_charm", () -> new ClarityCharmItem(true, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<SaintessPotionItem> SAINTESS_POTION =
            ITEMS.register("saintess_potion", () -> new SaintessPotionItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<ChastityLockItem> CHASTITY_LOCK =
            ITEMS.register("chastity_lock", () -> new ChastityLockItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ChastityKeyItem> CHASTITY_KEY =
            ITEMS.register("chastity_key", () -> new ChastityKeyItem(new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<Block> BODY_CABINET = BLOCKS.register("body_cabinet",
            () -> new BodyPodBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion()
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false), BodyPodBlock.PodType.CABINET));

    public static final DeferredBlock<Block> BRAINWASH_POD = BLOCKS.register("brainwash_pod",
            () -> new BodyPodBlock(BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 7)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false), BodyPodBlock.PodType.BRAINWASH));

    public static final DeferredItem<BlockItem> BODY_CABINET_ITEM =
            ITEMS.registerSimpleBlockItem("body_cabinet", BODY_CABINET);

    public static final DeferredItem<BlockItem> BRAINWASH_POD_ITEM =
            ITEMS.registerSimpleBlockItem("brainwash_pod", BRAINWASH_POD);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BodyPodBlockEntity>> BODY_POD_BE =
            BLOCK_ENTITIES.register("body_pod", () -> BlockEntityType.Builder.of(
                    BodyPodBlockEntity::new, BODY_CABINET.get(), BRAINWASH_POD.get()).build(null));

    public static final DeferredBlock<Block> LOVE_JUICE_COLLECTOR = BLOCKS.register("love_juice_collector",
            () -> new LoveJuiceCollectorBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> LOVE_JUICE_COLLECTOR_ITEM =
            ITEMS.registerSimpleBlockItem("love_juice_collector", LOVE_JUICE_COLLECTOR);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LoveJuiceCollectorBlockEntity>> LOVE_JUICE_COLLECTOR_BE =
            BLOCK_ENTITIES.register("love_juice_collector", () -> BlockEntityType.Builder.of(
                    LoveJuiceCollectorBlockEntity::new, LOVE_JUICE_COLLECTOR.get()).build(null));

    public static final DeferredItem<ArmorItem> BRAINWASH_HELMET =
            ITEMS.register("brainwash_helmet", () -> new ArmorItem(BRAINWASH_ARMOR_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ArmorItem> BRAINWASH_CHESTPLATE =
            ITEMS.register("brainwash_chestplate", () -> new ArmorItem(BRAINWASH_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ArmorItem> BRAINWASH_LEGGINGS =
            ITEMS.register("brainwash_leggings", () -> new ArmorItem(BRAINWASH_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ArmorItem> BRAINWASH_BOOTS =
            ITEMS.register("brainwash_boots", () -> new ArmorItem(BRAINWASH_ARMOR_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<DispelCharmItem> DISPEL_CHARM =
            ITEMS.register("dispel_charm", () -> new DispelCharmItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<HolyWaterItem> HOLY_WATER =
            ITEMS.register("holy_water", () -> new HolyWaterItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<CleansingPotionItem> CLEANSING_POTION =
            ITEMS.register("cleansing_potion", () -> new CleansingPotionItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<LoveJuiceBottleItem> LOVE_JUICE_BOTTLE =
            ITEMS.register("love_juice_bottle", () -> new LoveJuiceBottleItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<ThickLoveJuiceBottleItem> THICK_LOVE_JUICE_BOTTLE =
            ITEMS.register("thick_love_juice_bottle", () -> new ThickLoveJuiceBottleItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<MysteryLoveJuiceBottleItem> MYSTERY_LOVE_JUICE_BOTTLE =
            ITEMS.register("mystery_love_juice_bottle", () -> new MysteryLoveJuiceBottleItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<CustomHolyWaterItem> CUSTOM_HOLY_WATER =
            ITEMS.register("custom_holy_water", () -> new CustomHolyWaterItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<BodyLocatorItem> BODY_LOCATOR =
            ITEMS.register("body_locator", () -> new BodyLocatorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<CabinetKeyItem> CABINET_KEY =
            ITEMS.register("cabinet_key", () -> new CabinetKeyItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<UniversalBodyFinderItem> UNIVERSAL_BODY_FINDER =
            ITEMS.register("universal_body_finder", () -> new UniversalBodyFinderItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<BodyBeaconTeleporterItem> BODY_BEACON_TELEPORTER =
            ITEMS.register("body_beacon_teleporter", () -> new BodyBeaconTeleporterItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final DeferredHolder<EntityType<?>, EntityType<BodyEntity>> BODY_ENTITY =
            ENTITIES.register("body_entity", () -> EntityType.Builder.<BodyEntity>of(BodyEntity::new, MobCategory.MISC)
                    .sized(1.4F, 0.55F)
                    .fireImmune()
                    .clientTrackingRange(24)
                    .build("body_entity"));

    public static final DeferredHolder<EntityType<?>, EntityType<HollowBodyEntity>> HOLLOW_BODY_ENTITY =
            ENTITIES.register("hollow_body", () -> EntityType.Builder.of(HollowBodyEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(24)
                    .build("hollow_body"));

    public static final DeferredHolder<EntityType<?>, EntityType<PodSeatEntity>> POD_SEAT_ENTITY =
            ENTITIES.register("pod_seat", () -> EntityType.Builder.<PodSeatEntity>of(PodSeatEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(16)
                    .build("pod_seat"));

    public static final DeferredHolder<EntityType<?>, EntityType<ClimaxArcherEntity>> CLIMAX_ARCHER_ENTITY =
            ENTITIES.register("climax_archer", () -> EntityType.Builder.of(ClimaxArcherEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .eyeHeight(1.74F)
                    .clientTrackingRange(8)
                    .build("climax_archer"));

    public static final DeferredHolder<EntityType<?>, EntityType<GoblinEntity>> GOBLIN_ENTITY =
            ENTITIES.register("goblin", () -> EntityType.Builder.of(GoblinEntity::new, MobCategory.MONSTER)
                    .sized(0.52F, 1.15F)
                    .clientTrackingRange(24)
                    .build("goblin"));

    public static final DeferredItem<DeferredSpawnEggItem> HOLLOW_BODY_SPAWN_EGG =
            ITEMS.register("hollow_body_spawn_egg", () -> new DeferredSpawnEggItem(HOLLOW_BODY_ENTITY, 0x2B1B3D, 0xE573B8, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CLIMAX_ARCHER_SPAWN_EGG =
            ITEMS.register("climax_archer_spawn_egg", () -> new DeferredSpawnEggItem(CLIMAX_ARCHER_ENTITY, 0xC1C1C1, 0xFF66B2, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> GOBLIN_SPAWN_EGG =
            ITEMS.register("goblin_spawn_egg", () -> new DeferredSpawnEggItem(GOBLIN_ENTITY, 0x3D6B2A, 0x7FB842, new Item.Properties()));

    public static final DeferredItem<HollowGoblinSpawnEggItem> HOLLOW_GOBLIN_SPAWN_EGG =
            ITEMS.register("hollow_goblin_spawn_egg", () -> new HollowGoblinSpawnEggItem(new Item.Properties()));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerBodyAttachment>> PLAYER_BODY =
            ATTACHMENTS.register("player_body", () -> AttachmentType.serializable(PlayerBodyAttachment::new).copyOnDeath().build());

    public static final DeferredHolder<MenuType<?>, MenuType<BodyStatusMenu>> BODY_STATUS_MENU =
            MENUS.register("body_status_menu", () -> new MenuType<>(BodyStatusMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<LoveJuiceCollectorMenu>> LOVE_JUICE_COLLECTOR_MENU =
            MENUS.register("love_juice_collector_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(LoveJuiceCollectorMenu::new));

    // Mob Effects: Blockage (阻塞), Excretion countdown (人格排泄), Climax (高潮)
    public static final DeferredHolder<MobEffect, BlockageEffect> BLOCKAGE_EFFECT =
            MOB_EFFECTS.register("blockage", BlockageEffect::new);

    public static final DeferredHolder<MobEffect, ExcretionEffect> EXCRETION_EFFECT =
            MOB_EFFECTS.register("excretion_trigger", ExcretionEffect::new);

    public static final DeferredHolder<MobEffect, ClimaxEffect> CLIMAX_EFFECT =
            MOB_EFFECTS.register("climax", ClimaxEffect::new);

    public static final DeferredHolder<MobEffect, ExcretionEffect> PRANK_EXCRETION_EFFECT =
            MOB_EFFECTS.register("prank_excretion_trigger", ExcretionEffect::new);

    public static final DeferredHolder<MobEffect, SoulBindingEffect> SOUL_BINDING_EFFECT =
            MOB_EFFECTS.register("soul_binding", SoulBindingEffect::new);

    // Personality Excretion Potion (2s = 40 ticks Blindness V + Nausea II + Excretion trigger for faster ejection)
    public static final DeferredHolder<Potion, Potion> PERSONALITY_EXCRETION_POTION =
            POTIONS.register("personality_excretion", () -> new Potion("personality_excretion",
                    new MobEffectInstance(MobEffects.BLINDNESS, 40, 4),
                    new MobEffectInstance(MobEffects.CONFUSION, 40, 1),
                    new MobEffectInstance(EXCRETION_EFFECT, 40, 0)
            ));

    public static final DeferredHolder<Potion, Potion> PRANK_EXCRETION_POTION =
            POTIONS.register("prank_personality_excretion", () -> new Potion("prank_personality_excretion",
                    new MobEffectInstance(MobEffects.BLINDNESS, 40, 4),
                    new MobEffectInstance(MobEffects.CONFUSION, 40, 1),
                    new MobEffectInstance(PRANK_EXCRETION_EFFECT, 40, 0)
            ));

    // Aphrodisiac Potions (30s = 600 ticks Climax I & Climax II; automatically covers drinkable, splash, and lingering potions)
    public static final DeferredHolder<Potion, Potion> APHRODISIAC_POTION_1 =
            POTIONS.register("aphrodisiac_1", () -> new Potion("aphrodisiac_1",
                    new MobEffectInstance(CLIMAX_EFFECT, 600, 0)
            ));

    public static final DeferredHolder<Potion, Potion> APHRODISIAC_POTION_2 =
            POTIONS.register("aphrodisiac_2", () -> new Potion("aphrodisiac_2",
                    new MobEffectInstance(CLIMAX_EFFECT, 600, 1)
            ));

    // Hidden custom crafting recipe for Wonder Totem (invisible to JEI and Recipe Book)
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<WonderTotemRecipe>> WONDER_TOTEM_RECIPE =
            RECIPE_SERIALIZERS.register("wonder_totem_crafting", () -> new SimpleCraftingRecipeSerializer<>(WonderTotemRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<BlackHoleTotemRecipe>> BLACK_HOLE_TOTEM_RECIPE =
            RECIPE_SERIALIZERS.register("black_hole_totem_crafting", () -> new SimpleCraftingRecipeSerializer<>(BlackHoleTotemRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<LewdTotemRecipe>> LEWD_TOTEM_RECIPE =
            RECIPE_SERIALIZERS.register("lewd_totem_crafting", () -> new SimpleCraftingRecipeSerializer<>(LewdTotemRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<CustomHolyWaterRecipe>> CUSTOM_HOLY_WATER_RECIPE =
            RECIPE_SERIALIZERS.register("custom_holy_water_crafting", () -> new SimpleCraftingRecipeSerializer<>(CustomHolyWaterRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SaintessPotionRecipe>> SAINTESS_POTION_RECIPE =
            RECIPE_SERIALIZERS.register("saintess_potion_crafting", () -> new SimpleCraftingRecipeSerializer<>(SaintessPotionRecipe::new));

    public YsmBodyMod(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITIES.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        POTIONS.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        MENUS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        POI_TYPES.register(modEventBus);
        VILLAGER_PROFESSIONS.register(modEventBus);

        modEventBus.addListener(NetworkHandler::register);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::registerSpawnPlacements);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(HOLLOW_BODY_ENTITY.get(), HollowBodyEntity.createAttributes().build());
        event.put(CLIMAX_ARCHER_ENTITY.get(), AbstractSkeleton.createAttributes().build());
        event.put(GOBLIN_ENTITY.get(), GoblinEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                HOLLOW_BODY_ENTITY.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HollowBodyEntity::checkHollowSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                CLIMAX_ARCHER_ENTITY.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ClimaxArcherEntity::checkClimaxArcherSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                GOBLIN_ENTITY.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                GoblinEntity::checkGoblinSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SOUL_SALVAGE);
            event.accept(VIBRATOR_EGG);
            event.accept(REMOTE_VIBRATOR_EGG);
            event.accept(DILDO);
            event.accept(VIBRATING_DILDO);
            event.accept(FIXED_DILDO_ITEM);
            event.accept(NIPPLE_BELL_CLAMPS);
            event.accept(VIBRATING_NIPPLE_BELL_CLAMPS);
            event.accept(HOLLOW_BODY_EGG_BASE);
            event.accept(HOLLOW_UPGRADE_BLANK_MODULE);
            event.accept(THICK_LOVE_JUICE_BOTTLE);
            event.accept(MYSTERY_LOVE_JUICE_BOTTLE);
            event.accept(REMOTE_CONTROLLER);
            event.accept(APHRODISIAC_CHARM_1);
            event.accept(APHRODISIAC_CHARM_2);
            event.accept(FORCED_APHRODISIAC_CHARM_1);
            event.accept(FORCED_APHRODISIAC_CHARM_2);
            event.accept(CLIMAX_CLARITY_CHARM);
            event.accept(LEWDNESS_CLARITY_CHARM);
            event.accept(DISPEL_CHARM);
            event.accept(CHASTITY_LOCK);
            event.accept(CHASTITY_KEY);
            event.accept(HOLY_WATER);
            event.accept(CLEANSING_POTION);
            event.accept(SAINTESS_POTION);
            event.accept(BODY_LOCATOR);
            event.accept(CABINET_KEY);
            event.accept(UNIVERSAL_BODY_FINDER);
            event.accept(BODY_BEACON_TELEPORTER);
            event.accept(createV2TotemStack(MYSTIC_TOTEM));
            event.accept(createV2TotemStack(WONDER_TOTEM));
            event.accept(createV2TotemStack(BLACK_HOLE_TOTEM));
            event.accept(createV2TotemStack(LEWD_TOTEM));
            event.accept(LEWDNESS_TOTEM);
            event.accept(BODY_CABINET_ITEM);
            event.accept(BRAINWASH_POD_ITEM);
            event.accept(LOVE_JUICE_COLLECTOR_ITEM);
            event.accept(BRAINWASH_REMOTE);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            var registries = event.getParameters().holders();
            event.accept(HollowBodyEntity.createBrainwashArmor(registries, EquipmentSlot.HEAD));
            event.accept(HollowBodyEntity.createBrainwashArmor(registries, EquipmentSlot.CHEST));
            event.accept(HollowBodyEntity.createBrainwashArmor(registries, EquipmentSlot.LEGS));
            event.accept(HollowBodyEntity.createBrainwashArmor(registries, EquipmentSlot.FEET));
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(HOLLOW_BODY_SPAWN_EGG);
            event.accept(CLIMAX_ARCHER_SPAWN_EGG);
            event.accept(GOBLIN_SPAWN_EGG);
            event.accept(HOLLOW_GOBLIN_SPAWN_EGG);
        }
    }
}
