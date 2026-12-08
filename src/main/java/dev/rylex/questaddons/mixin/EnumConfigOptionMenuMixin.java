package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.EnumConfig;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.rylex.questaddons.client.EnumOptionMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EnumConfig.class, remap = false)
public abstract class EnumConfigOptionMenuMixin {
    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$openOptionMenu(
            Widget widget, MouseButton button, ConfigCallback callback, CallbackInfo ci) {
        if (EnumOptionMenu.tryOpen((EnumConfig<?>) (Object) this, widget, callback)) {
            ci.cancel();
        }
    }
}
