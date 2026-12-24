package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Quest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = QuestScreen.class, remap = false)
public abstract class QuestScreenHistoryMixin {
    @WrapOperation(
            method = "onBack",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;viewQuest(Ldev/ftb/mods/ftbquests/quest/Quest;Z)V"))
    private void questaddons$showPreviousQuestOnMap(
            QuestScreen screen, Quest quest, boolean addToHistory, Operation<Void> original) {
        screen.selectChapter(quest.getChapter());
        original.call(screen, quest, addToHistory);
        screen.questPanel.scrollTo(quest.getX() + 0.5, quest.getY() + 0.5);
    }
}
