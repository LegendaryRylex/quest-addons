package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.theme.ColorMath;
import dev.rylex.questaddons.client.theme.IconSpec;
import dev.rylex.questaddons.client.theme.ThemeDocument;
import dev.rylex.questaddons.client.theme.ThemeFileMerge;
import org.junit.jupiter.api.Test;

class ThemeEditorModelTest {
    @Test
    void documentReadsTheThemeFileFormat() {
        ThemeDocument document = ThemeDocument.parse("""
                // comment
                [*]
                text_color:   #FFFFFF
                # not a property
                [ 1C63D973F178FD60 ]
                background: ftb:textures/bg.png; color=#F5FFFFFF
                empty:
                """);
        assertEquals("#FFFFFF", document.get("*", "text_color"));
        assertEquals("ftb:textures/bg.png; color=#F5FFFFFF", document.get("1C63D973F178FD60", "background"));
        assertNull(document.get("1C63D973F178FD60", "empty"));
        assertEquals(2, document.size());
    }

    @Test
    void documentWritesAllSectionFirstAndRoundTrips() {
        ThemeDocument document = new ThemeDocument();
        document.set("#standard", "widget_border", "#CCFFFFFF");
        document.set("*", "text_color", "white");
        String text = document.text();
        assertTrue(text.startsWith("[*]\ntext_color: white\n\n[#standard]"));
        assertEquals(document, ThemeDocument.parse(text));
    }

    @Test
    void blankValueRemovesAndDropsEmptySections() {
        ThemeDocument document = new ThemeDocument();
        document.set("*", "text_color", "white");
        document.set("*", "text_color", " ");
        assertTrue(document.isEmpty());
        assertFalse(document.has("*", "text_color"));
    }

    @Test
    void iconSpecKeepsLayersAndFlags() {
        String raw = "hollow_rectangle:{{widget_border}}; round_edges + {{background}}; color=#B4B4B4; padding=1";
        IconSpec spec = IconSpec.parse(raw);
        assertEquals(2, spec.layers().size());
        assertTrue(spec.layers().get(0).flag("round_edges"));
        assertEquals("#B4B4B4", spec.layers().get(1).prop("color"));
        assertEquals(raw, spec.text());
        spec.move(1, -1);
        assertEquals("{{background}}", spec.layers().get(0).base());
    }

    @Test
    void mergeReplacesValuesInPlaceAndKeepsComments() {
        String original = """
                // Default Settings
                [#standard]
                widget_border:   #CCFFFFFF
                text_color: white

                // Welcome Chapter
                [1C63D973F178FD60]
                background: ftb:textures/a.png
                """;
        ThemeDocument changes = new ThemeDocument();
        changes.set("#standard", "widget_border", "#FF000000");
        changes.set("#standard", "hover_text_color", "#FFFF00");
        changes.set("*", "quest_spacing", "1.5");
        String merged = ThemeFileMerge.merge(original, changes);
        assertEquals("""
                // Default Settings
                [#standard]
                widget_border:   #FF000000
                text_color: white
                hover_text_color: #FFFF00

                // Welcome Chapter
                [1C63D973F178FD60]
                background: ftb:textures/a.png

                [*]
                quest_spacing: 1.5
                """, merged);
    }

    @Test
    void mergeKeepsWindowsLineEndings() {
        ThemeDocument changes = new ThemeDocument();
        changes.set("*", "text_color", "red");
        assertEquals("[*]\r\ntext_color: red\r\n", ThemeFileMerge.merge("[*]\r\ntext_color: white\r\n", changes));
    }

    @Test
    void colourMathRoundTripsAndMeasuresContrast() {
        int colour = 0xC856FF56;
        float[] hsv = ColorMath.toHsv(colour);
        assertEquals(colour, ColorMath.fromHsv(hsv[0], hsv[1], hsv[2], ColorMath.alpha(colour)));
        assertEquals("#C856FF56", ColorMath.hex(colour));
        assertEquals("#1B1D1E", ColorMath.hex(0xFF1B1D1E));
        assertEquals(21.0, ColorMath.contrast(0xFFFFFFFF, 0xFF000000), 0.01);
        assertEquals(1.0, ColorMath.contrast(0xFF777777, 0xFF777777), 0.01);
        assertEquals(0xFF808080, ColorMath.over(0x80FFFFFF, 0xFF000000));
    }
}
