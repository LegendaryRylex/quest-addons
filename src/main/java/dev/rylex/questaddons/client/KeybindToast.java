package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class KeybindToast {
    private KeybindToast() {}

    public static void showOnce() {
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        if (file == null || !file.canEdit() || !QuestAddonsConfig.claimKeybindToast()) {
            return;
        }
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(
                        Component.translatable("ftbquests.questaddons"),
                        Icons.KEYBOARD,
                        Component.translatable("questaddons.gui.keybinds_toast")));
    }
}
