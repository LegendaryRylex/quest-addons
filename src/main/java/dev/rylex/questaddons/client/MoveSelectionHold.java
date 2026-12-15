package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import org.jetbrains.annotations.Nullable;

public final class MoveSelectionHold {
    @Nullable
    private static QuestScreen owner;

    private MoveSelectionHold() {}

    public static void begin(QuestScreen screen) {
        owner = screen;
    }

    public static boolean releasedWhileMoving(QuestScreen screen, boolean moving) {
        if (owner != screen || (moving && QuestAddonsKeys.isMoveSelectionHeld())) {
            return false;
        }
        owner = null;
        return moving;
    }
}
