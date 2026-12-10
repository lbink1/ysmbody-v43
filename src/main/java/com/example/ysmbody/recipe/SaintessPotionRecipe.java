package com.example.ysmbody.recipe;

import com.example.ysmbody.YsmBodyMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SaintessPotionRecipe extends CustomRecipe {
    public SaintessPotionRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        boolean hasHolyWater = false;
        boolean hasLewdClarity = false;
        int total = 0;

        for (int i = 0; i < input.size(); i++) {
            ItemStack st = input.getItem(i);
            if (st.isEmpty()) continue;
            total++;
            if ((st.is(YsmBodyMod.HOLY_WATER.get()) || st.is(YsmBodyMod.CUSTOM_HOLY_WATER.get())) && !hasHolyWater) {
                hasHolyWater = true;
            } else if (st.is(YsmBodyMod.LEWDNESS_CLARITY_CHARM.get()) && !hasLewdClarity) {
                hasLewdClarity = true;
            } else {
                return false;
            }
        }
        return total == 2 && hasHolyWater && hasLewdClarity;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return new ItemStack(YsmBodyMod.SAINTESS_POTION.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return YsmBodyMod.SAINTESS_POTION_RECIPE.get();
    }
}
