package data_access.in_memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Keeps future activities joinable and the completed meetup rateable for each new demo. */
class DemoEventDatesTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-08T23:30:00Z", "2027-01-01T04:45:00Z", "2027-03-14T06:30:00Z"})
    void demoOffersUpcomingActivitiesAndFeedbackOnCompletedMeetup(String launch) {
        final Instant now = Instant.parse(launch);
        final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        final var today = now.atZone(TORONTO).toLocalDate();
        final var store = InMemoryCampusBuddyStore.createSeeded(password -> "demo", clock);
        final var events = store.eventsById();
        final var review = events.get("e-csc207-review").getStartsAt().atZone(TORONTO);
        final var game = events.get("e-boardgame-night").getStartsAt().atZone(TORONTO);
        final Instant meetup = events.get("e-midterm-hotpot").getStartsAt();

        assertEquals(today.plusDays(1), review.toLocalDate());
        assertEquals(14, review.getHour());
        assertEquals(DayOfWeek.SATURDAY, game.getDayOfWeek());
        assertTrue(game.toLocalDate().isAfter(today));
        assertTrue(meetup.isBefore(now));
        assertTrue(store.participationsByKey().values().stream().allMatch(
                entry -> entry.getJoinedAt().isBefore(events.get(entry.getEventId()).getStartsAt())));
        final var rating = store.ratingsByKey().values().iterator().next();
        assertFalse(rating.getRatedAt().isBefore(meetup));
        assertFalse(rating.getRatedAt().isAfter(now));
    }
}
