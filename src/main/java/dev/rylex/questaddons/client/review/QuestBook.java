package dev.rylex.questaddons.client.review;

import dev.ftb.mods.ftblibrary.client.gui.widget.IFocusableWidget;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.ScreenWrapper;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

final class QuestBook {
    enum Opened {
        SHOWN,
        NOT_READY,
        MISSING
    }

    record Resolved(List<ReviewSession.Entry> quests, List<String> missing, int ids) {}

    private QuestBook() {}

    static boolean isOpen(@Nullable Screen screen) {
        return questScreen(screen) != null;
    }

    @Nullable
    static QuestScreen questScreen(@Nullable Screen screen) {
        return screen instanceof ScreenWrapper wrapper && wrapper.getGui() instanceof QuestScreen quests
                ? quests
                : null;
    }

    static boolean typing(@Nullable Screen screen) {
        QuestScreen quests = questScreen(screen);
        return quests != null && focused(quests);
    }

    private static boolean focused(Panel panel) {
        for (Widget widget : panel.getWidgets()) {
            if (widget instanceof IFocusableWidget field && field.isFocused()) {
                return true;
            }
            if (widget instanceof Panel child && focused(child)) {
                return true;
            }
        }
        return false;
    }

    static Opened open(String hex) {
        ClientQuestFile file = ClientQuestFile.getInstance();
        Minecraft minecraft = Minecraft.getInstance();
        if (file == null || minecraft.player == null) {
            return Opened.NOT_READY;
        }
        long id;
        try {
            id = Long.parseUnsignedLong(hex, 16);
        } catch (NumberFormatException e) {
            return Opened.MISSING;
        }
        if (!(file.get(id) instanceof Quest quest)) {
            return Opened.MISSING;
        }
        QuestScreen screen = questScreen(minecraft.screen);
        if (screen != null) {
            screen.open(quest, true);
        } else {
            ClientQuestFile.openGui(quest, true);
        }
        return Opened.SHOWN;
    }

    static Resolved resolve(String text) {
        List<String> ids = ReviewSession.ids(text);
        Map<String, ReviewSession.Entry> quests = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        ClientQuestFile file = ClientQuestFile.getInstance();
        for (String hex : ids) {
            QuestObjectBase object = file == null ? null : file.get(Long.parseUnsignedLong(hex, 16));
            if (object instanceof Quest quest) {
                quests.putIfAbsent(hex, entry(quest));
            } else if (object instanceof Chapter chapter) {
                for (Quest quest : chapter.getQuests()) {
                    quests.putIfAbsent(quest.getCodeString().toUpperCase(Locale.ROOT), entry(quest));
                }
            } else if (!missing.contains(hex)) {
                missing.add(hex);
            }
        }
        return new Resolved(List.copyOf(quests.values()), List.copyOf(missing), ids.size());
    }

    private static ReviewSession.Entry entry(Quest quest) {
        return new ReviewSession.Entry(
                quest.getCodeString().toUpperCase(Locale.ROOT),
                quest.getChapter().getTitle().getString(),
                quest.getTitle().getString());
    }
}
