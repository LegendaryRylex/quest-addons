package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.ui.IFocusableWidget;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Widget;

public final class FocusedFields {
    private FocusedFields() {}

    public static boolean any(Panel panel) {
        for (Widget widget : panel.getWidgets()) {
            if (widget instanceof IFocusableWidget field && field.isFocused()) {
                return true;
            }
            if (widget instanceof Panel child && any(child)) {
                return true;
            }
        }
        return false;
    }

    public static void blur(Panel panel) {
        for (Widget widget : panel.getWidgets()) {
            if (widget instanceof IFocusableWidget field && field.isFocused()) {
                field.setFocused(false);
            }
            if (widget instanceof Panel child) {
                blur(child);
            }
        }
    }
}
