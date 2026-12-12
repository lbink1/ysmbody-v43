package com.example.ysmbody.recipe;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.item.LoveJuiceBottleItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class CustomHolyWaterRecipe extends CustomRecipe {
    public CustomHolyWaterRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack juiceBottle = ItemStack.EMPTY;
        int sugarCount = 0;
        int glowstoneCount = 0;
        int milkCount = 0;
        int cactusCount = 0;

        for (int i = 0; i < input.size(); i++) {
            ItemStack st = input.getItem(i);
            if (st.isEmpty()) continue;

            if (st.is(YsmBodyMod.LOVE_JUICE_BOTTLE.get()) || st.is(YsmBodyMod.THICK_LOVE_JUICE_BOTTLE.get())) {
                if (!juiceBottle.isEmpty() || !LoveJuiceBottleItem.isPureSingleSource(st)) {
                    return false;
                }
                juiceBottle = st;
            } else if (st.is(Items.SUGAR)) {
                sugarCount++;
            } else if (st.is(Items.GLOWSTONE_DUST)) {
                glowstoneCount++;
            } else if (st.is(Items.MILK_BUCKET)) {
                milkCount++;
            } else if (st.is(Items.CACTUS)) {
                cactusCount++;
            } else {
                return false;
            }
        }

        return !juiceBottle.isEmpty()
                && sugarCount == 2
                && glowstoneCount == 1
                && milkCount == 1
                && cactusCount == 1;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        String owner = "";
        boolean highPurity = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack st = input.getItem(i);
            if (st.is(YsmBodyMod.LOVE_JUICE_BOTTLE.get()) || st.is(YsmBodyMod.THICK_LOVE_JUICE_BOTTLE.get())) {
                owner = LoveJuiceBottleItem.getOwnerName(st);
                highPurity = st.is(YsmBodyMod.THICK_LOVE_JUICE_BOTTLE.get())
                        || Boolean.TRUE.equals(st.get(YsmBodyMod.HIGH_PURITY_JUICE.get()));
                break;
            }
        }
        ItemStack out = new ItemStack(YsmBodyMod.CUSTOM_HOLY_WATER.get());
        if (!owner.isBlank()) {
            out.set(YsmBodyMod.LOVE_JUICE_OWNER.get(), owner);
        }
        if (highPurity) {
            out.set(YsmBodyMod.HIGH_PURITY_JUICE.get(), true);
        }
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> rem = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack st = input.getItem(i);
            if (st.is(Items.MILK_BUCKET)) {
                rem.set(i, new ItemStack(Items.BUCKET));
            } else if (st.hasCraftingRemainingItem()) {
                rem.set(i, st.getCraftingRemainingItem());
            }
        }
        return rem;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 6;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return YsmBodyMod.CUSTOM_HOLY_WATER_RECIPE.get();
    }
}
