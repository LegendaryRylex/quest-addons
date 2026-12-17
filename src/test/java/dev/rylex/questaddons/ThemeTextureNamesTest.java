package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.rylex.questaddons.client.theme.ThemeValues;
import java.util.List;
import org.junit.jupiter.api.Test;

class ThemeTextureNamesTest {
    @Test
    void findsEveryLayerOnce() {
        assertEquals(
                List.of("a:gui/one.png", "b:two.png"),
                ThemeValues.textures("a:gui/one.png; tile_size=64; padding=1 + b:two.png + a:gui/one.png"));
    }

    @Test
    void leavesColoursAndVariablesAlone() {
        assertEquals(List.of(), ThemeValues.textures("hollow_rectangle:{{widget_border}}; round_edges + #FF203040"));
    }
}
