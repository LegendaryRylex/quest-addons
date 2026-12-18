package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.DependencyRequirement;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.rylex.questaddons.mixin.QuestAccessor;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class DependencyPanels {
    public enum Mode {
        AUTOMATIC,
        OPEN,
        CLOSED
    }

    public enum Side {
        DEPENDENCIES,
        DEPENDANTS;

        List<QuestObject> objects(Quest quest) {
            return this == DEPENDENCIES ? quest.streamDependencies().toList() : List.copyOf(quest.getDependants());
        }
    }

    public enum Filter {
        ALL,
        PENDING,
        COMPLETED;

        boolean matches(boolean satisfied) {
            return this == ALL || satisfied == (this == COMPLETED);
        }

        Filter step(boolean forward) {
            Filter[] all = values();
            return all[(ordinal() + (forward ? 1 : all.length - 1)) % all.length];
        }
    }

    private static final int GAP = 6;
    private static final int MIN_WIDTH = 110;
    private static final int MAX_WIDTH = 170;
    private static final int CHECK_INTERVAL = 10;
    private static final int MIN_HEIGHT = 60;
    private static final int SCREEN_MARGIN = 5;
    private static final Map<ViewQuestPanel, State> STATES = new WeakHashMap<>();

    private DependencyPanels() {}

    private static final class SideState {
        private Mode mode = Mode.AUTOMATIC;
        private boolean expanded;

        @Nullable
        private Filter filter;

        @Nullable
        private QuestDependencyPanel panel;

        private void reset() {
            mode = Mode.AUTOMATIC;
            filter = null;
            panel = null;
        }
    }

    private static final class State {
        private long questId;
        private int ticks;
        private final Map<Side, SideState> sides = new EnumMap<>(Side.class);

        private State() {
            for (Side side : Side.values()) {
                sides.put(side, new SideState());
            }
        }

        private SideState side(Side side) {
            return sides.get(side);
        }
    }

    private static State state(ViewQuestPanel view, Quest quest) {
        State state = STATES.computeIfAbsent(view, key -> new State());
        if (state.questId != quest.id) {
            state.questId = quest.id;
            state.sides.values().forEach(SideState::reset);
        }
        return state;
    }

    @Nullable
    private static QuestDependencyPanel panel(ViewQuestPanel view, Side side) {
        State state = STATES.get(view);
        return state == null ? null : state.side(side).panel;
    }

    public static Mode mode(ViewQuestPanel view) {
        Quest quest = view.getViewedQuest();
        return quest == null ? Mode.AUTOMATIC : state(view, quest).side(Side.DEPENDENCIES).mode;
    }

    public static void setMode(ViewQuestPanel view, Mode mode) {
        Quest quest = view.getViewedQuest();
        if (quest != null) {
            state(view, quest).side(Side.DEPENDENCIES).mode = mode;
        }
    }

    public static boolean isOpen(ViewQuestPanel view, Side side) {
        return panel(view, side) != null;
    }

    public static void toggle(ViewQuestPanel view, Side side) {
        Quest quest = view.getViewedQuest();
        if (quest == null) {
            return;
        }

        SideState state = state(view, quest).side(side);
        state.mode = state.expanded ? Mode.CLOSED : Mode.OPEN;
        state.filter = null;
        view.refreshWidgets();
        view.updateMouseOver(view.getMouseX(), view.getMouseY());
    }

    static void stepFilter(ViewQuestPanel view, Side side, boolean forward) {
        State state = STATES.get(view);
        if (state == null || state.side(side).filter == null) {
            return;
        }

        SideState sideState = state.side(side);
        sideState.filter = sideState.filter.step(forward);
        view.refreshWidgets();
        view.updateMouseOver(view.getMouseX(), view.getMouseY());
    }

    static boolean copyView(ViewQuestPanel from, ViewQuestPanel to) {
        State source = STATES.get(from);
        Quest quest = to.getViewedQuest();
        if (source == null || quest == null || source.questId != quest.id) {
            return false;
        }

        State target = state(to, quest);
        for (Side side : Side.values()) {
            target.side(side).mode = source.side(side).mode;
            target.side(side).filter = source.side(side).filter;
        }
        return true;
    }

    public static void attach(ViewQuestPanel view) {
        Quest quest = view.getViewedQuest();
        if (quest == null) {
            STATES.remove(view);
            return;
        }

        State state = state(view, quest);
        TeamData data = teamData();
        boolean fullScreen = ThemeProperties.FULL_SCREEN_QUEST.get(quest) == 1;
        boolean any = false;
        for (Side side : Side.values()) {
            SideState sideState = state.side(side);
            sideState.panel = null;
            sideState.expanded = data != null && !fullScreen && expands(quest, data, side, sideState.mode);
            any |= sideState.expanded;
        }
        view.setOnlyRenderWidgetsInside(!any);
        view.setOnlyInteractWithWidgetsInside(!any);
        if (!any) {
            return;
        }

        boolean both = state.side(Side.DEPENDENCIES).expanded && state.side(Side.DEPENDANTS).expanded;
        int room = view.getParent().width - view.width - (both ? GAP * 2 : GAP) - 10;
        int width = Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, both ? room / 2 : room));
        int maxHeight = (view.getParent().height - SCREEN_MARGIN * 2) * 2 / 3;

        int tallest = view.height;
        for (Side side : Side.values()) {
            SideState sideState = state.side(side);
            if (!sideState.expanded) {
                continue;
            }

            List<QuestObject> objects = side.objects(quest);
            if (objects.size() <= 1) {
                sideState.filter = Filter.ALL;
            } else if (sideState.filter == null) {
                sideState.filter = sideState.mode == Mode.AUTOMATIC ? Filter.PENDING : Filter.ALL;
            }
            QuestDependencyPanel panel = new QuestDependencyPanel(view, quest, side, objects, sideState.filter);
            view.add(panel);
            panel.layout(width, Math.max(MIN_HEIGHT, maxHeight));
            panel.setPos(side == Side.DEPENDENCIES ? -width - GAP : view.width + GAP, 0);
            sideState.panel = panel;
            tallest = Math.max(tallest, panel.height);
        }

        if (!(view instanceof FloatingQuestPanel)) {
            int left = leftExtent(view);
            int right = rightExtent(view);
            int parentWidth = view.getParent().width;
            int parentHeight = view.getParent().height;
            view.setPos(left + (parentWidth - view.width - left - right) / 2, (parentHeight - tallest) / 2);
        }
        place(view);
    }

    public static void place(ViewQuestPanel view) {
        State state = STATES.get(view);
        if (state == null) {
            return;
        }

        int screenHeight = view.getParent().height;
        for (SideState sideState : state.sides.values()) {
            QuestDependencyPanel panel = sideState.panel;
            if (panel == null) {
                continue;
            }

            int minY = SCREEN_MARGIN - view.posY;
            int maxY = screenHeight - SCREEN_MARGIN - panel.height - view.posY;
            panel.setPos(panel.posX, Mth.clamp(0, minY, Math.max(minY, maxY)));
        }
    }

    private static boolean expands(Quest quest, TeamData data, Side side, Mode mode) {
        if (side == Side.DEPENDANTS) {
            return mode == Mode.OPEN && !quest.getDependants().isEmpty();
        }
        return quest.hasDependencies() && (mode == Mode.OPEN || mode == Mode.AUTOMATIC && autoOpens(quest, data));
    }

    public static void tick(ViewQuestPanel view) {
        State state = STATES.get(view);
        Quest quest = view.getViewedQuest();
        if (state == null || quest == null || state.questId != quest.id || ++state.ticks % CHECK_INTERVAL != 0) {
            return;
        }

        TeamData data = teamData();
        if (data == null) {
            return;
        }

        SideState dependencies = state.side(Side.DEPENDENCIES);
        boolean stale = dependencies.mode == Mode.AUTOMATIC && dependencies.expanded != autoOpens(quest, data);
        for (SideState sideState : state.sides.values()) {
            stale |= sideState.panel != null && sideState.panel.needsRefresh();
        }
        if (stale) {
            view.refreshWidgets();
            view.updateMouseOver(view.getMouseX(), view.getMouseY());
        }
    }

    public static boolean isOver(ViewQuestPanel view, int mouseX, int mouseY) {
        for (Side side : Side.values()) {
            QuestDependencyPanel panel = panel(view, side);
            if (panel == null) {
                continue;
            }

            int x = view.getX() + panel.posX;
            int y = view.getY() + panel.posY;
            if (mouseX >= x && mouseY >= y && mouseX < x + panel.width && mouseY < y + panel.height) {
                return true;
            }
        }
        return false;
    }

    public static int leftExtent(ViewQuestPanel view) {
        QuestDependencyPanel panel = panel(view, Side.DEPENDENCIES);
        return panel == null ? 0 : panel.width + GAP;
    }

    public static int rightExtent(ViewQuestPanel view) {
        QuestDependencyPanel panel = panel(view, Side.DEPENDANTS);
        return panel == null ? 0 : panel.width + GAP;
    }

    static boolean isSatisfied(Quest quest, @Nullable TeamData data, QuestObject object, Side side) {
        if (data == null || !object.isValid()) {
            return false;
        }
        if (side == Side.DEPENDANTS) {
            return data.isCompleted(object);
        }
        return ((QuestAccessor) (Object) quest)
                        .questaddons$dependencyRequirement()
                        .needCompletion()
                ? data.isCompleted(object)
                : data.isStarted(object);
    }

    @Nullable
    public static Component requirementProgress(Quest quest, @Nullable TeamData data) {
        List<QuestObject> dependencies = quest.streamDependencies().toList();
        if (dependencies.size() <= 1) {
            return null;
        }

        DependencyRequirement requirement = ((QuestAccessor) (Object) quest).questaddons$dependencyRequirement();
        long met = dependencies.stream()
                .filter(dependency -> isSatisfied(quest, data, dependency, Side.DEPENDENCIES))
                .count();
        int total = dependencies.size();
        int needed = quest.getMinRequiredDependencies() > 0
                ? quest.getMinRequiredDependencies()
                : requirement.needOnlyOne() ? 1 : total;
        String state = requirement.needCompletion() ? "completed" : "started";
        Component text = needed == total
                ? Component.translatable("questaddons.gui.dependencies.needs_all." + state, total, met)
                : Component.translatable("questaddons.gui.dependencies.needs." + state, needed, total, met);
        return text.copy().withStyle(met >= needed ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Nullable
    public static TeamData teamData() {
        ClientQuestFile file = ClientQuestFile.getInstance();
        return file == null ? null : file.selfTeamData;
    }

    private static boolean autoOpens(Quest quest, TeamData data) {
        if (!quest.hasDependencies() || data.isCompleted(quest)) {
            return false;
        }

        List<QuestObject> dependencies = quest.streamDependencies().toList();
        long met = dependencies.stream()
                .filter(dependency -> isSatisfied(quest, data, dependency, Side.DEPENDENCIES))
                .count();
        if (quest.getMinRequiredDependencies() > 0) {
            return met < Math.min(quest.getMinRequiredDependencies(), dependencies.size());
        }
        boolean onlyOne = ((QuestAccessor) (Object) quest)
                .questaddons$dependencyRequirement()
                .needOnlyOne();
        return onlyOne ? met == 0 : met < dependencies.size();
    }
}
