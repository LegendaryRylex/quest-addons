package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.rylex.questaddons.client.DependencyHighlight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel$GotoLinkedQuestButton", remap = false)
public abstract class GotoLinkedQuestButtonMixin {
    @Shadow
    @Final
    ViewQuestPanel this$0;

    @Inject(method = "onClicked", at = @At("TAIL"))
    private void questaddons$flashArrival(MouseButton button, CallbackInfo ci) {
        Quest quest = this$0.getViewedQuest();
        if (quest != null && ((Widget) (Object) this).getGui() instanceof QuestScreen screen) {
            DependencyHighlight.flash(screen, quest);
        }
    }
}
