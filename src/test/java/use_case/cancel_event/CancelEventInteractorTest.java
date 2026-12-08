package use_case.cancel_event;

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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import entity.Community;
import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface.CancelAttemptResult;
import use_case.cancel_event.CancelEventDataAccessInterface.Outcome;

class CancelEventInteractorTest {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final Instant STARTS_AT = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant();
    private static final String EVENT_ID = "e-review";
    private static final String ORGANIZER = "u-james";
    private static final String TITLE = "CSC207 Review";
    private static final String GRACIE = "u-gracie";
    private static final String HENRY = "u-henry";

    private final FakeEvents events = new FakeEvents();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final RecordingNotifier notifier = new RecordingNotifier();

    CancelEventInteractorTest() {
        events.put(new Event(EVENT_ID, Community.STUDY_ID, ORGANIZER, TITLE, "", 4, STARTS_AT));
    }

    private CancelEventInteractor interactorAt(Instant now) {
        return interactorAt(now, presenter);
    }

    private CancelEventInteractor interactorAt(Instant now, RecordingPresenter output) {
        return new CancelEventInteractor(events, output, notifier, Clock.fixed(now, TORONTO));
    }

    @Test
    void theOrganizerCancelsAndEveryParticipantIsNotified() {
        events.participants.addAll(List.of(GRACIE, ORGANIZER, HENRY));

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertNull(presenter.error);
        assertEquals(EVENT_ID, presenter.success.getEventId());
        assertEquals(TITLE, presenter.success.getTitle());
        assertEquals(2, presenter.success.getNotifiedCount());
        assertEquals("You cancelled CSC207 Review. 2 participant(s) will be notified.",
                presenter.success.getMessage());
        assertTrue(events.cancelled.contains(EVENT_ID));
        assertEquals(List.of(GRACIE, HENRY), notifier.recipients);
        assertTrue(notifier.event.isCancelled());
    }

    @Test
    void cancellingAnEventNobodyJoinedSendsNoNotice() {
        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertEquals("You cancelled CSC207 Review. No other participants to notify.",
                presenter.success.getMessage());
        assertEquals(0, presenter.success.getNotifiedCount());
        assertTrue(events.cancelled.contains(EVENT_ID));
        assertNull(notifier.event);
    }

    @Test
    void anOrganizerWhoIsTheOnlyParticipantIsNotToldThatNobodyJoined() {
        events.participants.add(ORGANIZER);

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertEquals("You cancelled CSC207 Review. No other participants to notify.",
                presenter.success.getMessage());
        assertEquals(0, presenter.success.getNotifiedCount());
        assertTrue(events.cancelled.contains(EVENT_ID));
        assertNull(notifier.event);
    }

    @Test
    void aStudentWhoJoinsJustBeforeTheCancellationIsAlsoNotified() {
        events.participants.add(GRACIE);
        events.beforeCancel = () -> events.participants.add(HENRY);

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertEquals(2, presenter.success.getNotifiedCount());
        assertEquals(List.of(GRACIE, HENRY), notifier.recipients);
    }

    @Test
    void onlyTheRequestThatCancelsSendsTheNotice() {
        events.participants.add(GRACIE);
        final RecordingPresenter otherWindow = new RecordingPresenter();
        events.beforeCancel = () -> {
            interactorAt(NOW, otherWindow).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));
        };

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertNotNull(otherWindow.success);
        assertNull(presenter.success);
        assertEquals("This event is already cancelled.", presenter.error);
        assertEquals(List.of(GRACIE), notifier.recipients);
        assertEquals(1, events.cancellations);
    }

    @Test
    void theNoticeDescribesTheEventAsItWasCancelled() {
        events.participants.add(GRACIE);
        final Instant movedStart = STARTS_AT.plusSeconds(3600);
        events.beforeCancel = () -> {
            events.put(events.byId.get(EVENT_ID).withDetails("Final review", "", 4, movedStart,
                    movedStart.plusSeconds(3600)));
        };

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertEquals("Final review", presenter.success.getTitle());
        assertEquals("You cancelled Final review. 1 participant(s) will be notified.",
                presenter.success.getMessage());
        assertEquals("Final review", notifier.event.getTitle());
        assertEquals(movedStart, notifier.event.getStartsAt());
        assertTrue(notifier.event.isCancelled());
    }

    @Test
    void onlyTheOrganizerCanCancel() {
        interactorAt(NOW).execute(new CancelEventInputData(GRACIE, EVENT_ID));

        assertNull(presenter.success);
        assertEquals("Only the organizer can cancel this event.", presenter.error);
        assertFalse(events.cancelled.contains(EVENT_ID));
    }

    @Test
    void anAlreadyCancelledEventIsRejected() {
        events.put(events.byId.get(EVENT_ID).cancel());

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertEquals("This event is already cancelled.", presenter.error);
    }

    @Test
    void cancellingClosesWhenTheEventStarts() {
        interactorAt(STARTS_AT).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertTrue(presenter.error.contains("already started"));
        assertFalse(events.cancelled.contains(EVENT_ID));
    }

    @Test
    void anEventThatStartsOrDisappearsBeforeTheCancellationIsSavedIsNotCancelled() {
        events.beforeCancel = () -> {
            events.put(new Event(EVENT_ID, Community.STUDY_ID, ORGANIZER, TITLE, "", 4, NOW.minusSeconds(60)));
        };
        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));
        assertTrue(presenter.error.contains("already started"));

        events.beforeCancel = () -> events.byId.remove(EVENT_ID);
        interactorAt(NOW.minusSeconds(3600)).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));
        assertEquals("This event no longer exists.", presenter.error);

        assertTrue(events.cancelled.isEmpty());
        assertNull(notifier.event);
    }

    @Test
    void anUnknownEventIsRejected() {
        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, "e-missing"));

        assertEquals("This event no longer exists.", presenter.error);
    }

    @ParameterizedTest
    @CsvSource({"'', e-review", "u-james, ''", "'   ', e-review"})
    void missingIdsAreRejectedBeforeTouchingStorage(String userId, String eventId) {
        interactorAt(NOW).execute(new CancelEventInputData(userId, eventId));

        assertNull(presenter.success);
        assertNotNull(presenter.error);
        assertTrue(events.cancelled.isEmpty());
    }

    @Test
    void aStorageFailureIsReportedToTheOrganizer() {
        events.failing = true;

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertNull(presenter.success);
        assertEquals("Could not cancel the event. Please try again.", presenter.error);
    }

    @Test
    void aFailedNoticeKeepsTheCancellationAndSaysNobodyWasNotified() {
        events.participants.addAll(List.of(GRACIE, HENRY));
        notifier.failing = true;

        interactorAt(NOW).execute(new CancelEventInputData(ORGANIZER, EVENT_ID));

        assertNull(presenter.error);
        assertEquals(0, presenter.success.getNotifiedCount());
        assertEquals("You cancelled CSC207 Review. Could not notify the 2 participant(s), "
                + "so please let them know directly.", presenter.success.getMessage());
        assertTrue(events.cancelled.contains(EVENT_ID));
    }

    /**
     * In-memory events and participants for this use case only.
     *
     * <p>{@code beforeCancel} runs inside the atomic step before anything is checked, so a test can
     * let another request act between this request's read and its write.
     */
    private static final class FakeEvents implements CancelEventDataAccessInterface {
        private final Map<String, Event> byId = new HashMap<>();
        private final List<String> participants = new ArrayList<>();
        private final Set<String> cancelled = new HashSet<>();
        private Runnable beforeCancel = () -> { };
        private int cancellations;
        private boolean failing;

        void put(Event event) {
            byId.put(event.getEventId(), event);
        }

        @Override
        public Optional<Event> findEventById(String eventId) {
            if (failing) {
                throw new IllegalStateException("database is locked");
            }
            return Optional.ofNullable(byId.get(eventId));
        }

        @Override
        public CancelAttemptResult cancelAtomically(String eventId, Instant now) {
            final Runnable interleaved = beforeCancel;
            beforeCancel = () -> { };
            interleaved.run();
            Event event = byId.get(eventId);
            final Outcome outcome;
            List<String> joined = List.of();
            if (event == null) {
                outcome = Outcome.EVENT_NOT_FOUND;
            }
            else if (event.isCancelled()) {
                outcome = Outcome.ALREADY_CANCELLED;
            }
            else if (event.hasStartedAt(now)) {
                outcome = Outcome.ALREADY_STARTED;
            }
            else {
                event = event.cancel();
                put(event);
                cancelled.add(eventId);
                cancellations++;
                joined = List.copyOf(participants);
                outcome = Outcome.CANCELLED;
            }
            return new CancelAttemptResult(outcome, event, joined);
        }
    }

    /** Captures whatever the interactor presents last. */
    private static final class RecordingPresenter implements CancelEventOutputBoundary {
        private CancelEventOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(CancelEventOutputData outputData) {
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
    private static final class RecordingNotifier implements CancelEventNotifier {
        private final List<String> recipients = new ArrayList<>();
        private Event event;
        private boolean failing;

        @Override
        public void eventCancelled(Event cancelledEvent, List<String> participantIds) {
            if (failing) {
                throw new IllegalStateException("notifications unavailable");
            }
            event = cancelledEvent;
            recipients.addAll(participantIds);
        }
    }
}
