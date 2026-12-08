package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.rylex.questaddons.client.SplitView;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Panel.class, remap = false)
public abstract class PanelSplitMixin {
    @Inject(
            method = "draw",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/GuiHelper;popScissor(Lcom/mojang/blaze3d/platform/Window;)V"))
    private void questaddons$flushInsideSplitClip(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if (SplitView.clipsQuestPanel((Panel) (Object) this)) {
            graphics.flush();
        }
    }
}
