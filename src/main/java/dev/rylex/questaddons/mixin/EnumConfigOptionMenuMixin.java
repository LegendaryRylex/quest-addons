package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableEnum;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.rylex.questaddons.client.EnumOptionMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EditableEnum.class, remap = false)
public abstract class EnumConfigOptionMenuMixin {
    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$openOptionMenu(
            Widget widget, MouseButton button, ConfigCallback callback, CallbackInfo ci) {
        if (EnumOptionMenu.tryOpen((EditableEnum<?>) (Object) this, widget, callback)) {
            ci.cancel();
        }
    }
}
