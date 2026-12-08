package dev.rylex.questaddons.compat.jei;

import com.mojang.logging.LogUtils;
import dev.rylex.questaddons.client.BucketRecipes;
import dev.rylex.questaddons.client.LegacyLinks;
import dev.rylex.questaddons.client.RecipeChoice;
import dev.rylex.questaddons.client.RecipeTarget;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

final class JeiRecipeLinks {
    private static final Logger LOGGER = LogUtils.getLogger();

    private JeiRecipeLinks() {}

    static List<RecipeChoice> making(RecipeTarget target) {
        IJeiRuntime runtime = QuestAddonsJeiPlugin.runtime();
        if (runtime == null) {
            return List.of();
        }
        IRecipeManager recipes = runtime.getRecipeManager();
        List<IFocus<?>> focuses = focuses(runtime.getJeiHelpers().getFocusFactory(), target);
        List<RecipeChoice> choices = new ArrayList<>();
        recipes.createRecipeCategoryLookup()
                .limitFocus(focuses)
                .get()
                .sorted(Comparator.comparing(
                        category -> category.getTitle().getString(), String.CASE_INSENSITIVE_ORDER))
                .forEach(category -> addChoices(recipes, category, focuses, choices));
        return choices;
    }

    private static List<IFocus<?>> focuses(IFocusFactory factory, RecipeTarget target) {
        if (target.isFluid()) {
            return List.of(fluidFocus(factory, target.fluid()));
        }
        IFocus<ItemStack> item =
                factory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, target.stack());
        return BucketRecipes.fluid(target.stack())
                .<List<IFocus<?>>>map(fluid -> List.of(item, fluidFocus(factory, fluid)))
                .orElseGet(() -> List.of(item));
    }

    private static IFocus<FluidStack> fluidFocus(IFocusFactory factory, FluidStack fluid) {
        return factory.createFocus(RecipeIngredientRole.OUTPUT, NeoForgeTypes.FLUID_STACK, fluid);
    }

    static boolean show(
            ItemStack stack, FluidStack fluid, ResourceLocation typeId, @Nullable ResourceLocation recipeId) {
        IJeiRuntime runtime = QuestAddonsJeiPlugin.runtime();
        if (runtime == null) {
            return false;
        }
        IFocusFactory factory = runtime.getJeiHelpers().getFocusFactory();
        List<IFocus<?>> focuses = List.of(
                factory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack),
                fluidFocus(factory, fluid));
        return runtime.getJeiHelpers()
                .getRecipeType(typeId)
                .map(type -> show(runtime, type, focuses, recipeId))
                .orElse(false);
    }

    private static <T> boolean show(
            IJeiRuntime runtime, RecipeType<T> type, List<IFocus<?>> focuses, @Nullable ResourceLocation recipeId) {
        IRecipeManager recipes = runtime.getRecipeManager();
        IRecipeCategory<T> category = recipes.getRecipeCategory(type);
        List<T> matching = recipes.createRecipeLookup(type)
                .limitFocus(focuses)
                .get()
                .filter(recipe -> recipeId == null || recipeId.equals(category.getRegistryName(recipe)))
                .toList();
        if (matching.isEmpty()) {
            return false;
        }
        runtime.getRecipesGui().showRecipes(category, matching, focuses);
        return true;
    }

    private static <T> void addChoices(
            IRecipeManager recipes, IRecipeCategory<T> category, List<IFocus<?>> focuses, List<RecipeChoice> choices) {
        RecipeType<T> type = category.getRecipeType();
        String uid = type.getUid().toString();
        ItemStack catalyst = recipes.createRecipeCatalystLookup(type)
                .getItemStack()
                .findFirst()
                .orElse(ItemStack.EMPTY);
        choices.add(new RecipeChoice(uid, "", category.getTitle(), catalyst));
        recipes.createRecipeLookup(type)
                .limitFocus(focuses)
                .get()
                .map(category::getRegistryName)
                .filter(Objects::nonNull)
                .map(ResourceLocation::toString)
                .distinct()
                .sorted()
                .forEach(id -> choices.add(new RecipeChoice(uid, id, category.getTitle(), catalyst)));
    }

    static Optional<LegacyLinks.Output> output(String category, String recipeId) {
        IJeiRuntime runtime = QuestAddonsJeiPlugin.runtime();
        ResourceLocation uid = ResourceLocation.tryParse(category);
        ResourceLocation id = ResourceLocation.tryParse(recipeId);
        if (runtime == null || uid == null || id == null) {
            return Optional.empty();
        }
        Optional<LegacyLinks.Output> found =
                runtime.getJeiHelpers().getRecipeType(uid).flatMap(type -> output(runtime, type, id));
        if (found.isEmpty()) {
            LOGGER.warn("No JEI recipe {} in category {}", recipeId, category);
        }
        return found;
    }

    private static <T> Optional<LegacyLinks.Output> output(
            IJeiRuntime runtime, RecipeType<T> type, ResourceLocation id) {
        IRecipeManager recipes = runtime.getRecipeManager();
        IRecipeCategory<T> category = recipes.getRecipeCategory(type);
        IFocusGroup none = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        return recipes.createRecipeLookup(type)
                .get()
                .filter(recipe -> id.equals(category.getRegistryName(recipe)))
                .findFirst()
                .flatMap(recipe -> recipes.createRecipeLayoutDrawable(category, recipe, none))
                .flatMap(layout -> layout.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT).stream()
                        .flatMap(IRecipeSlotView::getAllIngredients)
                        .map(JeiRecipeLinks::output)
                        .flatMap(Optional::stream)
                        .findFirst());
    }

    private static Optional<LegacyLinks.Output> output(ITypedIngredient<?> ingredient) {
        return ingredient
                .getItemStack()
                .filter(stack -> !stack.isEmpty())
                .map(stack -> new LegacyLinks.Output(
                        "item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))
                .or(() -> ingredient
                        .getIngredient(NeoForgeTypes.FLUID_STACK)
                        .filter(fluid -> !fluid.isEmpty())
                        .map(fluid -> new LegacyLinks.Output(
                                "fluid",
                                BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString())));
    }
}
