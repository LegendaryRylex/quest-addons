package dev.rylex.questaddons.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record RecipeChoice(String type, String recipe, Component category, ItemStack catalyst) {
    public boolean wholeType() {
        return recipe.isEmpty();
    }
}
