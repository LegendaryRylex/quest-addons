package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.GuiHelper;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.ChapterGroup;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.QuestShape;
import dev.rylex.questaddons.mixin.QuestScreenAccessor;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class DependencyHighlight {
    private static final long PULSE_MILLIS = 1200L;

    @Nullable
    private static FloatingQuestPanel owner;

    private static long sourceId;
    private static DependencyPanels.Side sourceSide = DependencyPanels.Side.DEPENDENCIES;
    private static Targets pinned = Targets.NONE;

    @Nullable
    private static QuestScreen flashScreen;

    private static long flashUntil;
    private static Targets flash = Targets.NONE;

    private DependencyHighlight() {}

    public static void toggle(ViewQuestPanel panel, DependencyPanels.Side side) {
        Quest quest = panel.getViewedQuest();
        if (quest == null) {
            return;
        }

        if (panel instanceof FloatingQuestPanel floating) {
            if (owner == floating && sourceId == quest.id && sourceSide == side) {
                clearPinned();
            } else {
                show(floating, side);
            }
        } else {
            QuestWindows.popOutForHighlight(panel, side);
        }
    }

    public static boolean isActive(ViewQuestPanel panel, DependencyPanels.Side side) {
        return owner == panel && sourceSide == side && isLive();
    }

    static void show(FloatingQuestPanel panel, DependencyPanels.Side side) {
        Quest quest = panel.getViewedQuest();
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (quest == null || file == null) {
            return;
        }

        owner = panel;
        sourceId = quest.id;
        sourceSide = side;
        pinned = Targets.of(quest, file, side);
    }

    public static void flash(QuestScreen screen, Quest quest) {
        if (!QuestAddonsConfig.LINK_HIGHLIGHT.get()) {
            return;
        }

        flashScreen = screen;
        flashUntil = System.currentTimeMillis() + (long) (QuestAddonsConfig.LINK_HIGHLIGHT_SECONDS.get() * 1000D);
        flash = new Targets(Set.of(quest.id), Set.of(quest.getChapter()));
    }

    public static boolean isQuest(QuestScreen screen, Quest quest) {
        return (isPinnedOn(screen) && pinned.questIds().contains(quest.id))
                || (isFlashOn(screen) && flash.questIds().contains(quest.id));
    }

    public static boolean isChapter(QuestScreen screen, Chapter chapter) {
        boolean marked = (isPinnedOn(screen) && pinned.chapters().contains(chapter))
                || (isFlashOn(screen) && flash.chapters().contains(chapter));
        return marked && !isSelected(screen, chapter);
    }

    public static boolean isCollapsedGroup(QuestScreen screen, ChapterGroup group) {
        if (!group.isGuiCollapsed()) {
            return false;
        }

        return (isPinnedOn(screen) && hasInGroup(screen, pinned.chapters(), group))
                || (isFlashOn(screen) && hasInGroup(screen, flash.chapters(), group));
    }

    public static boolean hasOtherChapter(QuestScreen screen) {
        return (isPinnedOn(screen) && hasUnselected(screen, pinned.chapters()))
                || (isFlashOn(screen) && hasUnselected(screen, flash.chapters()));
    }

    public static void outlineQuest(GuiGraphicsExtractor graphics, Quest quest, int x, int y, int w, int h) {
        QuestShape shape = QuestShape.get(quest.getShape());
        if (!shape.shouldDraw()) {
            outlineAround(graphics, quest, x, y, w, h);
            return;
        }

        ImageIcon outline = shape.getOutline().withColor(pulse(quest));
        int grow = Math.max(1, w / 16);
        IconHelper.renderIcon(outline, graphics, x - grow, y - grow, w + grow * 2, h + grow * 2);
        IconHelper.renderIcon(outline, graphics, x - grow * 2, y - grow * 2, w + grow * 4, h + grow * 4);
    }

    public static void outlineAround(
            GuiGraphicsExtractor graphics, @Nullable QuestObjectBase object, int x, int y, int w, int h) {
        Color4I colour = pulse(object);
        GuiHelper.drawHollowRect(graphics, x - 1, y - 1, w + 2, h + 2, colour, false);
        GuiHelper.drawHollowRect(graphics, x - 2, y - 2, w + 4, h + 4, colour, false);
    }

    public static void outlineInside(
            GuiGraphicsExtractor graphics, QuestObjectBase object, int x, int y, int w, int h) {
        Color4I colour = pulse(object);
        GuiHelper.drawHollowRect(graphics, x, y, w, h, colour, false);
        GuiHelper.drawHollowRect(graphics, x + 1, y + 1, w - 2, h - 2, colour, false);
    }

    private static Color4I pulse(@Nullable QuestObjectBase object) {
        Color4I colour = QuestAddonsTheme.DEPENDENCY_HIGHLIGHT_COLOR.get(object);
        double speed = QuestAddonsTheme.DEPENDENCY_HIGHLIGHT_SPEED.get(object);
        if (speed <= 0D) {
            return colour;
        }

        long period = Math.max(1L, (long) (PULSE_MILLIS / speed));
        float phase = (System.currentTimeMillis() % period) / (float) period;
        float wave = (Mth.sin(phase * Mth.TWO_PI) + 1F) / 2F;
        return colour.withAlpha((int) (colour.alphai() * (110 + 145 * wave) / 255F));
    }

    private static boolean isPinnedOn(QuestScreen screen) {
        return owner != null && owner.questScreen() == screen && isLive();
    }

    private static boolean isFlashOn(QuestScreen screen) {
        if (flashScreen == null) {
            return false;
        }
        if (System.currentTimeMillis() >= flashUntil) {
            clearFlash();
            return false;
        }
        return flashScreen == screen;
    }

    private static boolean isLive() {
        if (owner == null) {
            return false;
        }

        Quest quest = owner.getViewedQuest();
        if (owner.isClosed() || quest == null || quest.id != sourceId) {
            clearPinned();
            return false;
        }
        return true;
    }

    private static boolean hasInGroup(QuestScreen screen, Set<Chapter> chapters, ChapterGroup group) {
        for (Chapter chapter : chapters) {
            if (chapter.getGroup() == group && !isSelected(screen, chapter)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasUnselected(QuestScreen screen, Set<Chapter> chapters) {
        for (Chapter chapter : chapters) {
            if (!isSelected(screen, chapter)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSelected(QuestScreen screen, Chapter chapter) {
        return ((QuestScreenAccessor) screen).questaddons$selectedChapter() == chapter;
    }

    private static void clearPinned() {
        owner = null;
        sourceId = 0L;
        pinned = Targets.NONE;
    }

    private static void clearFlash() {
        flashScreen = null;
        flashUntil = 0L;
        flash = Targets.NONE;
    }

    static void clear() {
        clearPinned();
        clearFlash();
    }

    private record Targets(Set<Long> questIds, Set<Chapter> chapters) {
        static final Targets NONE = new Targets(Set.of(), Set.of());

        static Targets of(Quest quest, ClientQuestFile file, DependencyPanels.Side side) {
            Set<Long> quests = new HashSet<>();
            Set<Chapter> containing = new HashSet<>();
            side.objects(quest).forEach(dependency -> {
                if (!file.canEdit() && !dependency.isSearchable(file.selfTeamData)) {
                    return;
                }
                if (dependency instanceof Quest dependencyQuest) {
                    quests.add(dependencyQuest.id);
                    containing.add(dependencyQuest.getChapter());
                } else if (dependency instanceof Chapter chapter) {
                    containing.add(chapter);
                }
            });
            return new Targets(quests, containing);
        }
    }
}
