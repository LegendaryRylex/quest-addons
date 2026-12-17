package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.util.NameMap;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.QuestShape;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ShapePicker {
    private static final String DEFAULT_SHAPE = "default";
    private static final String NO_SHAPE = "none";
    private static final int Z = 300;

    private ShapePicker() {}

    public static boolean lists(NameMap<?> names) {
        return names == QuestShape.idMap || names == QuestShape.idMapWithDefault;
    }

    public static void open(
            Widget anchor, NameMap<String> names, String current, boolean forQuest, Consumer<String> picked) {
        List<DesignPicker.Entry> entries = new ArrayList<>();
        List<String> ids = new ArrayList<>(names.values);
        ids.sort(Comparator.comparing((String id) -> !id.equals(DEFAULT_SHAPE))
                .thenComparing(id -> !id.equals(NO_SHAPE))
                .thenComparing(id -> names.getDisplayName(id).getString()));
        for (String id : ids) {
            QuestShape shape = QuestShape.get(id.equals(DEFAULT_SHAPE) ? fallback(forQuest) : id);
            entries.add(new DesignPicker.Entry(
                    names.getDisplayName(id),
                    "",
                    Icon.empty(),
                    new Preview(shape),
                    id.equals(current),
                    () -> picked.accept(id)));
        }
        DesignPicker.open(anchor, entries, DesignPicker.Style.SHAPES, Z);
    }

    private static String fallback(boolean forQuest) {
        ClientQuestFile file = ClientQuestFile.exists() ? ClientQuestFile.getInstance() : null;
        if (file == null) {
            return "";
        }
        return file.getQuestScreen()
                .filter(screen -> forQuest)
                .flatMap(QuestScreen::getSelectedChapter)
                .map(Chapter::getDefaultQuestShape)
                .orElseGet(file::getDefaultQuestShape);
    }

    private record Preview(QuestShape shape) implements DesignPicker.Preview {
        private static final int SIZE = 32;
        private static final Color4I BACKGROUND = Color4I.WHITE.withAlpha(150);

        @Override
        public int height() {
            return SIZE;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
            if (shape.shouldDraw()) {
                IconHelper.renderIcon(shape.getShape().withColor(Color4I.DARK_GRAY), graphics, x, y, w, h);
                IconHelper.renderIcon(shape.getBackground().withColor(BACKGROUND), graphics, x, y, w, h);
                IconHelper.renderIcon(shape.getOutline().withColor(Color4I.WHITE), graphics, x, y, w, h);
            }
        }
    }
}
