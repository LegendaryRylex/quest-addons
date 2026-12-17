package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.TaskButton;
import dev.ftb.mods.ftbquests.net.EditObjectMessage;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.client.EditModeHint;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.RecipeFocusClick;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TaskButton.class, remap = false)
public abstract class TaskButtonMixin {
    @Shadow
    @Final
    Task task;

    @Shadow
    private boolean forSidePanel;

    @WrapWithCondition(
            method = "onClicked",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/quest/task/Task;onButtonClicked(Ldev/ftb/mods/ftblibrary/ui/Button;Z)V"))
    private boolean questaddons$openRecipeFocus(Task clicked, Button button, boolean canClick) {
        return !RecipeFocusClick.open(clicked, button, canClick);
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"))
    private void questaddons$recipeFocusHint(TooltipList list, CallbackInfo ci) {
        if (forSidePanel) {
            return;
        }
        TeamData data = ClientQuestFile.INSTANCE.selfTeamData;
        boolean canClick = task.isValid() && data.canStartTasks(task.getQuest()) && !data.isCompleted(task);
        RecipeFocusClick.addHint(task, list, canClick);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$toggleOptional(Key key, CallbackInfoReturnable<Boolean> cir) {
        Widget self = (Widget) (Object) this;
        if (!key.matches(QuestAddonsKeys.TOGGLE_OPTIONAL) || !self.isMouseOver()) {
            return;
        }

        ClientQuestFile file = ClientQuestFile.INSTANCE;
        if (file == null || !file.canEdit()) {
            EditModeHint.show(QuestAddonsKeys.TOGGLE_OPTIONAL);
            return;
        }

        TaskAccessor accessor = (TaskAccessor) task;
        accessor.questaddons$setOptionalTask(!accessor.questaddons$isOptionalTask());
        self.playClickSound();
        EditObjectMessage.sendToServer(task);
        cir.setReturnValue(true);
    }
}
