package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.rylex.questaddons.client.EnterConfirmScreen;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BaseScreen.class, remap = false)
public abstract class BaseScreenShiftConfirmMixin {
    @Inject(method = "openYesNoFull", at = @At("HEAD"), cancellable = true)
    private void questaddons$shiftSkipsScreen(
            Component title, Component message, BooleanConsumer callback, CallbackInfo ci) {
        if (Minecraft.getInstance().hasShiftDown()) {
            callback.accept(true);
            ((BaseScreen) (Object) this).refreshWidgets();
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "openYesNoFull",
            at = @At(value = "NEW", target = "net/minecraft/client/gui/screens/ConfirmScreen"))
    private ConfirmScreen questaddons$enterAccepts(
            BooleanConsumer callback, Component title, Component message, Operation<ConfirmScreen> original) {
        return new EnterConfirmScreen(callback, title, message);
    }
}
