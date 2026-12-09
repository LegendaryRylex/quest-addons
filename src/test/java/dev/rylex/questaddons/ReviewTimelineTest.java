package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.review.ReviewSession;
import dev.rylex.questaddons.client.review.ReviewTimeline;
import org.junit.jupiter.api.Test;

class ReviewTimelineTest {
    @Test
    void movesOnWhenTheDelayRunsOut() {
        ReviewTimeline timeline = new ReviewTimeline(3, 2.0, 0);
        assertFalse(timeline.tick(1500, true));
        assertTrue(timeline.tick(600, true));
        assertEquals(1, timeline.index());
        assertEquals(2000, timeline.remainingMs());
    }

    @Test
    void holdsWhileTheBookIsClosedOrPaused() {
        ReviewTimeline timeline = new ReviewTimeline(3, 1.0, 0);
        assertFalse(timeline.tick(5000, false));
        timeline.pause();
        assertFalse(timeline.tick(5000, true));
        assertEquals(0, timeline.index());
        timeline.resume();
        assertTrue(timeline.tick(1000, true));
    }

    @Test
    void endsAfterTheLastQuest() {
        ReviewTimeline timeline = new ReviewTimeline(2, 1.0, 1);
        assertTrue(timeline.tick(1000, true));
        assertTrue(timeline.ended());
        assertFalse(timeline.next());
    }

    @Test
    void nextResumesAndPreviousStopsAtTheFirst() {
        ReviewTimeline timeline = new ReviewTimeline(3, 1.0, 0);
        timeline.pause();
        assertTrue(timeline.next());
        assertFalse(timeline.paused());
        assertTrue(timeline.previous());
        assertFalse(timeline.previous());
        assertEquals(0, timeline.index());
    }

    @Test
    void jumpsOnlyInsideTheList() {
        ReviewTimeline timeline = new ReviewTimeline(4, 1.0, 0);
        assertTrue(timeline.jump(3));
        assertFalse(timeline.jump(4));
        assertEquals(3, timeline.index());
    }

    @Test
    void changingTheDelayKeepsTheTimeAlreadySpent() {
        ReviewTimeline timeline = new ReviewTimeline(3, 4.0, 0);
        timeline.tick(1000, true);
        timeline.setDelay(6.0);
        assertEquals(5000, timeline.remainingMs());
        timeline.setDelay(2.0);
        assertEquals(1000, timeline.remainingMs());
        timeline.setDelay(0.0);
        assertEquals(0.5, timeline.delaySeconds());
        assertEquals(500, timeline.remainingMs());
    }

    @Test
    void startsInsideTheListWhenResumingPastTheEnd() {
        assertEquals(2, new ReviewTimeline(3, 1.0, 9).index());
    }

    @Test
    void readsPackkitSessions() {
        String json = "{\"protocol\": 1, \"id\": \"abc\", \"delay\": 1.5, \"done\": false, \"quests\": ["
                + "{\"quest\": \"0123456789ABCDEF\", \"chapter\": \"prehistoric\", \"title\": \"Leather\", \"changed\": []}]}";
        ReviewSession session = ReviewSession.parse(json).orElseThrow();
        assertEquals("abc", session.id());
        assertEquals(1.5, session.delay());
        assertEquals("Leather", session.quests().getFirst().title());
    }

    @Test
    void readsPastedIdsInOrder() {
        String pasted = "#59D6493220B6BA4B, 2cfe10f5cbb37f3c\n"
                + "    3 45B0C8A05971DAA4 the_future             Replicating with Matter\n"
                + "1234 not-an-id DEADBEEFDEADBEEF0";
        assertEquals(
                java.util.List.of("59D6493220B6BA4B", "2CFE10F5CBB37F3C", "45B0C8A05971DAA4"),
                ReviewSession.ids(pasted));
    }

    @Test
    void marksClientSessions() {
        assertTrue(ReviewSession.parse("{\"protocol\": 1, \"id\": \"a\", \"source\": \"client\"}")
                .orElseThrow()
                .local());
        assertFalse(ReviewSession.parse("{\"protocol\": 1, \"id\": \"a\"}")
                .orElseThrow()
                .local());
    }

    @Test
    void ignoresOtherProtocols() {
        assertTrue(ReviewSession.parse("{\"protocol\": 2, \"id\": \"abc\"}").isEmpty());
        assertTrue(ReviewSession.parse("{\"id\": \"abc\"}").isEmpty());
        assertTrue(ReviewSession.parse("not json").isEmpty());
    }
}
