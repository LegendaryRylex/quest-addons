package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.manager.ConfigManager;
import dev.ftb.mods.ftblibrary.config.value.BooleanValue;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Hints {
    private Hints() {}

    public static void keybinds() {
        once(QuestAddonsConfig.KEYBIND_HINT_SHOWN, "questaddons.gui.keybinds_unbound");
    }

    public static void trackerDrag() {
        once(QuestAddonsConfig.TRACKER_HINT_SHOWN, "questaddons.gui.pinned_tracker.drag_first");
    }

    private static void once(BooleanValue shown, String messageKey) {
        if (shown.get()) {
            return;
        }
        shown.set(true);
        ConfigManager.getInstance().save("ftbquests-client");
        notice(messageKey);
    }

    public static void notice(String messageKey) {
        toast(Component.translatable(messageKey));
    }

    public static void toast(Component message) {
        Minecraft.getInstance()
                .getToastManager()
                .addToast(new CustomToast(Component.translatable("ftbquests.questaddons"), Icons.INFO, message));
    }
}
