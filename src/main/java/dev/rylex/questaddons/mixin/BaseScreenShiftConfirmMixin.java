package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.misc.ConfirmationModal;
import dev.ftb.mods.ftblibrary.util.BooleanConsumer;
import dev.rylex.questaddons.client.ConfirmationAccept;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BaseScreen.class, remap = false)
public abstract class BaseScreenShiftConfirmMixin {
    @Inject(
            method =
                    "openConfirmationModal(Ljava/util/List;Ldev/ftb/mods/ftblibrary/util/BooleanConsumer;)Ldev/ftb/mods/ftblibrary/ui/misc/ConfirmationModal;",
            at = @At("RETURN"))
    private void questaddons$shiftAcceptsModal(
            List<Component> text, BooleanConsumer callback, CallbackInfoReturnable<ConfirmationModal> cir) {
        questaddons$acceptOnShift(cir.getReturnValue());
    }

    @Inject(
            method =
                    "openConfirmationModal(Ljava/util/List;Ljava/lang/Runnable;)Ldev/ftb/mods/ftblibrary/ui/misc/ConfirmationModal;",
            at = @At("RETURN"))
    private void questaddons$shiftAcceptsRunnableModal(
            List<Component> text, Runnable action, CallbackInfoReturnable<ConfirmationModal> cir) {
        questaddons$acceptOnShift(cir.getReturnValue());
    }

    private static void questaddons$acceptOnShift(ConfirmationModal modal) {
        if (Screen.hasShiftDown() && modal instanceof ConfirmationAccept accept) {
            accept.questaddons$accept();
        }
    }

    @Inject(method = "openYesNoFull", at = @At("HEAD"), cancellable = true)
    private void questaddons$shiftSkipsScreen(
            Component title, Component message, BooleanConsumer callback, CallbackInfo ci) {
        if (Screen.hasShiftDown()) {
            callback.accept(true);
            ((BaseScreen) (Object) this).refreshWidgets();
            ci.cancel();
        }
    }
}
