package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

class SurveyFocusTest {
    @Test
    void usesOnlyTheViewersLatestExplicitAnswerAvailableAtRankingTime() {
        final Instant now = Instant.EPOCH;
        final var answer = new MeetupSignal("a", "b", "e", now, 4, MeetAgain.YES, Focus.INTERESTS);
        final var peer = new MeetupSignal("b", "a", "e", now, 5, MeetAgain.YES, Focus.AVAILABILITY);
        final var legacy = new MeetupSignal("a", "b", "f", now, 5, MeetAgain.YES, null);
        final var later = new MeetupSignal("a", "b", "g", now.plusSeconds(1), 3, MeetAgain.UNSURE,
                Focus.NO_PREFERENCE);
        final var answers = List.of(later, legacy, answer, peer);
        assertEquals(Focus.INTERESTS, MeetupRanking.latestFocus("a", answers, now));
        assertEquals(Focus.NO_PREFERENCE, MeetupRanking.latestFocus("a", answers, later.getRatedAt()));
        assertNull(MeetupRanking.latestFocus("c", answers, now));
    }
}
