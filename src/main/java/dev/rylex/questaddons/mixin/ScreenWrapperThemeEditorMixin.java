package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.ModalPanel;
import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.rylex.questaddons.client.theme.ui.ThemeEditor;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ScreenWrapper.class, remap = false)
public abstract class ScreenWrapperThemeEditorMixin {
    @Unique
    private static final int QUESTADDONS$MODAL_BASE_Z = 10;

    @Shadow
    public abstract BaseScreen getGui();

    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/ui/BaseScreen;updateGui(IIF)V"))
    private void questaddons$maskEditorMouse(
            BaseScreen gui, int mouseX, int mouseY, float partialTicks, Operation<Void> original) {
        ThemeEditor.beforeFrame(gui, mouseX, mouseY);
        original.call(
                gui, ThemeEditor.maskX(gui, mouseX, mouseY), ThemeEditor.maskY(gui, mouseX, mouseY), partialTicks);
    }

    @Inject(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/BaseScreen;addMouseOverText(Ldev/ftb/mods/ftblibrary/util/TooltipList;)V"))
    private void questaddons$drawThemeEditor(
            GuiGraphics graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ThemeEditor.render(getGui(), graphics, mouseX, mouseY, partialTicks);
    }

    @WrapOperation(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/BaseScreen;addMouseOverText(Ldev/ftb/mods/ftblibrary/util/TooltipList;)V"))
    private void questaddons$editorTooltip(BaseScreen gui, TooltipList list, Operation<Void> original) {
        if (!ThemeEditor.addMouseOverText(gui, list)) {
            original.call(gui, list);
        }
    }

    @ModifyExpressionValue(
            method = "render",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/ui/BaseScreen;getMaxZLevel()I"))
    private int questaddons$liftTooltip(int original) {
        BaseScreen gui = getGui();
        int stacked = QUESTADDONS$MODAL_BASE_Z;
        for (ModalPanel panel : ((BaseScreenAccessor) gui).questaddons$modalPanels()) {
            stacked += panel.getExtraZlevel() + 1;
        }
        return Math.max(original, stacked) + ThemeEditor.zBoost(gui);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseClicked(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseClicked(getGui(), x, y, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseReleased(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseReleased(getGui(), x, y, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseScrolled(
            double x, double y, double dirX, double dirY, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseScrolled(getGui(), x, y, dirX, dirY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseDragged(
            double x, double y, int button, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseDragged(getGui(), x, y, button, dragX, dragY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorKeyPressed(
            int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.keyPressed(getGui(), keyCode, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorKeyReleased(
            int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.keyReleased(getGui(), keyCode, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorCharTyped(char keyChar, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.charTyped(getGui(), keyChar, modifiers)) {
            cir.setReturnValue(true);
        }
    }
}
