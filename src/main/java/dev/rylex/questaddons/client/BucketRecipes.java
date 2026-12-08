package dev.rylex.questaddons.client;

import dev.rylex.questaddons.compat.jei.JeiCompat;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class BucketRecipes {
    private BucketRecipes() {}

    public static Optional<FluidStack> fluid(ItemStack stack) {
        return JeiCompat.isLoaded() ? ItemRecipeClick.bucketFluid(stack) : Optional.empty();
    }

    public static boolean show(ItemStack stack, @Nullable ResourceLocation type, @Nullable ResourceLocation recipe) {
        Optional<FluidStack> fluid = fluid(stack);
        if (fluid.isEmpty()) {
            return false;
        }
        if (type == null) {
            ItemRecipeClick.showFluidOrItem(fluid.get(), stack);
            return true;
        }
        return JeiCompat.showRecipes(stack, fluid.get(), type, recipe);
    }

    public static boolean click(Style style) {
        ClickEvent click = style.getClickEvent();
        if (click == null || click.getAction() != ClickEvent.Action.OPEN_URL) {
            return false;
        }
        return RecipeLinks.read(click.getValue())
                .filter(params ->
                        params.getOrDefault(RecipeLinks.TYPE, RecipeLinks.ITEM).equals(RecipeLinks.ITEM))
                .map(BucketRecipes::click)
                .orElse(false);
    }

    public static boolean isItemRecipeLink(Style style) {
        ClickEvent click = style.getClickEvent();
        return click != null
                && click.getAction() == ClickEvent.Action.OPEN_URL
                && RecipeLinks.read(click.getValue())
                        .filter(params -> params.getOrDefault(RecipeLinks.TYPE, RecipeLinks.ITEM)
                                .equals(RecipeLinks.ITEM))
                        .isPresent();
    }

    private static boolean click(Map<String, String> params) {
        ResourceLocation id = ResourceLocation.tryParse(params.getOrDefault(RecipeLinks.ID, ""));
        if (id == null) {
            return false;
        }
        ItemStack stack =
                BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
        return !stack.isEmpty()
                && show(stack, id(params.get(RecipeLinks.RECIPE_TYPE)), id(params.get(RecipeLinks.RECIPE_ID)));
    }

    private static @Nullable ResourceLocation id(@Nullable String value) {
        return value == null || value.isEmpty() ? null : ResourceLocation.tryParse(value);
    }
}
