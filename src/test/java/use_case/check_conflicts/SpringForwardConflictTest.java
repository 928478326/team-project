package use_case.check_conflicts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import entity.TimeWindow;

/** Regression tests for recurring class times on Toronto's spring clock-change date. */
class SpringForwardConflictTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final String OWNER = "student";
    private static final String TARGET = "target";
    private static final String PARTIAL = "CSC207H1F LEC0101 | SUNDAY | 02:30 | 03:30 | 2027-03-01 | 2027-03-31";
    private static final Instant AFTERNOON = Instant.parse("2027-03-14T20:00:00Z");
    private static final Instant THREE_FIFTEEN = Instant.parse("2027-03-14T07:15:00Z");

    @Test
    void unrelatedAfternoonEventStillReceivesSuccessfulCheck() {
        final RecordingOutput result = evaluate(AFTERNOON, PARTIAL);
        assertEquals("", result.error);
        assertTrue(result.success.getConflicts().isEmpty());
    }

    @Test
    void remainingRealPartOfClassStillConflicts() {
        final RecordingOutput result = evaluate(THREE_FIFTEEN, PARTIAL);
        assertEquals("", result.error);
        assertEquals(1, result.success.getConflicts().size());
    }

    @Test
    void classEntirelyInSkippedHourHasNoOccurrence() {
        final String missing = PARTIAL.replace("03:30", "02:45");
        final RecordingOutput result = evaluate(THREE_FIFTEEN, missing);
        assertEquals("", result.error);
        assertTrue(result.success.getConflicts().isEmpty());
    }

    private static RecordingOutput evaluate(Instant start, String text) {
        final RecordingOutput output = new RecordingOutput();
        final ConflictEvent target = new ConflictEvent(TARGET, "Activity", new TimeWindow(start, null));
        final CourseTimeSource classes = userId -> {
            assertEquals(OWNER, userId);
            return text;
        };
        new CheckConflictsInteractor(new EventSource(target), classes, output, TORONTO)
                .execute(new CheckConflictsInputData(OWNER, TARGET));
        return output;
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
        private final ConflictEvent target;

        private EventSource(ConflictEvent target) {
            this.target = target;
        }

        @Override
        public Optional<ConflictEvent> findTarget(String eventId) {
            return Optional.of(target);
        }

        @Override
        public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent event) {
            return List.of();
        }
    }
}
