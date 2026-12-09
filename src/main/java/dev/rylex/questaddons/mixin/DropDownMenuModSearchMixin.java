package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.rylex.questaddons.client.MenuSearch;
import dev.rylex.questaddons.client.ModMenuItem;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "dev.ftb.mods.ftblibrary.client.gui.widget.DropDownMenu$MainPanel", remap = false)
public abstract class DropDownMenuModSearchMixin {
    @Shadow
    @Final
    private Supplier<String> filter;

    @ModifyArg(
            method = "addWidgets",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
    private Predicate<ContextMenuItem> questaddons$searchByMod(Predicate<ContextMenuItem> original) {
        String query = filter.get();
        if (!MenuSearch.hasModTerm(query)) {
            return original;
        }
        return item -> item instanceof ModMenuItem tagged
                && MenuSearch.matches(item.getTitle().getString(), tagged.modKeys(), query);
    }
}
