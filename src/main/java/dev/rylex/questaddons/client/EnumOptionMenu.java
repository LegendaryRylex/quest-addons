package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.EnumConfig;
import dev.ftb.mods.ftblibrary.config.Tristate;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftblibrary.ui.Widget;
import java.util.ArrayList;
import java.util.List;

public final class EnumOptionMenu {
    private static final int SEARCH_SCREEN_THRESHOLD = 16;

    private EnumOptionMenu() {}

    public interface PickCallback extends ConfigCallback {}

    public static <E> boolean tryOpen(EnumConfig<E> config, Widget anchor, ConfigCallback callback) {
        if (config.nameMap == Tristate.NAME_MAP
                || config.nameMap.values.size() > SEARCH_SCREEN_THRESHOLD
                || BaseScreen.isCtrlKeyDown()
                || config.getValue() == null
                || !config.getCanEdit()) {
            return false;
        }
        List<ContextMenuItem> options = new ArrayList<>();
        for (E option : config.nameMap) {
            options.add(new ContextMenuItem(
                    config.nameMap.getDisplayName(option),
                    option.equals(config.getValue()) ? Icons.CHECK : Icon.empty(),
                    button -> callback.save(config.setCurrentValue(option) || callback instanceof PickCallback)));
        }
        OptionMenu.openBelow(anchor, options);
        return true;
    }
}
