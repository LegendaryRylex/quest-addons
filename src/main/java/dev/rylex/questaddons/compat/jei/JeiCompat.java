package dev.rylex.questaddons.compat.jei;

import dev.rylex.questaddons.client.LegacyLinks;
import dev.rylex.questaddons.client.RecipeChoice;
import dev.rylex.questaddons.client.RecipeTarget;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class JeiCompat {
    public static final String MOD_ID = "jei";

    private JeiCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static boolean isJeiScreen(Screen screen) {
        return QuestAddonsJeiPlugin.isJeiScreen(screen);
    }

    public static boolean hasKeyboardFocus() {
        return QuestAddonsJeiPlugin.hasKeyboardFocus();
    }

    public static void showRecipes(ItemStack stack, boolean uses) {
        QuestAddonsJeiPlugin.showRecipes(stack, uses);
    }

    public static boolean showRecipes(
            ItemStack stack, FluidStack fluid, ResourceLocation type, @Nullable ResourceLocation recipe) {
        return JeiRecipeLinks.show(stack, fluid, type, recipe);
    }

    public static List<RecipeChoice> recipesMaking(RecipeTarget target) {
        return JeiRecipeLinks.making(target);
    }

    public static Optional<LegacyLinks.Output> recipeOutput(String category, String recipeId) {
        return JeiRecipeLinks.output(category, recipeId);
    }
}
