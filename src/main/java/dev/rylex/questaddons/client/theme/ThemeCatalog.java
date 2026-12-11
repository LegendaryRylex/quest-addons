package dev.rylex.questaddons.client.theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;

public final class ThemeCatalog {
    public enum Kind {
        COLOR,
        ICON,
        NUMBER,
        TOGGLE,
        TEXT
    }

    public enum Section {
        BACKGROUNDS("backgrounds"),
        TEXT("text"),
        WIDGETS("widgets"),
        QUESTS("quests"),
        LINES("lines"),
        ICONS("icons"),
        OTHER("other");

        private final String id;

        Section(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public Component title() {
            return Component.translatable("questaddons.theme.section." + id);
        }

        public Component tooltip() {
            return Component.translatable("questaddons.theme.section." + id + ".tooltip");
        }
    }

    public record Entry(String key, Kind kind, Section section, double min, double max, double step, boolean builtin) {
        public Component name() {
            return Component.translatableWithFallback("questaddons.theme.prop." + key, pretty(key));
        }

        public Optional<Component> tooltip() {
            String lang = "questaddons.theme.prop." + key + ".tooltip";
            return section == Section.OTHER ? Optional.empty() : Optional.of(Component.translatable(lang));
        }

        public boolean isTextColor() {
            return section == Section.TEXT;
        }
    }

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    static {
        icon(Section.BACKGROUNDS, "background");
        icon(Section.BACKGROUNDS, "chapter_panel_background");
        icon(Section.BACKGROUNDS, "quest_view_background");
        icon(Section.BACKGROUNDS, "context_menu");
        icon(Section.BACKGROUNDS, "key_reference_background");
        icon(Section.BACKGROUNDS, "panel");
        icon(Section.BACKGROUNDS, "container_slot");
        icon(Section.BACKGROUNDS, "text_box");

        color(Section.TEXT, "text_color");
        color(Section.TEXT, "hover_text_color");
        color(Section.TEXT, "disabled_text_color");
        color(Section.TEXT, "quest_view_title");
        color(Section.TEXT, "tasks_text_color");
        color(Section.TEXT, "rewards_text_color");

        color(Section.WIDGETS, "widget_border");
        color(Section.WIDGETS, "widget_background");
        icon(Section.WIDGETS, "button");
        icon(Section.WIDGETS, "hover_button");
        icon(Section.WIDGETS, "disabled_button");
        icon(Section.WIDGETS, "scroll_bar");
        icon(Section.WIDGETS, "scroll_bar_background");
        color(Section.WIDGETS, "selected_chapter_highlight_1");
        color(Section.WIDGETS, "selected_chapter_highlight_2");
        color(Section.WIDGETS, "symbol_in");
        color(Section.WIDGETS, "symbol_out");

        color(Section.QUESTS, "quest_completed_color");
        color(Section.QUESTS, "quest_started_color");
        color(Section.QUESTS, "quest_not_started_color");
        color(Section.QUESTS, "quest_locked_color");
        color(Section.QUESTS, "quest_view_border");
        number(Section.QUESTS, "quest_spacing", 0, 8, 0.05);
        number(Section.QUESTS, "pinned_quest_size", 0, 3, 0.05);
        add(new Entry("full_screen_quest", Kind.TOGGLE, Section.QUESTS, 0, 1, 1, false));

        icon(Section.LINES, "dependency_line_texture");
        color(Section.LINES, "dependency_line_completed_color");
        color(Section.LINES, "dependency_line_uncompleted_color");
        color(Section.LINES, "dependency_line_unavailable_color");
        color(Section.LINES, "dependency_line_requires_color");
        color(Section.LINES, "dependency_line_required_for_color");
        number(Section.LINES, "dependency_line_thickness", 0, 3, 0.01);
        number(Section.LINES, "dependency_line_selected_speed", 0, 1000, 0.1);
        number(Section.LINES, "dependency_line_unselected_speed", 0, 1000, 0.1);
        color(Section.LINES, "dependency_highlight_color");
        number(Section.LINES, "dependency_highlight_speed", 0, 1000, 0.1);

        icon(Section.ICONS, "icon");
        add(new Entry("check_icon", Kind.ICON, Section.ICONS, 0, 0, 0, true));
        add(new Entry("add_icon", Kind.ICON, Section.ICONS, 0, 0, 0, true));
        Arrays.asList(
                        "checkmark_task_active",
                        "checkmark_task_inactive",
                        "lock_icon",
                        "alert_icon",
                        "pin_icon_on",
                        "pin_icon_off",
                        "hidden_icon",
                        "link_icon",
                        "collect_rewards_icon",
                        "reward_table_icon",
                        "shop_icon",
                        "emergency_items_icon",
                        "guide_icon",
                        "wiki_icon",
                        "support_icon",
                        "modpack_icon",
                        "prefs_icon",
                        "settings_icon",
                        "editor_icon_on",
                        "editor_icon_off",
                        "save_icon",
                        "close_icon",
                        "edit_icon",
                        "delete_icon",
                        "reload_icon",
                        "download_icon",
                        "move_up_icon",
                        "move_down_icon",
                        "left_arrow",
                        "right_arrow",
                        "undo_icon",
                        "redo_icon")
                .forEach(key -> icon(Section.ICONS, key));
        add(new Entry("wiki_url", Kind.TEXT, Section.ICONS, 0, 0, 0, false));
    }

    private ThemeCatalog() {}

    private static void add(Entry entry) {
        ENTRIES.put(entry.key(), entry);
    }

    private static void icon(Section section, String key) {
        add(new Entry(key, Kind.ICON, section, 0, 0, 0, false));
    }

    private static void color(Section section, String key) {
        add(new Entry(key, Kind.COLOR, section, 0, 0, 0, false));
    }

    private static void number(Section section, String key, double min, double max, double step) {
        add(new Entry(key, Kind.NUMBER, section, min, max, step, false));
    }

    public static Optional<Entry> get(String key) {
        return Optional.ofNullable(ENTRIES.get(key));
    }

    public static Entry getOrOther(String key) {
        Entry known = ENTRIES.get(key);
        return known != null ? known : new Entry(key, Kind.TEXT, Section.OTHER, 0, 0, 0, false);
    }

    public static List<Entry> all() {
        return List.copyOf(ENTRIES.values());
    }

    public static List<Entry> in(Section section, Iterable<String> otherKeys) {
        if (section != Section.OTHER) {
            return ENTRIES.values().stream()
                    .filter(entry -> entry.section() == section)
                    .collect(Collectors.toList());
        }
        List<Entry> others = new ArrayList<>();
        for (String key : otherKeys) {
            if (!ENTRIES.containsKey(key)) {
                others.add(getOrOther(key));
            }
        }
        others.sort((a, b) -> a.key().compareTo(b.key()));
        return others;
    }

    public static List<Entry> colors() {
        return ENTRIES.values().stream()
                .filter(entry -> entry.kind() == Kind.COLOR)
                .toList();
    }

    public static String pretty(String key) {
        String spaced = key.replace('_', ' ');
        return spaced.isEmpty() ? key : spaced.substring(0, 1).toUpperCase(Locale.ROOT) + spaced.substring(1);
    }
}
