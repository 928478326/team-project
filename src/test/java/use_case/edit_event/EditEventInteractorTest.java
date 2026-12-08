package use_case.edit_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import entity.Community;
import entity.Event;
import use_case.edit_event.EditEventDataAccessInterface.EditAttemptResult;
import use_case.edit_event.EditEventDataAccessInterface.Outcome;

class EditEventInteractorTest {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final Instant STARTS_AT = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant();
    private static final String EVENT_ID = "e-review";
    private static final String ORGANIZER = "u-james";
    private static final String TITLE = "CSC207 Review";
    private static final String NOTES = "Bring notes";
    private static final String START_TEXT = "2026-12-03 14:00";
    private static final String END_TEXT = "2026-12-03 15:00";
    private static final String NEW_TITLE = "Final review";
    private static final String NEW_START_TEXT = "2026-12-04 15:00";
    private static final String NEW_END_TEXT = "2026-12-04 17:00";
    private static final String GRACIE = "u-gracie";
    private static final String HENRY = "u-henry";

    private final FakeEvents events = new FakeEvents();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final RecordingNotifier notifier = new RecordingNotifier();

    EditEventInteractorTest() {
        events.put(new Event(EVENT_ID, Community.STUDY_ID, ORGANIZER, TITLE, NOTES, 4, STARTS_AT));
        events.participants.addAll(List.of(GRACIE, HENRY));
    }

    private EditEventInteractor interactorAt(Instant now) {
        return interactorAt(now, presenter);
    }

    private EditEventInteractor interactorAt(Instant now, RecordingPresenter output) {
        return new EditEventInteractor(events, output, notifier, Clock.fixed(now, TORONTO), TORONTO);
    }

    private void edit(Instant now, String userId, String title, String capacity, String start) {
        interactorAt(now).execute(new EditEventInputData(userId, EVENT_ID, title, "Room 2", capacity, start,
                NEW_END_TEXT));
    }

    @Test
    void theOrganizerSavesNewDetailsAndParticipantsAreNotified() {
        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertNull(presenter.error);
        final Event saved = events.updated;
        assertEquals(NEW_TITLE, saved.getTitle());
        assertEquals("Room 2", saved.getDescription());
        assertEquals(6, saved.getCapacity());
        assertEquals(ZonedDateTime.of(2026, 12, 4, 15, 0, 0, 0, TORONTO).toInstant(), saved.getStartsAt());
        assertEquals(ZonedDateTime.of(2026, 12, 4, 17, 0, 0, 0, TORONTO).toInstant(), saved.getEndsAt());
        assertEquals(EVENT_ID, presenter.success.getEventId());
        assertEquals(NEW_TITLE, presenter.success.getTitle());
        assertEquals(6, presenter.success.getCapacity());
        assertEquals(saved.getStartsAt(), presenter.success.getStartsAt());
        assertEquals(2, presenter.success.getNotifiedCount());
        assertEquals("Saved changes to Final review. 2 participant(s) will be notified.",
                presenter.success.getMessage());
        assertEquals(List.of(GRACIE, HENRY), notifier.recipients);
    }

    @Test
    void savingTheSameDetailsChangesNothing() {
        interactorAt(NOW).execute(new EditEventInputData(ORGANIZER, EVENT_ID, TITLE, NOTES, "4", START_TEXT,
                END_TEXT));

        assertEquals("Nothing changed.", presenter.success.getMessage());
        assertEquals(0, presenter.success.getNotifiedCount());
        assertNull(events.updated);
        assertTrue(notifier.recipients.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "CSC207 Review, New notes, 4, 2026-12-03 14:00, 2026-12-03 15:00",
        "CSC207 Review, Bring notes, 5, 2026-12-03 14:00, 2026-12-03 15:00",
        "CSC207 Review, Bring notes, 4, 2026-12-03 13:00, 2026-12-03 15:00",
        "CSC207 Review, Bring notes, 4, 2026-12-03 14:00, 2026-12-03 16:00"
    })
    void changingAnySingleFieldIsSaved(String title, String description, String capacity, String start,
                                       String end) {
        interactorAt(NOW).execute(new EditEventInputData(ORGANIZER, EVENT_ID, title, description, capacity, start,
                end));

        assertNotNull(events.updated);
        assertTrue(presenter.success.getMessage().startsWith("Saved changes to CSC207 Review."));
    }

    @Test
    void anEditWithoutOtherParticipantsSendsNoNotice() {
        events.participants.clear();
        events.participants.add(ORGANIZER);

        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertEquals("Saved changes to Final review.", presenter.success.getMessage());
        assertEquals(0, presenter.success.getNotifiedCount());
        assertNotNull(events.updated);
        assertTrue(notifier.recipients.isEmpty());
    }

    @Test
    void aStudentWhoJoinsBeforeTheSaveStillCountsAgainstTheNewCapacity() {
        events.beforeUpdate = () -> events.participants.add("u-alex");

        edit(NOW, ORGANIZER, NEW_TITLE, "2", NEW_START_TEXT);

        assertNull(presenter.success);
        assertEquals("Capacity cannot be lower than the 3 student(s) who already joined.", presenter.error);
        assertNull(events.updated);
        assertTrue(notifier.recipients.isEmpty());
    }

    @Test
    void aStudentWhoJoinsBeforeTheSaveIsAlsoNotified() {
        events.beforeUpdate = () -> events.participants.add("u-alex");

        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertEquals(3, presenter.success.getNotifiedCount());
        assertEquals(List.of(GRACIE, HENRY, "u-alex"), notifier.recipients);
    }

    @Test
    void twoIdenticalSavesNotifyTheParticipantsOnce() {
        final RecordingPresenter otherWindow = new RecordingPresenter();
        final EditEventInputData sameEdit =
                new EditEventInputData(ORGANIZER, EVENT_ID, NEW_TITLE, "Room 2", "6", NEW_START_TEXT, NEW_END_TEXT);
        events.beforeUpdate = () -> interactorAt(NOW, otherWindow).execute(sameEdit);

        interactorAt(NOW).execute(sameEdit);

        assertTrue(otherWindow.success.getMessage().startsWith("Saved changes to Final review."));
        assertEquals("Nothing changed.", presenter.success.getMessage());
        assertEquals(0, presenter.success.getNotifiedCount());
        assertEquals(List.of(GRACIE, HENRY), notifier.recipients);
        assertEquals(1, events.updates);
    }

    @Test
    void anEventThatChangesBeforeTheSaveKeepsItsDetails() {
        final Event original = events.byId.get(EVENT_ID);
        events.beforeUpdate = () -> events.put(original.cancel());
        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);
        assertEquals("A cancelled event cannot be edited.", presenter.error);

        events.put(original);
        events.beforeUpdate = () -> {
            events.put(new Event(EVENT_ID, Community.STUDY_ID, ORGANIZER, TITLE, NOTES, 4, NOW.minusSeconds(60)));
        };
        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);
        assertTrue(presenter.error.contains("already started"));

        events.put(original);
        events.beforeUpdate = () -> events.byId.remove(EVENT_ID);
        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);
        assertEquals("This event no longer exists.", presenter.error);

        assertNull(events.updated);
        assertTrue(notifier.recipients.isEmpty());
    }

    @Test
    void aNewStartThatArrivesWhileSavingIsRejectedWithoutNotice() {
        final Instant noon = ZonedDateTime.of(2026, 12, 3, 12, 0, 0, 0, TORONTO).toInstant();
        final Event original = events.byId.get(EVENT_ID);
        final TickingClock clock = new TickingClock(noon.minusMillis(1));

        new EditEventInteractor(events, presenter, notifier, clock, TORONTO)
                .execute(new EditEventInputData(ORGANIZER, EVENT_ID, TITLE, NOTES, "4", "2026-12-03 12:00",
                        "2026-12-03 13:00"));

        assertEquals(List.of(noon.minusMillis(1), noon), clock.readings);
        assertNull(presenter.success);
        assertEquals("The start time must be in the future.", presenter.error);
        assertSame(original, events.byId.get(EVENT_ID));
        assertEquals(0, events.updates);
        assertTrue(notifier.recipients.isEmpty());
    }

    @Test
    void onlyTheOrganizerCanEdit() {
        edit(NOW, GRACIE, NEW_TITLE, "6", NEW_START_TEXT);

        assertEquals("Only the organizer can edit this event.", presenter.error);
        assertNull(events.updated);
    }

    @Test
    void aCancelledEventCannotBeEdited() {
        events.put(events.byId.get(EVENT_ID).cancel());

        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertEquals("A cancelled event cannot be edited.", presenter.error);
    }

    @Test
    void editingClosesWhenTheEventStarts() {
        edit(STARTS_AT, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertTrue(presenter.error.contains("already started"));
        assertNull(events.updated);
    }

    @Test
    void anUnknownEventIsRejected() {
        interactorAt(NOW).execute(new EditEventInputData(ORGANIZER, "e-missing", TITLE, "", "4", START_TEXT,
                END_TEXT));

        assertEquals("This event no longer exists.", presenter.error);
    }

    @ParameterizedTest
    @CsvSource({"'', e-review", "u-james, ''", "'   ', e-review"})
    void missingIdsAreRejectedBeforeTouchingStorage(String userId, String eventId) {
        interactorAt(NOW).execute(new EditEventInputData(userId, eventId, TITLE, "", "4", START_TEXT, END_TEXT));

        assertNull(presenter.success);
        assertNotNull(presenter.error);
        assertNull(events.updated);
    }

    @ParameterizedTest
    @CsvSource({
        "'  ', 6, 2026-12-04 15:00, Enter an event title.",
        "Final review, six, 2026-12-04 15:00, Capacity must be a whole number",
        "Final review, 0, 2026-12-04 15:00, Capacity must be a whole number",
        "Final review, 101, 2026-12-04 15:00, Capacity must be a whole number",
        "Final review, 1, 2026-12-04 15:00, Capacity must be a whole number from 2 to 100.",
        "Final review, 6, tomorrow afternoon, Enter the start time as yyyy-MM-dd HH:mm",
        "Final review, 6, 2027-03-14 02:30, daylight saving",
        "Final review, 6, 2026-11-20 09:00, The start time must be in the future."
    })
    void invalidFieldsKeepTheEventUnchanged(String title, String capacity, String start, String expected) {
        edit(NOW, ORGANIZER, title, capacity, start);

        assertNull(presenter.success);
        assertTrue(presenter.error.contains(expected), presenter.error);
        assertNull(events.updated);
    }

    @ParameterizedTest
    @CsvSource({
        "later, Enter the end time as yyyy-MM-dd HH:mm",
        "2026-12-04 15:00, The end time must be after the start time.",
        "2026-12-05 15:01, An event can last at most 24 hours.",
        "2027-03-14 02:30, That end time does not exist in Toronto"
    })
    void invalidEndTimesKeepTheEventUnchanged(String end, String expected) {
        interactorAt(NOW).execute(new EditEventInputData(ORGANIZER, EVENT_ID, NEW_TITLE, "", "6", NEW_START_TEXT,
                end));

        assertNull(presenter.success);
        assertTrue(presenter.error.startsWith(expected), presenter.error);
        assertNull(events.updated);
    }

    @Test
    void aStorageFailureIsReportedToTheOrganizer() {
        events.failing = true;

        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertNull(presenter.success);
        assertEquals("Could not save your changes. Please try again.", presenter.error);
    }

    @Test
    void aFailedNoticeKeepsTheEditAndSaysNobodyWasNotified() {
        notifier.failing = true;

        edit(NOW, ORGANIZER, NEW_TITLE, "6", NEW_START_TEXT);

        assertNull(presenter.error);
        assertEquals(0, presenter.success.getNotifiedCount());
        assertEquals("Saved changes to Final review. Could not notify the 2 participant(s), "
                + "so please let them know directly.", presenter.success.getMessage());
        assertNotNull(events.updated);
    }

    /**
     * In-memory events and participants for this use case only.
     *
     * <p>{@code beforeUpdate} runs inside the atomic step before anything is checked, so a test can
     * let another request act between this request's read and its write.
     */
    private static final class FakeEvents implements EditEventDataAccessInterface {
        private final Map<String, Event> byId = new HashMap<>();
        private final List<String> participants = new ArrayList<>();
        private Runnable beforeUpdate = () -> { };
        private Event updated;
        private int updates;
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
        public EditAttemptResult updateAtomically(Event edited, Instant now) {
            final Runnable interleaved = beforeUpdate;
            beforeUpdate = () -> { };
            interleaved.run();
            final Event stored = byId.get(edited.getEventId());
            final Outcome outcome;
            List<String> joined = List.of();
            if (stored == null) {
                outcome = Outcome.EVENT_NOT_FOUND;
            }
            else if (stored.isCancelled()) {
                outcome = Outcome.CANCELLED;
            }
            else if (stored.hasStartedAt(now)) {
                outcome = Outcome.ALREADY_STARTED;
            }
            else if (!edited.getStartsAt().isAfter(now)) {
                outcome = Outcome.START_NOT_IN_FUTURE;
            }
            else if (stored.hasSameDetailsAs(edited)) {
                outcome = Outcome.UNCHANGED;
            }
            else if (edited.getCapacity() < participants.size()) {
                outcome = Outcome.BELOW_JOINED;
            }
            else {
                updated = edited;
                updates++;
                put(edited);
                joined = List.copyOf(participants);
                outcome = Outcome.UPDATED;
            }
            return new EditAttemptResult(outcome, participants.size(), joined);
        }
    }

    /** Moves forward by one millisecond after every reading, like a real clock between two calls. */
    private static final class TickingClock extends Clock {
        private final List<Instant> readings = new ArrayList<>();
        private Instant next;

        TickingClock(Instant first) {
            next = first;
        }

        @Override
        public ZoneId getZone() {
            return TORONTO;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            final Instant reading = next;
            readings.add(reading);
            next = next.plusMillis(1);
            return reading;
        }
    }

    /** Captures whatever the interactor presents last. */
    private static final class RecordingPresenter implements EditEventOutputBoundary {
        private EditEventOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(EditEventOutputData outputData) {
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
    private static final class RecordingNotifier implements EditEventNotifier {
        private final List<String> recipients = new ArrayList<>();
        private boolean failing;

        @Override
        public void eventUpdated(Event event, List<String> participantIds) {
            if (failing) {
                throw new IllegalStateException("notifications unavailable");
            }
            recipients.addAll(participantIds);
        }
    }
}
