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
}
