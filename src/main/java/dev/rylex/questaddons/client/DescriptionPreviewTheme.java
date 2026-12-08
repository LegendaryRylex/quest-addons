package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.quest.Quest;
import org.jetbrains.annotations.Nullable;

public final class DescriptionPreviewTheme {
    @Nullable
    private static Quest pending;

    private DescriptionPreviewTheme() {}

    public static void offer(@Nullable Quest quest) {
        pending = quest;
    }

    @Nullable
    public static Quest take() {
        Quest quest = pending;
        pending = null;
        return quest != null && quest.isValid() ? quest : null;
    }
}
