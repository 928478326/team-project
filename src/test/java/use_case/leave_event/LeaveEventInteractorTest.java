package use_case.leave_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import entity.Community;
import entity.Event;
import use_case.leave_event.LeaveEventDataAccessInterface.LeaveAttemptResult;
import use_case.leave_event.LeaveEventDataAccessInterface.Outcome;

class LeaveEventInteractorTest {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final Instant STARTS_AT = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant();
    private static final String EVENT_ID = "e-review";
    private static final String ORGANIZER = "u-james";
    private static final String STUDENT = "u-gracie";
    private static final String LEFT = "You left CSC207 Review. Your spot is open for someone else.";

    private final FakeEvents events = new FakeEvents();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final RecordingNotifier notifier = new RecordingNotifier();

    LeaveEventInteractorTest() {
        events.put(new Event(EVENT_ID, Community.STUDY_ID, ORGANIZER, "CSC207 Review", "", 2, STARTS_AT));
        events.join(STUDENT, EVENT_ID);
    }

    private LeaveEventInteractor interactorAt(Instant now) {
        return new LeaveEventInteractor(events, presenter, notifier, Clock.fixed(now, TORONTO));
    }

    @Test
    void leavingFreesTheSpotAndTellsTheOrganizerAndEveryoneStillGoing() {
        events.join("u-henry", EVENT_ID);

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertNull(presenter.error);
        assertEquals(EVENT_ID, presenter.success.getEventId());
        assertEquals("CSC207 Review", presenter.success.getTitle());
        assertEquals(LEFT, presenter.success.getMessage());
        assertFalse(events.hasJoined(STUDENT, EVENT_ID));
        assertEquals(List.of(STUDENT + " -> [u-james, u-henry]"), notifier.leavers);
        assertEquals(EVENT_ID, notifier.event.getEventId());
    }

    @Test
    void theOrganizerCannotLeaveTheirOwnEvent() {
        events.join(ORGANIZER, EVENT_ID);

        interactorAt(NOW).execute(new LeaveEventInputData(ORGANIZER, EVENT_ID));

        assertNull(presenter.success);
        assertEquals("You are organizing this event, so you cannot leave it. Cancel the event instead.",
                presenter.error);
        assertTrue(events.hasJoined(ORGANIZER, EVENT_ID));
        assertTrue(notifier.leavers.isEmpty());
    }

    @Test
    void aStudentWhoNeverJoinedIsTold() {
        interactorAt(NOW).execute(new LeaveEventInputData("u-henry", EVENT_ID));

        assertNull(presenter.success);
        assertEquals("You have not joined this event.", presenter.error);
        assertTrue(notifier.leavers.isEmpty());
    }

    @Test
    void aCancelledEventCannotBeLeft() {
        events.put(events.find(EVENT_ID).cancel());

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertEquals("This event was cancelled.", presenter.error);
        assertTrue(events.hasJoined(STUDENT, EVENT_ID));
    }

    @Test
    void leavingClosesWhenTheEventStarts() {
        interactorAt(STARTS_AT).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertNull(presenter.success);
        assertTrue(presenter.error.contains("already started"));
        assertTrue(events.hasJoined(STUDENT, EVENT_ID));
    }

    @Test
    void aCancellationSavedFirstKeepsTheStudentOnTheRoster() {
        events.beforeLeave = () -> events.put(events.find(EVENT_ID).cancel());

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertNull(presenter.success);
        assertEquals("This event was cancelled.", presenter.error);
        assertTrue(events.hasJoined(STUDENT, EVENT_ID));
        assertTrue(notifier.leavers.isEmpty());
    }

    @Test
    void theOrganizerIsToldAboutTheEventAsStoredWhenTheStudentLeft() {
        final Event moved = events.find(EVENT_ID).withDetails("Final review", "", 2, STARTS_AT.plusSeconds(3600),
                STARTS_AT.plusSeconds(7200));
        events.beforeLeave = () -> events.put(moved);

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertEquals("Final review", presenter.success.getTitle());
        assertEquals(moved.getStartsAt(), notifier.event.getStartsAt());
        assertFalse(events.hasJoined(STUDENT, EVENT_ID));
    }

    @Test
    void anUnknownEventIsRejected() {
        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, "e-missing"));

        assertEquals("This event no longer exists.", presenter.error);
    }

    @ParameterizedTest
    @CsvSource({"'', e-review", "u-gracie, ''", "'   ', e-review"})
    void missingIdsAreRejectedBeforeTouchingStorage(String userId, String eventId) {
        interactorAt(NOW).execute(new LeaveEventInputData(userId, eventId));

        assertNull(presenter.success);
        assertNotNull(presenter.error);
        assertTrue(events.hasJoined(STUDENT, EVENT_ID));
    }

    @Test
    void aStorageFailureIsReportedToTheStudent() {
        events.failing = true;

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertNull(presenter.success);
        assertEquals("Could not leave the event. Please try again.", presenter.error);
    }

    @Test
    void aFailedNoticeStillReportsTheLeave() {
        notifier.failing = true;

        interactorAt(NOW).execute(new LeaveEventInputData(STUDENT, EVENT_ID));

        assertNull(presenter.error);
        assertEquals(LEFT + " Could not notify the others going, so please let them know directly.",
                presenter.success.getMessage());
        assertFalse(events.hasJoined(STUDENT, EVENT_ID));
    }

    /**
     * In-memory events and participations for this use case only.
     *
     * <p>{@code beforeLeave} runs inside the atomic step before anything is checked, so a test can
     * let another request act at the same moment.
     */
    private static final class FakeEvents implements LeaveEventDataAccessInterface {
        private final Map<String, Event> byId = new HashMap<>();
        private final Set<String> participations = new LinkedHashSet<>();
        private Runnable beforeLeave = () -> { };
        private boolean failing;

        void put(Event event) {
            byId.put(event.getEventId(), event);
        }

        Event find(String eventId) {
            return byId.get(eventId);
        }

        void join(String userId, String eventId) {
            participations.add(userId + "|" + eventId);
        }

        boolean hasJoined(String userId, String eventId) {
            return participations.contains(userId + "|" + eventId);
        }

        @Override
        public LeaveAttemptResult leaveAtomically(String userId, String eventId, Instant now) {
            if (failing) {
                throw new IllegalStateException("database is locked");
            }
            final Runnable interleaved = beforeLeave;
            beforeLeave = () -> { };
            interleaved.run();
            final Event event = byId.get(eventId);
            final Outcome outcome;
            if (event == null) {
                outcome = Outcome.EVENT_NOT_FOUND;
            }
            else if (event.isCancelled()) {
                outcome = Outcome.CANCELLED;
            }
            else if (event.hasStartedAt(now)) {
                outcome = Outcome.ALREADY_STARTED;
            }
            else if (!participations.contains(userId + "|" + eventId)) {
                outcome = Outcome.NOT_JOINED;
            }
            else if (event.isOrganizer(userId)) {
                outcome = Outcome.ORGANIZER;
            }
            else {
                participations.remove(userId + "|" + eventId);
                outcome = Outcome.LEFT;
            }
            return new LeaveAttemptResult(outcome, event, going(eventId, outcome));
        }

        private List<String> going(String eventId, Outcome outcome) {
            List<String> going = List.of();
            if (outcome == Outcome.LEFT) {
                going = participations.stream().filter(key -> key.endsWith("|" + eventId))
                        .map(key -> key.substring(0, key.indexOf('|'))).collect(Collectors.toList());
            }
            return going;
        }
    }

    /** Captures whatever the interactor presents last. */
    private static final class RecordingPresenter implements LeaveEventOutputBoundary {
        private LeaveEventOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(LeaveEventOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
            success = null;
        }
    }

    /** Records notices, or fails like an unavailable notification store. */
    private static final class RecordingNotifier implements LeaveEventNotifier {
        private final List<String> leavers = new ArrayList<>();
        private Event event;
        private boolean failing;

        @Override
        public void participantLeft(Event leftEvent, String participantId, List<String> recipientIds) {
            if (failing) {
                throw new IllegalStateException("notifications unavailable");
            }
            event = leftEvent;
            leavers.add(participantId + " -> " + recipientIds);
        }
    }
}
