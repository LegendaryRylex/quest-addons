package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.FTBQuests;
import dev.ftb.mods.ftbquests.integration.RecipeModHelper;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.config.PackConfig;
import dev.rylex.questaddons.data.BucketRecipesTask;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

public final class ItemRecipeClick {
    private ItemRecipeClick() {}

    public static boolean show(Style style) {
        if (style == null || style.getClickEvent() != null) {
            return false;
        }

        RecipeModHelper helper = FTBQuests.getRecipeModHelper();
        if (helper instanceof RecipeModHelper.NoOp) {
            return false;
        }

        Optional<FluidStack> fluid = FluidLink.fluid(style);
        if (fluid.isPresent()) {
            helper.showRecipes(new dev.ftb.mods.ftblibrary.platform.fluid.FluidStack(
                    fluid.get().getFluid(), (long) fluid.get().getAmount()));
            return true;
        }

        if (!(style.getHoverEvent() instanceof HoverEvent.ShowItem(var item))) {
            return false;
        }

        ItemStack stack = item.create();
        Optional<FluidStack> bucket = bucketFluid(stack);
        if (bucket.isPresent()) {
            showFluidOrItem(bucket.get(), stack);
            return true;
        }
        helper.showRecipes(stack);
        return true;
    }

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
        return ((BucketRecipesTask) task).questaddons$bucketRecipes().get(PackConfig.BUCKET_OPENS_FLUID_RECIPES.get());
    }

    public static void showFluidOrItem(FluidStack fluid, ItemStack fallback) {
        RecipeModHelper helper = FTBQuests.getRecipeModHelper();
        Screen before = Minecraft.getInstance().screen;
        helper.showRecipes(
                new dev.ftb.mods.ftblibrary.platform.fluid.FluidStack(fluid.getFluid(), (long) fluid.getAmount()));
        if (Minecraft.getInstance().screen == before) {
            helper.showRecipes(fallback);
        }
    }
}
