package dev.rylex.questaddons.client;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public final class RecipeClickLink {
    private RecipeClickLink() {}

    public static Optional<RecipeTarget> target(Style style) {
        ClickEvent click = style.getClickEvent();
        if (click == null || click.getAction() != ClickEvent.Action.OPEN_URL) {
            return Optional.empty();
        }
        return RecipeLinks.read(click.getValue()).flatMap(RecipeClickLink::target);
    }

    private static Optional<RecipeTarget> target(Map<String, String> params) {
        ResourceLocation id = ResourceLocation.tryParse(params.getOrDefault(RecipeLinks.ID, ""));
        if (id == null) {
            return Optional.empty();
        }
        return switch (params.getOrDefault(RecipeLinks.TYPE, RecipeLinks.ITEM)) {
            case RecipeLinks.FLUID ->
                BuiltInRegistries.FLUID
                        .getOptional(id)
                        .filter(fluid -> fluid != Fluids.EMPTY)
                        .map(fluid -> RecipeTarget.fluid(new FluidStack(fluid, FluidType.BUCKET_VOLUME)));
            case RecipeLinks.ITEM ->
                BuiltInRegistries.ITEM
                        .getOptional(id)
                        .map(ItemStack::new)
                        .filter(stack -> !stack.isEmpty())
                        .map(RecipeTarget::item);
            default -> Optional.empty();
        };
    }
}
