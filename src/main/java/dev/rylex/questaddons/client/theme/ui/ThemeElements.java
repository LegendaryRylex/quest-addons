package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.rylex.questaddons.mixin.BaseScreenAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;

public final class ThemeElements {
    private static final String KEY = "questaddons.theme.element.";
    private static final String QUESTS = "dev.ftb.mods.ftbquests.client.gui.quests.";
    private static final String OWN = "dev.rylex.questaddons.client.";
    private static final String LIBRARY = "dev.ftb.mods.ftblibrary.client.gui.widget.";
    private static final List<String> LINES = List.of(
            "dependency_line_texture",
            "dependency_line_completed_color",
            "dependency_line_uncompleted_color",
            "dependency_line_unavailable_color",
            "dependency_line_requires_color",
            "dependency_line_required_for_color",
            "dependency_line_thickness",
            "dependency_line_selected_speed",
            "dependency_line_unselected_speed",
            "dependency_highlight_color",
            "dependency_highlight_speed");
    private static final Map<String, Element> BY_CLASS = new HashMap<>();
    private static final Map<Class<?>, Optional<Element>> CACHE = new HashMap<>();

    public record Element(String id, Set<String> keys) {
        public Component title() {
            return Component.translatable(KEY + id);
        }
    }

    public record Hit(Element element, int x, int y, int width, int height) {}

    static {
        define(
                "book",
                List.of(QUESTS + "QuestScreen"),
                List.of(
                        "background",
                        "quest_spacing",
                        "pinned_quest_size",
                        "full_screen_quest",
                        "widget_border",
                        "widget_background"));
        define(
                "map",
                List.of(QUESTS + "QuestPanel"),
                concat(List.of("background", "quest_spacing", "widget_border", "widget_background"), LINES));
        define(
                "quest",
                List.of(QUESTS + "QuestButton", QUESTS + "QuestLinkButton"),
                concat(
                        List.of(
                                "icon",
                                "quest_completed_color",
                                "quest_started_color",
                                "quest_not_started_color",
                                "quest_locked_color",
                                "check_icon",
                                "lock_icon",
                                "alert_icon",
                                "hidden_icon",
                                "pin_icon_on",
                                "link_icon",
                                "dependency_highlight_color",
                                "dependency_highlight_speed"),
                        LINES));
        define(
                "chapter_image",
                List.of(QUESTS + "ChapterImageButton"),
                List.of("edit_icon", "delete_icon", "move_up_icon"));
        define(
                "chapter",
                List.of(
                        QUESTS + "ChapterPanel$ChapterButton",
                        QUESTS + "ChapterPanel$ChapterGroupButton",
                        QUESTS + "ChapterPanel$ModpackButton",
                        QUESTS + "ChapterPanel$ListButton"),
                List.of(
                        "text_color",
                        "hover_text_color",
                        "selected_chapter_highlight_1",
                        "selected_chapter_highlight_2",
                        "chapter_panel_background",
                        "widget_border",
                        "alert_icon",
                        "close_icon",
                        "add_icon",
                        "move_up_icon",
                        "move_down_icon",
                        "pin_icon_on",
                        "pin_icon_off",
                        "icon",
                        "modpack_icon"));
        define(
                "chapter_list",
                List.of(QUESTS + "ChapterPanel", QUESTS + "ExpandChaptersButton"),
                List.of(
                        "chapter_panel_background",
                        "text_color",
                        "hover_text_color",
                        "selected_chapter_highlight_1",
                        "selected_chapter_highlight_2",
                        "widget_border",
                        "scroll_bar",
                        "scroll_bar_background"));
        define(
                "tasks",
                List.of(QUESTS + "TaskButton", QUESTS + "AddTaskButton"),
                List.of(
                        "tasks_text_color",
                        "container_slot",
                        "button",
                        "hover_button",
                        "check_icon",
                        "checkmark_task_active",
                        "checkmark_task_inactive",
                        "add_icon",
                        "edit_icon",
                        "reload_icon"));
        define(
                "rewards",
                List.of(QUESTS + "RewardButton", QUESTS + "AddRewardButton"),
                List.of(
                        "rewards_text_color",
                        "container_slot",
                        "button",
                        "hover_button",
                        "check_icon",
                        "alert_icon",
                        "add_icon"));
        define(
                "quest_window",
                List.of(
                        QUESTS + "ViewQuestPanel",
                        QUESTS + "DepSidePanel",
                        QUESTS + "ViewQuestPanel$AbstractPanelButton",
                        QUESTS + "QuestDescriptionTextField"),
                List.of(
                        "quest_view_background",
                        "quest_view_border",
                        "quest_view_title",
                        "tasks_text_color",
                        "rewards_text_color",
                        "text_color",
                        "disabled_text_color",
                        "panel",
                        "full_screen_quest",
                        "left_arrow",
                        "right_arrow",
                        "close_icon",
                        "pin_icon_on",
                        "pin_icon_off",
                        "link_icon",
                        "edit_icon",
                        "delete_icon",
                        "hidden_icon"));
        define(
                "side_buttons",
                List.of(QUESTS + "TabButton", QUESTS + "OtherButtonsPanel"),
                List.of(
                        "widget_background",
                        "button",
                        "hover_button",
                        "collect_rewards_icon",
                        "alert_icon",
                        "pin_icon_on",
                        "pin_icon_off",
                        "wiki_icon",
                        "wiki_url",
                        "guide_icon",
                        "shop_icon",
                        "emergency_items_icon",
                        "support_icon",
                        "modpack_icon",
                        "prefs_icon",
                        "settings_icon",
                        "editor_icon_on",
                        "editor_icon_off",
                        "save_icon",
                        "reload_icon",
                        "download_icon",
                        "reward_table_icon",
                        "check_icon",
                        "undo_icon",
                        "redo_icon"));
        define(
                "key_reference",
                List.of(QUESTS + "OtherButtonsPanelTop$KeyReferenceButton"),
                List.of("key_reference_background", "widget_background", "button", "hover_button"));
        define(
                "menu",
                List.of(LIBRARY + "ContextMenu", LIBRARY + "ContextButton", LIBRARY + "ContextMenu$CSeparator"),
                List.of(
                        "context_menu",
                        "text_color",
                        "hover_text_color",
                        "disabled_text_color",
                        "edit_icon",
                        "delete_icon",
                        "move_up_icon",
                        "move_down_icon",
                        "add_icon",
                        "close_icon",
                        "reload_icon",
                        "check_icon",
                        "wiki_icon"));
        define(
                "search",
                List.of(
                        OWN + "QuestSearchBar",
                        OWN + "QuestSearchOverlay",
                        OWN + "QuestSearchOverlay$SearchBox",
                        OWN + "QuestSearchOverlay$ResultRow"),
                List.of("quest_view_background", "widget_background", "widget_border", "text_color"));
        define(
                "scroll_bar",
                List.of(LIBRARY + "PanelScrollBar", LIBRARY + "ScrollBar"),
                List.of("scroll_bar", "scroll_bar_background"));
        define("text_box", List.of(LIBRARY + "TextBox"), List.of("text_box", "text_color", "disabled_text_color"));
        define(
                "button",
                List.of(LIBRARY + "Button"),
                List.of(
                        "button",
                        "hover_button",
                        "disabled_button",
                        "text_color",
                        "hover_text_color",
                        "disabled_text_color"));
    }

    private ThemeElements() {}

    private static List<String> concat(List<String> first, List<String> second) {
        List<String> joined = new ArrayList<>(first);
        joined.addAll(second);
        return joined;
    }

    private static void define(String id, List<String> classes, List<String> keys) {
        Element element = new Element(id, Set.copyOf(new LinkedHashSet<>(keys)));
        for (String name : classes) {
            BY_CLASS.put(name, element);
        }
    }

    public static Optional<Hit> find(BaseScreen gui, int mouseX, int mouseY) {
        Widget deepest = null;
        Optional<ModalPanel> modal = Optional.ofNullable(
                ((BaseScreenAccessor) gui).questaddons$modalPanels().peekFirst());
        if (modal.isPresent() && inside(modal.get(), mouseX, mouseY)) {
            deepest = deepest(modal.get(), mouseX, mouseY);
        }
        if (deepest == null && inside(gui, mouseX, mouseY)) {
            deepest = deepest(gui, mouseX, mouseY);
        }
        for (Widget widget = deepest; widget != null; widget = widget.getParent()) {
            Optional<Element> element = classify(widget);
            if (element.isPresent()) {
                return Optional.of(new Hit(element.get(), absX(widget), absY(widget), widget.width, widget.height));
            }
            if (widget instanceof BaseScreen) {
                break;
            }
        }
        return Optional.empty();
    }

    private static Widget deepest(Panel panel, int mouseX, int mouseY) {
        List<Widget> children = panel.getWidgets();
        for (int i = children.size() - 1; i >= 0; i--) {
            Widget child = children.get(i);
            if (!child.shouldDraw() || !inside(child, mouseX, mouseY)) {
                continue;
            }
            return child instanceof Panel inner ? deepest(inner, mouseX, mouseY) : child;
        }
        return panel;
    }

    private static boolean inside(Widget widget, int mouseX, int mouseY) {
        int x = absX(widget);
        int y = absY(widget);
        return mouseX >= x && mouseY >= y && mouseX < x + widget.width && mouseY < y + widget.height;
    }

    private static int absX(Widget widget) {
        Panel parent = widget.getParent();
        if (parent == null || widget instanceof BaseScreen) {
            return widget.getX();
        }
        return absX(parent) + (int) -parent.getScrollX() + widget.posX;
    }

    private static int absY(Widget widget) {
        Panel parent = widget.getParent();
        if (parent == null || widget instanceof BaseScreen) {
            return widget.getY();
        }
        return absY(parent) + (int) -parent.getScrollY() + widget.posY;
    }

    private static Optional<Element> classify(Widget widget) {
        return CACHE.computeIfAbsent(widget.getClass(), ThemeElements::lookup);
    }

    private static Optional<Element> lookup(Class<?> type) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            Element element = BY_CLASS.get(current.getName());
            if (element != null) {
                return Optional.of(element);
            }
        }
        return Optional.empty();
    }
}
