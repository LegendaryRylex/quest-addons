package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Quest;
import java.util.OptionalInt;
import org.jetbrains.annotations.Nullable;

public final class QuestWidth {
    private static final int TEXT_INSET = 6;

    private QuestWidth() {}

    public static OptionalInt description() {
        if (!ClientQuestFile.exists()) {
            return OptionalInt.empty();
        }
        return ClientQuestFile.getInstance()
                .getQuestScreen()
                .map(screen -> description(screen.viewQuestPanel.getViewedQuest()))
                .orElse(OptionalInt.empty());
    }

    public static OptionalInt description(@Nullable Quest quest) {
        if (quest == null || !ClientQuestFile.exists()) {
            return OptionalInt.empty();
        }
        return ClientQuestFile.getInstance()
                .getQuestScreen()
                .map(screen -> screen.viewQuestPanel)
                .filter(panel -> panel.getViewedQuest() == quest && panel.width > TEXT_INSET)
                .map(ViewQuestPanel::getWidth)
                .map(width -> OptionalInt.of(width - TEXT_INSET))
                .orElse(OptionalInt.empty());
    }
}
