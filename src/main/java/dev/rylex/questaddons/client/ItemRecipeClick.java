package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.FTBQuests;
import dev.ftb.mods.ftbquests.integration.RecipeModHelper;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.config.PackConfig;
import dev.rylex.questaddons.data.BucketRecipesTask;
import dev.rylex.questaddons.data.RecipeFocusTask;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

public final class ItemRecipeClick {
    private ItemRecipeClick() {}

    public static Optional<FluidStack> bucketFluid(ItemStack stack) {
        return bucketFluid(stack, PackConfig.BUCKET_OPENS_FLUID_RECIPES.get());
    }

    public static Optional<FluidStack> bucketFluid(ItemStack stack, boolean enabled) {
        if (!enabled
                || !(stack.getItem() instanceof BucketItem)
                || !FTBQuests.getRecipeModHelper().isRecipeModAvailable()) {
            return Optional.empty();
        }
        return FluidUtil.getFluidContained(stack);
    }

    public static boolean opensFluidRecipes(ItemTask task) {
        return RecipeFocusTask.focusOf(task).isEmpty()
                && ((BucketRecipesTask) task)
                        .questaddons$bucketRecipes()
                        .get(PackConfig.BUCKET_OPENS_FLUID_RECIPES.get());
    }

    public static void showFluidOrItem(FluidStack fluid, ItemStack fallback) {
        RecipeModHelper helper = FTBQuests.getRecipeModHelper();
        Screen before = Minecraft.getInstance().screen;
        showFluid(helper, fluid);
        if (Minecraft.getInstance().screen == before) {
            helper.showRecipes(fallback);
        }
    }

    private static void showFluid(RecipeModHelper helper, FluidStack fluid) {
        helper.showRecipes(dev.architectury.fluid.FluidStack.create(fluid.getFluid(), fluid.getAmount()));
    }
}
