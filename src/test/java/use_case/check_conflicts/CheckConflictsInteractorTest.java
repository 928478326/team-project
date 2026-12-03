package use_case.check_conflicts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import entity.TimeWindow;

class CheckConflictsInteractorTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final String OWNER = "u-herry";
    private static final String TARGET = "target";
    private static final String LECTURE = "CSC207H1F LEC0101 | TUESDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private static final String TUTORIAL = "CSC207H1F TUT0201 | TUESDAY | 10:30 | 11:30 | 2026-09-01 | 2026-12-07";
    private static final Instant TEN = Instant.parse("2026-12-01T15:00:00Z");
    private static final Instant TEN_THIRTY = Instant.parse("2026-12-01T15:30:00Z");
    private static final Instant ELEVEN = Instant.parse("2026-12-01T16:00:00Z");
    private static final Instant NINE = Instant.parse("2026-12-01T14:00:00Z");

    @Test
    void startInsideLectureIsConfirmedEvenWithoutEventEnd() {
        final RecordingOutput result = evaluate(event(TARGET, TEN_THIRTY, null), List.of(), LECTURE);
        assertEquals(1, result.success.getConflicts().size());
        assertTrue(result.success.getConflicts().get(0).contains("LEC0101"));
        assertFalse(result.success.getLimitations().isEmpty());
    }

    @Test
    void classEndIsExclusive() {
        final RecordingOutput result = evaluate(event(TARGET, ELEVEN, null), List.of(), LECTURE);
        assertTrue(result.success.getConflicts().isEmpty());
        assertFalse(result.success.getLimitations().isEmpty());
    }

    @Test
    void knownIntervalStartingBeforeLectureCanStillOverlap() {
        final RecordingOutput result = evaluate(event(TARGET, NINE, TEN_THIRTY), List.of(), LECTURE);
        assertEquals(1, result.success.getConflicts().size());
        assertTrue(result.success.getLimitations().isEmpty());
    }

    @Test
    void adjacentKnownIntervalsDoNotOverlap() {
        final RecordingOutput result = evaluate(event(TARGET, NINE, TEN), List.of(), LECTURE);
        assertTrue(result.success.getConflicts().isEmpty());
        assertTrue(result.success.getLimitations().isEmpty());
    }

    @Test
    void listsLectureTutorialAndJoinedActivity() {
        final ConflictEvent joined = event("joined", TEN_THIRTY, null);
        final RecordingOutput result = evaluate(event(TARGET, TEN_THIRTY, null), List.of(joined),
                LECTURE + '\n' + TUTORIAL);
        assertEquals(3, result.success.getConflicts().size());
        assertTrue(result.success.getConflicts().get(1).contains("TUT0201"));
        assertTrue(result.success.getConflicts().get(2).contains("joined"));
    }

    @Test
    void ignoresTargetItself() {
        final ConflictEvent target = event(TARGET, TEN, null);
        final RecordingOutput result = evaluate(target, List.of(target), "");
        assertTrue(result.success.getConflicts().isEmpty());
    }

    @Test
    void differentStartOnlyEventsAreUncertainNotInventedConflicts() {
        final RecordingOutput result = evaluate(event(TARGET, NINE, null), List.of(event("joined", TEN, null)), "");
        assertTrue(result.success.getConflicts().isEmpty());
        assertEquals(3, result.success.getLimitations().size());
    }

    @Test
    void knownJoinedIntervalOverlapsTargetStart() {
        final ConflictEvent joined = event("joined", TEN, ELEVEN);
        final RecordingOutput result = evaluate(event(TARGET, TEN_THIRTY, null), List.of(joined), LECTURE);
        assertEquals(2, result.success.getConflicts().size());
        assertTrue(result.success.getConflicts().get(1).contains("joined"));
    }

    @Test
    void joinedIntervalEndingAtTargetStartDoesNotConflict() {
        final ConflictEvent joined = event("joined", TEN, ELEVEN);
        final RecordingOutput result = evaluate(event(TARGET, ELEVEN, null), List.of(joined), LECTURE);
        assertTrue(result.success.getConflicts().isEmpty());
    }

    @Test
    void classDateRangePreventsNextTermFalsePositive() {
        final Instant january = Instant.parse("2027-01-05T15:30:00Z");
        final RecordingOutput result = evaluate(event(TARGET, january, null), List.of(), LECTURE);
        assertTrue(result.success.getConflicts().isEmpty());
    }

    @Test
    void unavailableTargetDoesNotAuthorizeJoin() {
        final RecordingOutput result = evaluate(null, List.of(), LECTURE);
        assertFalse(result.error.isEmpty());
    }

    @Test
    void storageFailureReturnsError() {
        final RecordingOutput result = new RecordingOutput();
        final CourseTimeSource unavailable = userId -> {
            throw new IllegalStateException("offline");
        };
        new CheckConflictsInteractor(new EventSource(event(TARGET, TEN, null), List.of()), unavailable, result, TORONTO)
                .execute(new CheckConflictsInputData(OWNER, TARGET));
        assertFalse(result.error.isEmpty());
    }

    private static RecordingOutput evaluate(ConflictEvent target, List<ConflictEvent> joined, String text) {
        final RecordingOutput result = new RecordingOutput();
        final CourseTimeSource source = userId -> {
            assertEquals(OWNER, userId);
            return text;
        };
        new CheckConflictsInteractor(new EventSource(target, joined), source, result, TORONTO)
                .execute(new CheckConflictsInputData(OWNER, TARGET));
        return result;
    }

    private static ConflictEvent event(String eventId, Instant start, Instant end) {
        return new ConflictEvent(eventId, eventId, new TimeWindow(start, end));
    }

    private static final class RecordingOutput implements CheckConflictsOutputBoundary {
        private CheckConflictsOutputData success;
        private String error = "";

        @Override
        public void prepareSuccessView(CheckConflictsOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }

    private static final class EventSource implements ConflictEventSource {
        private final ConflictEvent selected;
        private final List<ConflictEvent> joined;

        EventSource(ConflictEvent selected, List<ConflictEvent> joined) {
            this.selected = selected;
            this.joined = joined;
        }

        @Override
        public Optional<ConflictEvent> findTarget(String eventId) {
            assertEquals(TARGET, eventId);
            return Optional.ofNullable(selected);
        }

        @Override
        public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target) {
            assertEquals(OWNER, userId);
            return joined;
        }
    }
}
