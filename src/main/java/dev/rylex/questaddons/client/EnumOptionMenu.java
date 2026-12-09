package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.client.config.Tristate;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableEnum;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import java.util.ArrayList;
import java.util.List;

public final class EnumOptionMenu {
    private static final int SEARCH_SCREEN_THRESHOLD = 16;

    private EnumOptionMenu() {}

    public static <E> boolean tryOpen(EditableEnum<E> config, Widget anchor, ConfigCallback callback) {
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
                    button -> {
                        config.updateValue(option);
                        callback.save(true);
                    }));
        }
        OptionMenu.openBelow(anchor, options);
        return true;
    }
}
