package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import entity.CommonUserFactory;
import entity.Community;
import entity.Event;
import use_case.check_conflicts.ConflictEvent;

class ConflictEventSourcesTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final String STUDENT = "u-conflict";
    private static final String TARGET = "e-target";

    private final InMemoryDataAccessBundle bundle = new InMemoryDataAccessBundle(Clock.fixed(NOW, TORONTO));
    private final ConflictEventSources sources = new ConflictEventSources(bundle.joinEventDataAccess(),
            bundle.viewCalendarDataAccess());

    private void join(String eventId, int day, int hour, int hours) {
        final Instant start = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, TORONTO).toInstant();
        bundle.createEventDataAccess().saveEvent(new Event(eventId, Community.STUDY_ID, "u-host", eventId, "", 4,
                start).endingAt(start.plusSeconds(hours * 3600L)));
        bundle.joinEventDataAccess().joinAtomically(STUDENT, eventId, NOW);
    }

    @Test
    void joinedEventsThatCouldOverlapAreFoundWithTheirRealEnds() {
        assertTrue(bundle.signupDataAccess().saveUser(new CommonUserFactory().create(STUDENT, "conflict", "hash")));
        join("e-day-before", 2, 23, 1);
        join("e-overnight", 3, 22, 4);
        join("e-same-night", 4, 1, 1);
        join("e-after", 4, 3, 1);
        bundle.createEventDataAccess().saveEvent(new Event(TARGET, Community.STUDY_ID, "u-host", "Target", "", 4,
                ZonedDateTime.of(2026, 12, 4, 0, 30, 0, 0, TORONTO).toInstant())
                .endingAt(ZonedDateTime.of(2026, 12, 4, 3, 0, 0, 0, TORONTO).toInstant()));

        final ConflictEvent target = sources.findTarget(TARGET).orElseThrow();
        final List<ConflictEvent> candidates = sources.findJoinedCandidates(STUDENT, target);

        assertEquals(ZonedDateTime.of(2026, 12, 4, 3, 0, 0, 0, TORONTO).toInstant(), target.getWindow().getEnd());
        assertEquals(List.of("e-overnight", "e-same-night"), candidates.stream().map(ConflictEvent::getEventId)
                .sorted().collect(Collectors.toList()));
        assertTrue(candidates.stream().allMatch(joined -> joined.getWindow().overlaps(target.getWindow())));
    }
}
