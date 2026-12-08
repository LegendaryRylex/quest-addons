package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

public final class EditModeHint {
    private static final long COOLDOWN_MILLIS = 3000L;
    private static long lastShown;

    private EditModeHint() {}

    public static void show(KeyMapping key) {
        long now = System.currentTimeMillis();
        if (now - lastShown < COOLDOWN_MILLIS) {
            return;
        }
        lastShown = now;
        QuestScreen.displayError(
                Component.translatable("questaddons.gui.edit_mode_needed", Component.translatable(key.getName())));
    }
}
