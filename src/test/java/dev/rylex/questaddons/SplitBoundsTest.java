package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.rylex.questaddons.client.SplitBounds;
import org.junit.jupiter.api.Test;

class SplitBoundsTest {
    @Test
    void keepsThePositionWhenBothSidesFit() {
        assertEquals(240, SplitBounds.clamp(480, 240, 60, 4));
    }

    @Test
    void leavesRoomForTheOtherSide() {
        assertEquals(416, SplitBounds.clamp(480, 470, 60, 4));
    }

    @Test
    void neverGoesBelowTheMinimumOnAShortAxis() {
        assertEquals(60, SplitBounds.clamp(120, 60, 60, 4));
    }

    @Test
    void staysAtTheMinimumWhenALargeFractionMeetsAShortAxis() {
        assertEquals(60, SplitBounds.clamp(100, 80, 60, 4));
    }
}
