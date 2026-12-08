package dev.rylex.questaddons.client;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public record RecipeTarget(ItemStack stack, FluidStack fluid) {
    public static RecipeTarget item(ItemStack stack) {
        return new RecipeTarget(stack, FluidStack.EMPTY);
    }

    public static RecipeTarget fluid(FluidStack fluid) {
        return new RecipeTarget(ItemStack.EMPTY, fluid);
    }

    public boolean isFluid() {
        return stack.isEmpty();
    }
}
