package com.example.ysmbody.recipe;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.item.HolyWaterItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

public class HolyWaterBrewingRecipe implements IBrewingRecipe {
    @Override
    public boolean isInput(ItemStack input) {
        if (input.isEmpty()) return false;
        boolean isHoly = input.is(YsmBodyMod.HOLY_WATER.get()) || input.is(YsmBodyMod.CUSTOM_HOLY_WATER.get()) || input.is(YsmBodyMod.CLEANSING_POTION.get());
        return isHoly && HolyWaterItem.getUpgradeType(input) == 0;
    }

    @Override
    public boolean isIngredient(ItemStack ingredient) {
        return ingredient.is(Items.REDSTONE) || ingredient.is(Items.GLOWSTONE_DUST);
    }

    @Override
    public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        if (!isInput(input) || !isIngredient(ingredient)) {
            return ItemStack.EMPTY;
        }
        ItemStack out = input.copyWithCount(1);
        if (ingredient.is(Items.REDSTONE)) {
            out.set(YsmBodyMod.HOLY_WATER_UPGRADE.get(), 1); // Extend duration to 2 minutes
            return out;
        } else if (ingredient.is(Items.GLOWSTONE_DUST)) {
            out.set(YsmBodyMod.HOLY_WATER_UPGRADE.get(), 2); // Upgrade potency to Level II
            return out;
        }
        return ItemStack.EMPTY;
    }
}
