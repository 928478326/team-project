package use_case.recommend_events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.MeetupFeedback.Focus;

class ActivityPreferencesTest {
    private static final Instant START = Instant.parse("2026-12-01T15:00:00Z");
    private static final String TIMES = "TUE 10:00-11:00";

    @Test
    void aTopicAndTorontoStartTimeMustActuallyMatchTheRequestedPriority() {
        for (Focus focus : Focus.values()) {
            final var prefs = new ActivityPreferences(Set.of("study"), TIMES, focus, Map.of());
            final var both = prefs.match("study", START);
            assertTrue(both.matchesInterest());
            assertTrue(both.matchesAvailability());
            if (focus == Focus.INTERESTS || focus == Focus.AVAILABILITY) {
                assertTrue(both.matchesPriority());
            }
            else {
                assertFalse(both.matchesPriority());
            }
            final var neither = prefs.match("gaming", START.plusSeconds(3600));
            assertFalse(neither.matchesInterest());
            assertFalse(neither.matchesAvailability());
            assertFalse(neither.matchesPriority());
        }
        assertFalse(new ActivityPreferences(Set.of(), "", null, Map.of()).match("study", START).matchesPriority());
    }
}
