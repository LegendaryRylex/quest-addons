package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import java.util.List;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class MenuAnchors {
    private MenuAnchors() {}

    public static int indexOf(List<ContextMenuItem> menu, String translationKey) {
        for (int i = 0; i < menu.size(); i++) {
            if (menu.get(i).getTitle().getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals(translationKey)) {
                return i;
            }
        }
        return -1;
    }
}
