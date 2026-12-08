package use_case.create_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryEventDataAccess;
import entity.Event;
import entity.Participation;

class CreateEventInteractorTest {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final String START = "2026-12-03 14:00";
    private static final String END = "2026-12-03 16:00";
    /** "Now" for every test: 2026-11-24 12:00 in Toronto. */
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();

    private final InMemoryCampusBuddyStore store = new InMemoryCampusBuddyStore();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final CreateEventInteractor interactor = new CreateEventInteractor(
            new InMemoryEventDataAccess(store), presenter, Clock.fixed(NOW, TORONTO), TORONTO);

    @Test
    void validEventIsSavedWithTorontoStartAndEndTimes() {
        interactor.execute(new CreateEventInputData(
                "u-james", " STUDY ", "  CSC207 Review  ", "Bring notes", " 4 ", "2026-12-03 14:00",
                " 2026-12-03 16:30 "));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        final Event saved = store.eventsById().get(presenter.success.getEventId());
        assertNotNull(saved);
        assertEquals("study", saved.getCommunityId());
        assertEquals("CSC207 Review", saved.getTitle());
        assertEquals("u-james", saved.getCreatorId());
        assertEquals(4, saved.getCapacity());
        assertEquals(ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant(), saved.getStartsAt());
        assertEquals(ZonedDateTime.of(2026, 12, 3, 16, 30, 0, 0, TORONTO).toInstant(), saved.getEndsAt());
        assertEquals(saved.getStartsAt(), presenter.success.getStartsAt());
        assertEquals("CSC207 Review", presenter.success.getTitle());
    }

    @Test
    void creatorJoinsTheirOwnEventWhenPublishing() {
        interactor.execute(new CreateEventInputData(
                "u-james", "food", "Hotpot", "", "5", "2026-12-10 18:30", "2026-12-10 20:30"));

        assertNotNull(presenter.success);
        assertEquals(1, store.participationsByKey().size());
        final Participation organizer = store.participationsByKey().get(
                InMemoryCampusBuddyStore.participationKey("u-james", presenter.success.getEventId()));
        assertNotNull(organizer);
        assertEquals(NOW, organizer.getJoinedAt());
    }

    @ParameterizedTest
    @CsvSource({"2", "100"})
    void capacityBoundariesAreAccepted(String capacity) {
        interactor.execute(new CreateEventInputData(
                "u-james", "sports", "Pickup basketball", "", capacity, "2026-12-01 09:00", "2026-12-01 10:00"));

        assertNull(presenter.error);
        assertEquals(Integer.parseInt(capacity), presenter.success.getCapacity());
    }

    @ParameterizedTest(name = "[{index}] {5}")
    @CsvSource({
        "'',      study, Review, 4,   2026-12-03 14:00, missing creator",
        "u-james, '',    Review, 4,   2026-12-03 14:00, missing community",
        "u-james, chess, Review, 4,   2026-12-03 14:00, unknown community",
        "u-james, study, '   ',  4,   2026-12-03 14:00, blank title",
        "u-james, study, Review, abc, 2026-12-03 14:00, non-numeric capacity",
        "u-james, study, Review, 2.5, 2026-12-03 14:00, decimal capacity",
        "u-james, study, Review, 0,   2026-12-03 14:00, capacity below minimum",
        "u-james, study, Review, 1,   2026-12-03 14:00, no room besides the organizer",
        "u-james, study, Review, 101, 2026-12-03 14:00, capacity above maximum",
        "u-james, study, Review, 4,   2026/12/03 14:00, wrong date format",
        "u-james, study, Review, 4,   2026-02-30 14:00, impossible date",
        "u-james, study, Review, 4,   2026-12-03 25:00, impossible hour",
        "u-james, study, Review, 4,   '',               missing start time",
        "u-james, study, Review, 4,   2026-11-24 11:59, start time in the past",
        "u-james, study, Review, 4,   2026-11-24 12:00, start time exactly now"
    })
    void invalidInputIsRejectedAndNothingIsSaved(
            String creator, String community, String title, String capacity, String startsAt, String reason) {
        interactor.execute(new CreateEventInputData(creator, community, title, "", capacity, startsAt, END));

        assertNull(presenter.success, reason);
        assertNotNull(presenter.error, reason);
        assertFalse(presenter.error.isBlank(), reason);
        assertTrue(store.eventsById().isEmpty(), reason);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource({
        "2026/12/03 16:00, 'Enter the end time as yyyy-MM-dd HH:mm (for example 2026-12-03 16:00).'",
        "'',               'Enter the end time as yyyy-MM-dd HH:mm (for example 2026-12-03 16:00).'",
        "2026-12-03 14:00, 'The end time must be after the start time.'",
        "2026-12-03 13:00, 'The end time must be after the start time.'",
        "2026-12-04 14:01, 'An event can last at most 24 hours.'"
    })
    void invalidEndTimesAreRejectedWithTheReason(String endsAt, String message) {
        interactor.execute(new CreateEventInputData("u-james", "study", "Review", "", "4", START, endsAt));

        assertNull(presenter.success);
        assertEquals(message, presenter.error);
        assertTrue(store.eventsById().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"2026-12-03 14:01", "2026-12-04 14:00"})
    void endsFromOneMinuteToTwentyFourHoursAfterTheStartAreAccepted(String endsAt) {
        interactor.execute(new CreateEventInputData("u-james", "study", "Review", "", "4", START, endsAt));

        assertNull(presenter.error);
        assertEquals(1, store.eventsById().size());
    }

    @Test
    void anEndSkippedByDaylightSavingIsRejected() {
        interactor.execute(new CreateEventInputData(
                "u-james", "study", "Review", "", "4", "2027-03-14 01:00", "2027-03-14 02:30"));

        assertNull(presenter.success);
        assertEquals("That end time does not exist in Toronto because the clocks move forward for "
                + "daylight saving. Choose a different end time.", presenter.error);
    }

    @Test
    void saveFailureIsReportedToTheUser() {
        final CreateEventDataAccessInterface failingDao = new CreateEventDataAccessInterface() {
            @Override
            public boolean communityExists(String communityId) {
                return true;
            }

            @Override
            public void saveEvent(Event event) {
                throw new AssertionError("publishing must add the organizer in the same step");
            }

            @Override
            public void saveEventWithOrganizer(Event event, Instant joinedAt) {
                throw new IllegalStateException("database is locked");
            }
        };
        final CreateEventInteractor failing =
                new CreateEventInteractor(failingDao, presenter, Clock.fixed(NOW, TORONTO), TORONTO);

        failing.execute(new CreateEventInputData("u-james", "study", "Review", "", "4", START, END));

        assertNull(presenter.success);
        assertEquals("Could not save the event. Please try again.", presenter.error);
    }

    @ParameterizedTest
    @CsvSource({"2027-03-14 02:00", "2027-03-14 02:30", "2027-03-14 02:59"})
    void startTimeSkippedByDaylightSavingIsRejected(String startsAt) {
        interactor.execute(new CreateEventInputData("u-james", "study", "Review", "", "4", startsAt,
                "2027-03-14 05:00"));

        assertNull(presenter.success);
        assertNotNull(presenter.error);
        assertTrue(presenter.error.contains("daylight saving"), presenter.error);
        assertTrue(store.eventsById().isEmpty());
    }

    @Test
    void timesAroundTheSpringForwardGapAreAccepted() {
        interactor.execute(new CreateEventInputData(
                "u-james", "study", "Before", "", "4", "2027-03-14 01:59", "2027-03-14 03:30"));
        assertNotNull(presenter.success);
        assertEquals(ZonedDateTime.of(2027, 3, 14, 1, 59, 0, 0, TORONTO).toInstant(),
                presenter.success.getStartsAt());

        interactor.execute(new CreateEventInputData(
                "u-james", "study", "After", "", "4", "2027-03-14 03:00", "2027-03-14 04:00"));
        assertEquals(ZonedDateTime.of(2027, 3, 14, 3, 0, 0, 0, TORONTO).toInstant(),
                presenter.success.getStartsAt());
        assertEquals(2, store.eventsById().size());
    }

    @Test
    void repeatedFallBackHourUsesTheFirstOccurrence() {
        interactor.execute(new CreateEventInputData(
                "u-james", "study", "Late review", "", "4", "2027-11-07 01:30", "2027-11-07 03:00"));

        assertNull(presenter.error);
        // 01:30 happens twice that night; the first one is still on daylight time (UTC-4).
        assertEquals(Instant.parse("2027-11-07T05:30:00Z"), presenter.success.getStartsAt());
    }

    @Test
    void storageFailureWhileCheckingTheCommunityIsReportedToTheUser() {
        final CreateEventDataAccessInterface failingDao = new CreateEventDataAccessInterface() {
            @Override
            public boolean communityExists(String communityId) {
                throw new IllegalStateException("database is locked");
            }

            @Override
            public void saveEvent(Event event) {
                throw new AssertionError("must not save when the community check failed");
            }

            @Override
            public void saveEventWithOrganizer(Event event, Instant joinedAt) {
                throw new AssertionError("must not save when the community check failed");
            }
        };
        final CreateEventInteractor failing =
                new CreateEventInteractor(failingDao, presenter, Clock.fixed(NOW, TORONTO), TORONTO);

        failing.execute(new CreateEventInputData("u-james", "study", "Review", "", "4", START, END));

        assertNull(presenter.success);
        assertNotNull(presenter.error);
    }

    /** Captures whatever the interactor presents. */
    private static final class RecordingPresenter implements CreateEventOutputBoundary {
        private CreateEventOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(CreateEventOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
