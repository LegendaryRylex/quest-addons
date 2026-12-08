package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.client.gui.quests.embedded.ItemContentsWidget;
import dev.rylex.questaddons.client.BucketRecipes;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemContentsWidget.class, remap = false)
public abstract class ItemContentsWidgetMixin {
    @Inject(method = "showRecipesOfType", at = @At("HEAD"), cancellable = true)
    private void questaddons$showBucketFluid(
            @Nullable ResourceLocation type, @Nullable ResourceLocation recipe, CallbackInfoReturnable<Boolean> cir) {
        if (BucketRecipes.show(((ItemContentsWidget) (Object) this).getResource(), type, recipe)) {
            cir.setReturnValue(true);
        }
    }
}
