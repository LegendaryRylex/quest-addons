package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.EnumConfig;
import dev.ftb.mods.ftblibrary.config.NameMap;
import dev.ftb.mods.ftbquests.client.gui.quests.embedded.BaseCraftableContentsWidget;
import dev.rylex.questaddons.client.RecipeFilterConfig;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BaseCraftableContentsWidget.class, remap = false)
public abstract class BaseCraftableContentsWidgetMixin {
    @Shadow
    @Final
    protected String key;

    @SuppressWarnings("unchecked")
    @WrapOperation(
            method = "makeEditGroup",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/config/ConfigGroup;addEnum(Ljava/lang/String;Ljava/lang/Object;Ljava/util/function/Consumer;Ldev/ftb/mods/ftblibrary/config/NameMap;)Ldev/ftb/mods/ftblibrary/config/EnumConfig;"))
    private EnumConfig<?> questaddons$filterRecipes(
            ConfigGroup group,
            String id,
            Object value,
            Consumer<?> setter,
            NameMap<?> names,
            Operation<EnumConfig<?>> original) {
        if (!RecipeFilterConfig.filters(id)) {
            return original.call(group, id, value, setter, names);
        }
        return RecipeFilterConfig.add(
                group, id, (String) value, (Consumer<String>) setter, (NameMap<String>) names, key);
    }
}
