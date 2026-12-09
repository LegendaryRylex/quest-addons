package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftbquests.client.gui.quests.OtherButtonsPanelBottom;
import dev.ftb.mods.ftbquests.client.gui.quests.OtherButtonsPanelTop;
import dev.rylex.questaddons.client.SplitView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
        value = {OtherButtonsPanelTop.class, OtherButtonsPanelBottom.class},
        remap = false)
public abstract class OtherButtonsPanelSplitMixin {
    @Inject(method = "alignWidgets", at = @At("TAIL"))
    private void questaddons$keepSidebarOutsideSplit(CallbackInfo ci) {
        SplitView.placeSidebarPanel((Panel) (Object) this, (Object) this instanceof OtherButtonsPanelBottom);
    }
}
