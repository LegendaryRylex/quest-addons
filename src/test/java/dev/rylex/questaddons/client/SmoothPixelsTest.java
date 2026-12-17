package dev.rylex.questaddons.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmoothPixelsTest {
    @Test
    void opaqueColourOnlySwapsRedAndBlue() {
        assertEquals(0xFF332211, SmoothPixels.premultipliedAbgr(0xFF112233));
    }

    @Test
    void halfAlphaHalvesTheColour() {
        assertEquals(0x80008080, SmoothPixels.premultipliedAbgr(0x80FFFF00));
    }

    @Test
    void transparentPixelsCarryNoColour() {
        assertEquals(0, SmoothPixels.premultipliedAbgr(0x00FFFFFF));
    }

    @Test
    void mipLevelsStopAtTheSmallerSide() {
        assertEquals(0, SmoothPixels.mipLevels(1, 64));
        assertEquals(2, SmoothPixels.mipLevels(512, 4));
        assertEquals(4, SmoothPixels.mipLevels(384, 384));
    }

    @Test
    void premultipliedKeepsArgbOrder() {
        assertEquals(0x80800040, SmoothPixels.premultiplied(0x80FF0080));
    }

    @Test
    void halvingAveragesEachChannelOfFourPixels() {
        int[] half = new int[1];
        SmoothPixels.halve(new int[] {0xFF000000, 0xFF0000FF, 0x00000000, 0x000000FF}, 2, half, 1);
        assertEquals(0x80000080, half[0]);
    }

    @Test
    void halvingAnOddWidthSkipsTheLastColumn() {
        int[] half = new int[1];
        SmoothPixels.halve(
                new int[] {0x04040404, 0x04040404, 0xFFFFFFFF, 0x04040404, 0x04040404, 0xFFFFFFFF}, 3, half, 1);
        assertEquals(0x04040404, half[0]);
    }
}
