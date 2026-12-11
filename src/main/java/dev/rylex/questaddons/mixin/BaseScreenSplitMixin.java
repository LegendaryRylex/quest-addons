package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.rylex.questaddons.client.QuestWindows;
import dev.rylex.questaddons.client.SplitView;
import dev.rylex.questaddons.client.theme.ui.ThemeEditorScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BaseScreen.class, remap = false)
public abstract class BaseScreenSplitMixin {
    @ModifyReturnValue(method = "getX", at = @At("RETURN"))
    private int questaddons$anchorSplitRootX(int original) {
        return SplitView.rootX((BaseScreen) (Object) this, original);
    }

    @ModifyReturnValue(method = "getY", at = @At("RETURN"))
    private int questaddons$anchorSplitRootY(int original) {
        return SplitView.rootY((BaseScreen) (Object) this, original);
    }

    @Inject(method = "openGui", at = @At("HEAD"), cancellable = true)
    private void questaddons$openRootInsteadOfPane(CallbackInfo ci) {
        if (SplitView.reopenRoot((BaseScreen) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "closeGui(Z)V", at = @At("HEAD"), cancellable = true)
    private void questaddons$closeRootInsteadOfPane(boolean openPrevScreen, CallbackInfo ci) {
        if (SplitView.closeRoot((BaseScreen) (Object) this, openPrevScreen)) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method = {"drawForeground", "drawModalPanels"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/icon/Color4I;draw(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"))
    private void questaddons$scopeModalDim(
            Color4I color, GuiGraphics graphics, int x, int y, int w, int h, Operation<Void> original) {
        BaseScreen self = (BaseScreen) (Object) this;
        if (QuestWindows.hasFloating(self) || self instanceof ThemeEditorScreen) {
            return;
        }
        if (SplitView.isSplitHalf(self)) {
            original.call(color, graphics, self.getX(), self.getY(), self.width, self.height);
        } else {
            original.call(color, graphics, x, y, w, h);
        }
    }
}
