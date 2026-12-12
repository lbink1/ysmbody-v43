package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.logic.ToyMerchantTrades;
import com.example.ysmbody.logic.YsmModelCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MysteryLoveJuiceBottleItem extends Item {
    public MysteryLoveJuiceBottleItem(Properties properties) {
        super(properties);
    }

    public static boolean isIdentified(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String modelId = stack.get(YsmBodyMod.LOVE_JUICE_MODEL_ID.get());
        return modelId != null && !modelId.isBlank() && !"default".equals(modelId);
    }

    /**
     * 鉴定单瓶不明淫水：为其随机分配一个 YSM 模型标签，并将该瓶的最大堆叠数设为 1（鉴定后不可叠放）。
     * 未鉴定前不写入任何标签，所有不明淫水均可正常叠放。
     */
    public static boolean identify(ItemStack stack, ServerLevel level, @Nullable Player user) {
        if (stack == null || stack.isEmpty() || !stack.is(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get())) return false;
        if (isIdentified(stack)) return false;

        List<YsmModelCatalog.ModelEntry> all = YsmModelCatalog.getAvailableModels(level);
        List<YsmModelCatalog.ModelEntry> pool = new ArrayList<>();
        for (YsmModelCatalog.ModelEntry e : all) {
            if (e != null && e.modelId() != null && !e.modelId().isBlank()
                    && !"default".equals(e.modelId())
                    && !YsmModelCatalog.isShopHiddenModel(e.modelId(), null)
                    && !YsmModelCatalog.isHollowExcludedModel(e.modelId(), null)) {
                pool.add(e);
            }
        }
        if (pool.isEmpty()) return false;

        String lastModel = (user != null) ? user.getPersistentData().getString("YsmLastMysteryJuiceModel") : "";
        List<YsmModelCatalog.ModelEntry> pickPool = pool;
        if (pool.size() > 1 && lastModel != null && !lastModel.isBlank()) {
            List<YsmModelCatalog.ModelEntry> nonRepeat = new ArrayList<>(pool.size());
            for (YsmModelCatalog.ModelEntry e : pool) {
                if (!lastModel.equals(e.modelId())) {
                    nonRepeat.add(e);
                }
            }
            if (!nonRepeat.isEmpty()) {
                pickPool = nonRepeat;
            }
        }

        YsmModelCatalog.ModelEntry picked = pickPool.get(level.random.nextInt(pickPool.size()));
        String modelId = picked.modelId();
        String texId = (picked.textureId() == null || picked.textureId().isBlank()) ? "-" : picked.textureId();
        String dispName = ToyMerchantTrades.formatModelDisplayName(modelId);

        stack.set(YsmBodyMod.LOVE_JUICE_MODEL_ID.get(), modelId);
        stack.set(YsmBodyMod.LOVE_JUICE_TEXTURE_ID.get(), texId);
        stack.set(YsmBodyMod.LOVE_JUICE_OWNER.get(), dispName);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);

        if (user != null) {
            user.getPersistentData().putString("YsmLastMysteryJuiceModel", modelId);
        }
        return true;
    }

    /**
     * 供后续检验机器调用：将一瓶不明淫水鉴定为带有随机 YSM 模型标签且不可叠放（MAX_STACK_SIZE=1）的普通淫水。
     */
    public static ItemStack createIdentifiedBottle(ServerLevel level, @Nullable Player user) {
        ItemStack temp = new ItemStack(YsmBodyMod.MYSTERY_LOVE_JUICE_BOTTLE.get(), 1);
        if (!identify(temp, level, user)) {
            return ItemStack.EMPTY;
        }
        String owner = temp.getOrDefault(YsmBodyMod.LOVE_JUICE_OWNER.get(), "");
        String modelId = temp.getOrDefault(YsmBodyMod.LOVE_JUICE_MODEL_ID.get(), "");
        String texId = temp.getOrDefault(YsmBodyMod.LOVE_JUICE_TEXTURE_ID.get(), "-");
        ItemStack out = LoveJuiceBottleItem.createCharacterJuice(
                YsmBodyMod.LOVE_JUICE_BOTTLE.get(), owner, modelId, texId);
        out.set(DataComponents.MAX_STACK_SIZE, 1);
        return out;
    }

    @Override
    public Component getName(ItemStack stack) {
        if (isIdentified(stack)) {
            String owner = stack.get(YsmBodyMod.LOVE_JUICE_OWNER.get());
            if (owner != null && !owner.isBlank()) {
                return Component.literal(owner + "的普通淫水");
            }
        }
        return Component.translatable("item.ysmbody.mystery_love_juice_bottle");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isIdentified(stack)) {
            String owner = stack.get(YsmBodyMod.LOVE_JUICE_OWNER.get());
            String modelId = stack.get(YsmBodyMod.LOVE_JUICE_MODEL_ID.get());
            String label = (owner != null && !owner.isBlank()) ? owner : (modelId == null ? "" : modelId);
            tooltip.add(Component.literal("§7已鉴定角色模型: §e" + label).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.ysmbody.mystery_love_juice_hint_1").withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.ysmbody.mystery_love_juice_hint_2").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) {
                player.drop(bottle, false);
            }
        }
        return stack;
    }
}
