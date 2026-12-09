package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftbquests.quest.theme.property.ColorProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.DoubleProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperty;

public final class QuestAddonsTheme {
    public static final ThemeProperty<Color4I> DEPENDENCY_HIGHLIGHT_COLOR =
            new ColorProperty("dependency_highlight_color") {
                private static final Color4I DEFAULT = Color4I.rgb(0xFFD54F);

                @Override
                public Color4I getDefaultValue() {
                    return DEFAULT;
                }
            };

    public static final ThemeProperty<Double> DEPENDENCY_HIGHLIGHT_SPEED =
            new DoubleProperty("dependency_highlight_speed") {
                @Override
                public Double getDefaultValue() {
                    return 1.0D;
                }
            };

    private QuestAddonsTheme() {}
}
