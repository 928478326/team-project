package use_case.check_conflicts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Invalid requests must fail without accessing stored events or class times. */
class InvalidConflictRequestTest {
    @Test
    void blankUserIdCannotCheckConflicts() {
        assertRejected(new CheckConflictsInputData(" ", "event"));
    }

    @Test
    void blankEventIdCannotCheckConflicts() {
        assertRejected(new CheckConflictsInputData("student", " "));
    }

    private static void assertRejected(CheckConflictsInputData input) {
        final RecordingOutput output = new RecordingOutput();
        final CourseTimeSource classes = userId -> {
            throw new AssertionError("Invalid request must not read class times.");
        };
        final CheckConflictsInteractor interactor = new CheckConflictsInteractor(
                new UnexpectedEventSource(), classes, output, ZoneId.of("America/Toronto"));
        interactor.execute(input);
        assertEquals("Sign in and choose an activity before checking conflicts.", output.error);
    }

    private static final class RecordingOutput implements CheckConflictsOutputBoundary {
        private String error;

        @Override
        public void prepareSuccessView(CheckConflictsOutputData outputData) {
            throw new AssertionError("Invalid request must not authorize a join.");
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }

    private static final class UnexpectedEventSource implements ConflictEventSource {
        @Override
        public Optional<ConflictEvent> findTarget(String eventId) {
            throw new AssertionError("Invalid request must not look up the target event.");
        }

        @Override
        public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target) {
            throw new AssertionError("Invalid request must not read joined events.");
        }
    }
}
