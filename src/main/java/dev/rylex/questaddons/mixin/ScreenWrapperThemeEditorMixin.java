package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ScreenWrapper;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.rylex.questaddons.client.theme.ui.ThemeEditor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ScreenWrapper.class, remap = false)
public abstract class ScreenWrapperThemeEditorMixin {
    @Shadow
    public abstract BaseScreen getGui();

    @WrapOperation(
            method = "extractRenderState",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Ldev/ftb/mods/ftblibrary/client/gui/widget/BaseScreen;updateGui(IIF)V"))
    private void questaddons$maskEditorMouse(
            BaseScreen gui, int mouseX, int mouseY, float partialTicks, Operation<Void> original) {
        ThemeEditor.beforeFrame(gui, mouseX, mouseY);
        original.call(
                gui, ThemeEditor.maskX(gui, mouseX, mouseY), ThemeEditor.maskY(gui, mouseX, mouseY), partialTicks);
    }

    @Inject(
            method = "extractRenderState",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/BaseScreen;addMouseOverText(Ldev/ftb/mods/ftblibrary/util/TooltipList;)V"))
    private void questaddons$drawThemeEditor(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ThemeEditor.render(getGui(), graphics, mouseX, mouseY, partialTicks);
    }

    @WrapOperation(
            method = "extractRenderState",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/BaseScreen;addMouseOverText(Ldev/ftb/mods/ftblibrary/util/TooltipList;)V"))
    private void questaddons$editorTooltip(BaseScreen gui, TooltipList list, Operation<Void> original) {
        if (!ThemeEditor.addMouseOverText(gui, list)) {
            original.call(gui, list);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseClicked(
            MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseClicked(getGui(), event.x(), event.y(), event.button())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorMouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseReleased(getGui(), event.x(), event.y(), event.button())) {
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
            MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.mouseDragged(getGui(), event.x(), event.y(), event.button(), dragX, dragY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.keyPressed(getGui(), event)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorKeyReleased(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.keyReleased(getGui(), event)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void questaddons$editorCharTyped(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ThemeEditor.charTyped(getGui(), event)) {
            cir.setReturnValue(true);
        }
    }
}
