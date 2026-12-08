package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.config.EnumConfig;
import dev.ftb.mods.ftblibrary.config.NameMap;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftblibrary.ui.DropDownMenu;
import dev.ftb.mods.ftblibrary.ui.TextBox;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.rylex.questaddons.compat.jei.JeiCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public final class RecipeFilterConfig extends EnumConfig<String> {
    private static final String RECIPE_TYPE = "recipe_type";
    private static final String RECIPE_ID = "recipe_id";
    private static final String KEY = "questaddons.resource.recipe_filter.";

    private final String resourceKey;
    private final boolean typeField;

    private RecipeFilterConfig(NameMap<String> names, String resourceKey, boolean typeField) {
        super(names);
        this.resourceKey = resourceKey;
        this.typeField = typeField;
    }

    public static boolean filters(String id) {
        return JeiCompat.isLoaded() && (id.equals(RECIPE_TYPE) || id.equals(RECIPE_ID));
    }

    public static EnumConfig<String> add(
            ConfigGroup group,
            String id,
            String value,
            Consumer<String> setter,
            NameMap<String> names,
            String resourceKey) {
        return group.add(
                id,
                new RecipeFilterConfig(names, resourceKey, id.equals(RECIPE_TYPE)),
                value,
                setter,
                names.defaultValue);
    }

    @Override
    public void onClicked(Widget clicked, MouseButton button, ConfigCallback callback) {
        if (!getCanEdit()) {
            return;
        }
        List<ContextMenuItem> items =
                target().map(found -> items(found, callback)).orElseGet(() -> List.of(notice("no_resource")));
        BaseScreen gui = clicked.getGui();
        DropDownMenu menu = gui.openDropdownMenu(items);
        int x = MenuPlacement.within(
                clicked.getX(), menu.width, 0, gui.getWindow().getGuiScaledWidth());
        int y = MenuPlacement.within(
                clicked.getY() + clicked.height, menu.height, 0, gui.getWindow().getGuiScaledHeight());
        menu.setPos(x - gui.getX(), y - gui.getY());
        menu.getWidgets().stream().filter(TextBox.class::isInstance).forEach(widget -> ((TextBox) widget)
                .setFocused(true));
    }

    private List<ContextMenuItem> items(RecipeTarget target, ConfigCallback callback) {
        String recipeType = typeField
                ? ""
                : sibling(RECIPE_TYPE)
                        .map(ConfigValue::getValue)
                        .map(String::valueOf)
                        .orElse("");
        List<RecipeChoice> choices = JeiCompat.recipesMaking(target).stream()
                .filter(choice -> typeField
                        ? choice.wholeType()
                        : !choice.wholeType() && choice.type().equals(recipeType))
                .toList();
        if (choices.isEmpty()) {
            return List.of(notice(typeField ? "no_types" : "no_recipes"));
        }
        List<ContextMenuItem> items = new ArrayList<>();
        items.add(new ContextMenuItem(
                Component.translatable(KEY + (typeField ? "any_type" : "any_recipe")),
                Icon.empty(),
                picked -> pick("", callback)));
        for (RecipeChoice choice : choices) {
            String id = typeField ? choice.type() : choice.recipe();
            items.add(new ModMenuItem(
                    typeField
                            ? MenuLabel.of(choice.category().getString(), choice.type())
                            : Component.literal(choice.recipe()),
                    choice.catalyst().isEmpty() ? Icon.empty() : ItemIcon.getItemIcon(choice.catalyst()),
                    picked -> pick(id, callback),
                    Optional.ofNullable(ResourceLocation.tryParse(id))
                            .map(ResourceLocation::getNamespace)
                            .orElse(ResourceLocation.DEFAULT_NAMESPACE)));
        }
        return items;
    }

    private void pick(String picked, ConfigCallback callback) {
        if (setCurrentValue(picked) && typeField) {
            clearRecipeId();
        }
        callback.save(true);
    }

    @SuppressWarnings("unchecked")
    private void clearRecipeId() {
        sibling(RECIPE_ID).ifPresent(config -> ((ConfigValue<String>) config).setCurrentValue(""));
    }

    private Optional<RecipeTarget> target() {
        Object value = sibling(resourceKey).map(ConfigValue::getValue).orElse(null);
        if (value instanceof ItemStack stack && !stack.isEmpty()) {
            return Optional.of(RecipeTarget.item(stack));
        }
        if (value instanceof dev.architectury.fluid.FluidStack fluid && !fluid.isEmpty()) {
            return Optional.of(RecipeTarget.fluid(new FluidStack(fluid.getFluid(), FluidType.BUCKET_VOLUME)));
        }
        return Optional.empty();
    }

    private Optional<ConfigValue<?>> sibling(String id) {
        return getGroup().getValues().stream()
                .filter(config -> config.id.equals(id))
                .findFirst();
    }

    private static ContextMenuItem notice(String key) {
        return new ContextMenuItem(Component.translatable(KEY + key), Icon.empty(), picked -> {});
    }
}
