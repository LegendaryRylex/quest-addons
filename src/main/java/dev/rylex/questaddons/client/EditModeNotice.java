package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import net.minecraft.network.chat.Component;

public final class EditModeNotice {
    private static final long INTERVAL_MS = 3000L;

    private static long last;

    private EditModeNotice() {}

    public static boolean require(String nameKey) {
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file != null && file.canEdit()) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (now - last > INTERVAL_MS) {
            last = now;
            QuestScreen.displayError(
                    Component.translatable("questaddons.gui.edit_mode_needed", Component.translatable(nameKey)));
        }
        return false;
    }
}
