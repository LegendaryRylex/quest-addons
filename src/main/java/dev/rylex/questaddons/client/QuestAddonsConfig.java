package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.value.BooleanValue;
import dev.ftb.mods.ftblibrary.config.value.Config;
import dev.ftb.mods.ftblibrary.config.value.DoubleValue;
import dev.ftb.mods.ftbquests.client.FTBQuestsClientConfig;

public final class QuestAddonsConfig {
    private static final Config GROUP = FTBQuestsClientConfig.CONFIG.addGroup("questaddons", 5);
    public static final BooleanValue LIVE_PREVIEW_OPEN = GROUP.addBoolean("live_preview_open", true);
    public static final BooleanValue SEARCH_BAR_EXPANDED = GROUP.addBoolean("search_bar_expanded", true);
    public static final BooleanValue REPLACE_TRACKER = GROUP.addBoolean("replace_tracker", true);
    public static final BooleanValue LINK_HIGHLIGHT = GROUP.addBoolean("link_highlight", true);
    public static final DoubleValue LINK_HIGHLIGHT_SECONDS = GROUP.addDouble("link_highlight_seconds", 3D, 0.5D, 60D);
    public static final BooleanValue KEYBIND_HINT_SHOWN =
            GROUP.addBoolean("keybind_hint_shown", false).excludedFromGui();
    public static final BooleanValue TRACKER_HINT_SHOWN =
            GROUP.addBoolean("tracker_hint_shown", false).excludedFromGui();

    private QuestAddonsConfig() {}

    public static void init() {}
}
