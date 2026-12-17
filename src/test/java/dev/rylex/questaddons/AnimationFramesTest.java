package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.rylex.questaddons.client.theme.AnimationFrames;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnimationFramesTest {
    @Test
    void playsEveryFrameWhenNoneAreListed() {
        AnimationFrames frames = AnimationFrames.of(List.of(), 3, 2);
        assertArrayEquals(new int[] {0, 0, 1, 1, 2, 2}, frames.order());
    }

    @Test
    void keepsTheListedOrderAndTimes() {
        AnimationFrames frames =
                AnimationFrames.of(List.of(new AnimationFrames.Frame(2, 1), new AnimationFrames.Frame(0, 3)), 3, 2);
        assertArrayEquals(new int[] {2, 0, 0, 0}, frames.order());
        assertEquals(2, frames.at(4));
    }

    @Test
    void skipsFramesTheImageDoesNotHave() {
        AnimationFrames frames =
                AnimationFrames.of(List.of(new AnimationFrames.Frame(9, 1), new AnimationFrames.Frame(1, 1)), 2, 1);
        assertArrayEquals(new int[] {1}, frames.order());
    }

    @Test
    void standsStillWithoutFrames() {
        assertEquals(1, AnimationFrames.of(List.of(), 0, 1).duration());
    }
}
