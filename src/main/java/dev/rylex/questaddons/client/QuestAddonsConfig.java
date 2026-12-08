package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.manager.ConfigManager;
import dev.ftb.mods.ftblibrary.snbt.config.BooleanValue;
import dev.ftb.mods.ftblibrary.snbt.config.DoubleValue;
import dev.ftb.mods.ftblibrary.snbt.config.SNBTConfig;
import dev.ftb.mods.ftbquests.client.FTBQuestsClientConfig;

public final class QuestAddonsConfig {
    private static final SNBTConfig GROUP = FTBQuestsClientConfig.CONFIG.addGroup("questaddons", 5);
    public static final BooleanValue SEARCH_BAR_EXPANDED = GROUP.addBoolean("search_bar_expanded", true);
    public static final BooleanValue LINK_HIGHLIGHT = GROUP.addBoolean("link_highlight", true);
    public static final DoubleValue LINK_HIGHLIGHT_SECONDS = GROUP.addDouble("link_highlight_seconds", 3D, 0.5D, 60D);
    private static final BooleanValue KEYBIND_TOAST_SHOWN =
            GROUP.addBoolean("keybind_toast_shown", false).fromFileOnly();

    private QuestAddonsConfig() {}

    public static void init() {}

    public static boolean claimKeybindToast() {
        return claim(KEYBIND_TOAST_SHOWN);
    }

    private static boolean claim(BooleanValue flag) {
        if (flag.get()) {
            return false;
        }
        flag.set(true);
        ConfigManager.getInstance().save(FTBQuestsClientConfig.KEY);
        return true;
    }
}
