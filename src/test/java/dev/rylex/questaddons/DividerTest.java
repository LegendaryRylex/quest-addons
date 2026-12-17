package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.DividerColors;
import dev.rylex.questaddons.client.DividerLayout;
import dev.rylex.questaddons.client.DividerLayout.Align;
import dev.rylex.questaddons.client.DividerLayout.Segment;
import dev.rylex.questaddons.client.DividerLayout.Tile;
import dev.rylex.questaddons.client.DividerTag;
import dev.rylex.questaddons.client.ElementInsertion;
import dev.rylex.questaddons.client.LineInsertion;
import java.util.List;
import org.junit.jupiter.api.Test;

class DividerTest {
    private static DividerTag parse(String line) {
        return DividerTag.parse(line).orElseThrow();
    }

    @Test
    void plainTagIsTheDefaultLine() {
        assertEquals(DividerTag.DEFAULT, parse("{@divider}"));
        assertEquals(DividerTag.DEFAULT, parse("  { @divider }  "));
        assertEquals("{@divider}", DividerTag.DEFAULT.text());
    }

    @Test
    void argsAndDesignAreRead() {
        DividerTag divider = parse("{@divider:mypack:vine align:LEFT width:120 spacing:4}");
        assertEquals("mypack:vine", divider.design());
        assertEquals(Align.LEFT, divider.align());
        assertEquals(120, divider.width());
        assertEquals(4, divider.spacing());
        assertEquals("{@divider:mypack:vine align:left width:120 spacing:4}", divider.text());
    }

    @Test
    void bareDesignNameIsInQuestAddons() {
        DividerTag divider = parse("{@divider:dots}");
        assertEquals("questaddons:dots", divider.design());
        assertEquals("{@divider:dots}", divider.text());
    }

    @Test
    void badValuesFallBackToDefaults() {
        DividerTag divider = parse("{@divider align:up width:huge spacing:lots other:1}");
        assertEquals(DividerTag.DEFAULT, divider);
        assertEquals(DividerLayout.MAX_SPACING, parse("{@divider spacing:99}").spacing());
        assertEquals(1, parse("{@divider spacing:0}").spacing());
        assertEquals(DividerLayout.DEFAULT_WIDTH, parse("{@divider width:0}").width());
        assertEquals(DividerLayout.MAX_WIDTH, parse("{@divider width:99999}").width());
    }

    @Test
    void colourTakesNamesAndHex() {
        assertEquals(0xFFAA00, parse("{@divider color:GOLD}").color());
        assertEquals(0x12ABEF, parse("{@divider colour:#12abef}").color());
        assertEquals(0x12ABEF, parse("{@divider color:12ABEF}").color());
        assertEquals("{@divider color:gold}", parse("{@divider color:#ffaa00}").text());
        assertEquals(
                "{@divider color:#12ABEF}", parse("{@divider color:12abef}").text());
        assertEquals(DividerTag.DEFAULT, parse("{@divider color:#12345 color:mauve}"));
    }

    @Test
    void mixAndMatchArgsRoundTrip() {
        DividerTag divider = parse(
                "{@divider:diamond ruler:chain ruler_color:gray middle:none middle_color:#FF0000 flip scale:9 sections:3}");
        assertEquals("questaddons:chain", divider.rulerDesign());
        assertTrue(divider.middleDesign().isEmpty());
        assertEquals(0xAAAAAA, divider.rulerTint());
        assertEquals(0xFF0000, divider.middleTint());
        assertEquals(DividerTag.FLIP_H, divider.flip());
        assertEquals(DividerLayout.MAX_SCALE, divider.scale());
        assertEquals(3, divider.sections());
        assertEquals(
                "{@divider:diamond ruler:chain ruler_color:gray middle:none middle_color:#FF0000 flip scale:4 sections:3}",
                divider.text());
        assertEquals(divider, parse(divider.text()));
    }

    @Test
    void animateIsOnUnlessTurnedOff() {
        assertTrue(parse("{@divider:lava}").rulerAnimate());
        assertTrue(parse("{@divider:lava animate}").middleAnimate());
        assertEquals("{@divider:lava}", parse("{@divider:lava animate:true}").text());
        DividerTag still = parse("{@divider:lava animate:FALSE scale:2 left_flip}");
        assertFalse(still.rulerAnimate());
        assertFalse(still.middleAnimate());
        assertEquals("{@divider:lava scale:2 animate:false left_flip}", still.text());
        assertEquals(still, parse(still.text()));
        assertFalse(still.withWidth(80)
                .withSide(false, side -> side.withSections(2))
                .rulerAnimate());
    }

    @Test
    void rulerAndMiddleAnimateOnTheirOwn() {
        DividerTag ruler = parse("{@divider:lava ruler_animate:false}");
        assertFalse(ruler.rulerAnimate());
        assertTrue(ruler.middleAnimate());
        assertEquals("{@divider:lava ruler_animate:false}", ruler.text());
        DividerTag middle = parse("{@divider:lava animate:false ruler_animate:true}");
        assertTrue(middle.rulerAnimate());
        assertFalse(middle.middleAnimate());
        assertEquals("{@divider:lava middle_animate:false}", middle.text());
        assertEquals(
                "{@divider:lava animate:false}", middle.withRulerAnimate(false).text());
    }

    @Test
    void sidesOverrideTheSharedRuler() {
        DividerTag divider = parse(
                "{@divider:copper ruler_color:gold sections:3 left_ruler:chain left_color:aqua right_sections:2 right_flip}");
        assertEquals("questaddons:chain", divider.rulerDesign(true));
        assertEquals("questaddons:copper", divider.rulerDesign(false));
        assertEquals(0x55FFFF, divider.rulerTint(true));
        assertEquals(0xFFAA00, divider.rulerTint(false));
        assertEquals(DividerTag.SAME, divider.left().sections());
        assertEquals(2, divider.right().sections());
        assertEquals(0, divider.rulerFlip(true));
        assertEquals(DividerTag.FLIP_H, divider.rulerFlip(false));
        assertEquals(DividerTag.FLIP_H, parse("{@divider flip right_flip}").rulerFlip(true));
        assertEquals(0, parse("{@divider flip right_flip}").rulerFlip(false));
        assertEquals(DividerTag.FLIP_V, parse("{@divider flip:hv right_flip}").rulerFlip(false));
        assertEquals(
                "{@divider flip:v left_flip:hv}",
                parse("{@divider flip:vertical left_flip:both}").text());
        assertEquals(
                "{@divider:copper ruler_color:gold sections:3 left_ruler:chain left_color:aqua right_sections:2 right_flip}",
                divider.text());
        assertEquals(divider, parse(divider.text()));
        assertEquals(
                DividerTag.SAME, parse("{@divider left_sections:-4}").left().sections());
    }

    @Test
    void cursorLineIsFoundAndReplaced() {
        String text = "Intro\n{@divider:copper}\nOutro";
        int[] line = LineInsertion.bounds(text, 10);
        assertEquals("{@divider:copper}", text.substring(line[0], line[1]));
        assertArrayEquals(new int[] {0, 5}, LineInsertion.bounds(text, 0));
        assertArrayEquals(new int[] {24, 29}, LineInsertion.bounds(text, 29));
        ElementInsertion.Result result = LineInsertion.replace(text, line[0], line[1], "{@divider:gold}");
        assertEquals("Intro\n{@divider:gold}\nOutro", result.text());
        assertEquals(21, result.cursor());
    }

    @Test
    void rainbowIsAColour() {
        DividerTag divider = parse("{@divider ruler_color:rainbow left_color:Rainbow}");
        assertEquals(DividerColors.RAINBOW, divider.rulerColor());
        assertEquals(DividerColors.RAINBOW, divider.rulerTint(true));
        assertEquals("{@divider ruler_color:rainbow left_color:rainbow}", divider.text());
        assertEquals(divider, parse(divider.text()));
    }

    @Test
    void texturePathsWorkAsRulerOrMiddle() {
        DividerTag divider =
                parse("{@divider ruler:minecraft:textures/block/stone.png#0,7,16,3 middle:textures/item/Diamond.png}");
        assertEquals("minecraft:textures/block/stone.png#0,7,16,3", divider.rulerDesign());
        assertEquals(
                "minecraft:textures/item/diamond.png", divider.middleDesign().orElseThrow());
        assertArrayEquals(
                new int[] {0, 7, 16, 3},
                DividerTag.textureRegion(divider.rulerDesign()).orElseThrow());
        assertTrue(
                DividerTag.textureRegion(divider.middleDesign().orElseThrow()).isEmpty());
        assertEquals(
                "{@divider ruler:minecraft:textures/block/stone.png#0,7,16,3 middle:minecraft:textures/item/diamond.png}",
                divider.text());
        assertEquals(divider, parse(divider.text()));
        assertEquals(
                DividerTag.LINE,
                parse("{@divider left_ruler:mod:a.png#1,2,3}").left().ruler());
        assertEquals(DividerTag.LINE, parse("{@divider ruler:bad!.png}").ruler());
    }

    @Test
    void partTintFallsBackToColour() {
        DividerTag divider = parse("{@divider:braid color:gold middle:mypack:gem}");
        assertEquals(0xFFAA00, divider.rulerTint());
        assertEquals(0xFFAA00, divider.middleTint());
        assertEquals("mypack:gem", divider.middleDesign().orElseThrow());
        assertEquals("questaddons:braid", divider.rulerDesign());
    }

    @Test
    void sectionsSplitAcrossSidesByWidth() {
        List<Segment> sides = List.of(new Segment(0, 40, true), new Segment(60, 40, false));
        assertArrayEquals(new int[] {2, 2}, DividerLayout.sectionCounts(sides, 4));
        assertArrayEquals(new int[] {2, 1}, DividerLayout.sectionCounts(sides, 3));
        assertArrayEquals(new int[] {1, 1}, DividerLayout.sectionCounts(sides, 1));
        assertArrayEquals(
                new int[] {1, 3},
                DividerLayout.sectionCounts(List.of(new Segment(0, 10, true), new Segment(10, 30, false)), 4));
        assertEquals(
                List.of(new Segment(0, 3, false), new Segment(3, 3, false), new Segment(6, 4, false)),
                DividerLayout.slices(new Segment(0, 10, false), 3));
    }

    @Test
    void otherLinesAreNotDividers() {
        assertTrue(DividerTag.parse("{@pagebreak}").isEmpty());
        assertTrue(DividerTag.parse("{@dividers}").isEmpty());
        assertTrue(DividerTag.parse("text {@divider}").isEmpty());
        assertTrue(DividerTag.parse("{\"text\": \"@divider\"}").isEmpty());
    }

    @Test
    void defaultHeightMatchesTwoBlankLines() {
        assertEquals(17, DividerLayout.height(2, 1));
        assertEquals(26, DividerLayout.height(3, 1));
        assertEquals(20, DividerLayout.height(2, 20));
    }

    @Test
    void widthsAndAlignPlaceTheSpan() {
        assertEquals(
                List.of(new Segment(1, 49, true), new Segment(50, 49, false)),
                DividerLayout.place(100, Align.CENTER, DividerLayout.DEFAULT_WIDTH, 0)
                        .ruler());
        assertEquals(
                List.of(new Segment(0, 100, false)),
                DividerLayout.place(100, Align.LEFT, 100, 0).ruler());
        assertEquals(
                List.of(new Segment(75, 25, true)),
                DividerLayout.place(100, Align.RIGHT, 25, 0).ruler());
    }

    @Test
    void middleFollowsAlignAndSplitsTheRuler() {
        DividerLayout.Placement center = DividerLayout.place(100, Align.CENTER, 100, 10);
        assertEquals(new Segment(45, 10, false), center.middle());
        assertEquals(List.of(new Segment(0, 45, true), new Segment(55, 45, false)), center.ruler());

        DividerLayout.Placement left = DividerLayout.place(100, Align.LEFT, 50, 10);
        assertEquals(new Segment(0, 10, false), left.middle());
        assertEquals(List.of(new Segment(10, 40, false)), left.ruler());

        DividerLayout.Placement right = DividerLayout.place(100, Align.RIGHT, 50, 10);
        assertEquals(new Segment(90, 10, false), right.middle());
        assertEquals(List.of(new Segment(50, 40, true)), right.ruler());
    }

    @Test
    void spanNeverShrinksBelowTheMiddle() {
        DividerLayout.Placement tiny = DividerLayout.place(80, Align.CENTER, 10, 30);
        assertEquals(new Segment(25, 30, false), tiny.middle());
        assertTrue(tiny.ruler().isEmpty());
    }

    @Test
    void tilesRepeatOutwardsFromTheAnchor() {
        assertEquals(
                List.of(new Tile(0, 4, 0), new Tile(4, 4, 0), new Tile(8, 2, 0)),
                DividerLayout.tiles(new Segment(0, 10, false), 4));
        assertEquals(
                List.of(new Tile(6, 4, 0), new Tile(2, 4, 0), new Tile(0, 2, 2)),
                DividerLayout.tiles(new Segment(0, 10, true), 4));
    }

    private static ElementInsertion.Result insertLine(String marked) {
        int cursor = marked.indexOf('|');
        return LineInsertion.insert(marked.replace("|", ""), cursor, "{@divider}");
    }

    @Test
    void lineGoesUnderTheCursorLine() {
        ElementInsertion.Result result = insertLine("one t|wo\nthree");
        assertEquals("one two\n{@divider}\nthree", result.text());
        assertEquals("one two\n{@divider}".length(), result.cursor());
    }

    @Test
    void blankLineIsReplaced() {
        assertEquals("one\n{@divider}\nthree", insertLine("one\n|\nthree").text());
        assertEquals("{@divider}", insertLine("|").text());
    }
}
