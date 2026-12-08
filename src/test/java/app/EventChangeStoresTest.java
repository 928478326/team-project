package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Community;
import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.cancel_event.CancelEventDataAccessInterface.CancelAttemptResult;
import use_case.edit_event.EditEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface.EditAttemptResult;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface.JoinAttemptResult;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface.LeaveAttemptResult;

/** The in-memory and SQLite stores give the same publish, leave, edit and cancel outcomes (LSP). */
class EventChangeStoresTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final Instant START = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant();
    private static final Instant AFTER_START = START.plusSeconds(3600);
    private static final String MEMORY = "memory";
    private static final String SQLITE = "sqlite";
    private static final String ORGANIZER = "u-change-host";
    private static final String FIRST = "u-change-one";
    private static final String SECOND = "u-change-two";
    private static final String EVENT = "e-change";
    private static final String MISSING = "e-missing";
    private static final int CAPACITY = 4;
    private static final int SCORE = 5;

    @TempDir
    Path directory;

    private DataAccessBundle open(String kind) {
        final DataAccessBundle bundle;
        if (MEMORY.equals(kind)) {
            bundle = new InMemoryDataAccessBundle(Clock.fixed(NOW, TORONTO));
        }
        else {
            bundle = new SqliteDataAccessBundle(directory.resolve("data/campusbuddy.db").toString());
        }
        for (String userId : List.of(ORGANIZER, FIRST, SECOND)) {
            assertTrue(bundle.signupDataAccess().saveUser(new CommonUserFactory().create(userId,
                    userId.replace("u-", "").replace("-", ""), bundle.passwordHasher().hash("secret1"))));
        }
        return bundle;
    }

    private static Event event(String eventId) {
        return new Event(eventId, Community.STUDY_ID, ORGANIZER, "Review", "Bring notes", CAPACITY, START);
    }

    private static void publishAndJoin(DataAccessBundle bundle, String eventId, String... students) {
        bundle.createEventDataAccess().saveEvent(event(eventId));
        for (int index = 0; index < students.length; index++) {
            assertEquals(JoinEventDataAccessInterface.Outcome.JOINED, bundle.joinEventDataAccess()
                    .joinAtomically(students[index], eventId, NOW.plusSeconds(index)).getOutcome());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void editingSavesNewDetailsButKeepsTheOrganizerAndEveryoneWhoJoined(String kind) {
        final DataAccessBundle bundle = open(kind);
        publishAndJoin(bundle, EVENT, SECOND, FIRST);
        final EditEventDataAccessInterface edit = bundle.editEventDataAccess();
        final Instant later = START.plusSeconds(7200);

        final EditAttemptResult tooSmall = edit.updateAtomically(
                new Event(EVENT, Community.STUDY_ID, ORGANIZER, "Review", "Bring notes", 1, START), NOW);
        assertEquals(EditEventDataAccessInterface.Outcome.BELOW_JOINED, tooSmall.getOutcome());
        assertEquals(2, tooSmall.getJoinedCount());
        assertTrue(tooSmall.getParticipantIds().isEmpty());

        final EditAttemptResult saved = edit.updateAtomically(
                new Event(EVENT, Community.SPORTS_ID, FIRST, "Final review", "Room 2", 2, later), NOW);
        assertEquals(EditEventDataAccessInterface.Outcome.UPDATED, saved.getOutcome());
        assertEquals(List.of(SECOND, FIRST), saved.getParticipantIds());
        final Event stored = edit.findEventById(EVENT).orElseThrow();
        assertEquals("Final review", stored.getTitle());
        assertEquals("Room 2", stored.getDescription());
        assertEquals(2, stored.getCapacity());
        assertEquals(later, stored.getStartsAt());
        assertEquals(ORGANIZER, stored.getCreatorId());
        assertEquals(Community.STUDY_ID, stored.getCommunityId());

        assertEquals(EditEventDataAccessInterface.Outcome.UNCHANGED, edit.updateAtomically(stored, NOW).getOutcome());
        final Event longer = stored.withDetails(stored.getTitle(), stored.getDescription(), 2, later,
                later.plusSeconds(3 * 3600));
        assertEquals(EditEventDataAccessInterface.Outcome.UPDATED, edit.updateAtomically(longer, NOW).getOutcome());
        assertEquals(longer.getEndsAt(), edit.findEventById(EVENT).orElseThrow().getEndsAt());
        assertEquals(EditEventDataAccessInterface.Outcome.START_NOT_IN_FUTURE,
                edit.updateAtomically(stored.withDetails("Moved", "", 2, NOW, NOW.plusSeconds(3600)), NOW)
                        .getOutcome());
        assertEquals(EditEventDataAccessInterface.Outcome.ALREADY_STARTED,
                edit.updateAtomically(stored.withDetails("Late", "", 2, later.plusSeconds(60), later.plusSeconds(3600)),
                        later).getOutcome());
        assertEquals(EditEventDataAccessInterface.Outcome.EVENT_NOT_FOUND,
                edit.updateAtomically(event(MISSING), NOW).getOutcome());
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void cancellingKeepsWhoJoinedAndClosesEveryOtherChange(String kind) {
        final DataAccessBundle bundle = open(kind);
        publishAndJoin(bundle, EVENT, FIRST, SECOND);
        final CancelEventDataAccessInterface cancel = bundle.cancelEventDataAccess();

        final CancelAttemptResult cancelled = cancel.cancelAtomically(EVENT, NOW);
        assertEquals(CancelEventDataAccessInterface.Outcome.CANCELLED, cancelled.getOutcome());
        assertTrue(cancelled.getEvent().orElseThrow().isCancelled());
        assertEquals(List.of(FIRST, SECOND), cancelled.getParticipantIds());
        assertTrue(cancel.findEventById(EVENT).orElseThrow().isCancelled());
        assertEquals(2, bundle.browseEventsDataAccess().countParticipants(EVENT));

        assertEquals(CancelEventDataAccessInterface.Outcome.ALREADY_CANCELLED,
                cancel.cancelAtomically(EVENT, NOW).getOutcome());
        assertEquals(LeaveEventDataAccessInterface.Outcome.CANCELLED,
                bundle.leaveEventDataAccess().leaveAtomically(FIRST, EVENT, NOW).getOutcome());
        assertEquals(EditEventDataAccessInterface.Outcome.CANCELLED,
                bundle.editEventDataAccess()
                        .updateAtomically(event(EVENT).withDetails("New", "", 2, START, AFTER_START), NOW)
                        .getOutcome());
        assertEquals(JoinEventDataAccessInterface.Outcome.EVENT_CLOSED,
                bundle.joinEventDataAccess().joinAtomically(ORGANIZER, EVENT, NOW).getOutcome());
        assertEquals(CancelEventDataAccessInterface.Outcome.EVENT_NOT_FOUND,
                cancel.cancelAtomically(MISSING, NOW).getOutcome());
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void publishingJoinsTheOrganizerWhoCanNeitherJoinAgainNorLeave(String kind) {
        final DataAccessBundle bundle = open(kind);
        bundle.createEventDataAccess().saveEventWithOrganizer(event(EVENT), NOW);

        assertEquals(1, bundle.browseEventsDataAccess().countParticipants(EVENT));
        assertEquals(List.of(EVENT), bundle.viewCalendarDataAccess()
                .findJoinedEventsBetween(ORGANIZER, NOW, AFTER_START).stream().map(Event::getEventId)
                .collect(Collectors.toList()));
        assertEquals(JoinEventDataAccessInterface.Outcome.ALREADY_JOINED,
                bundle.joinEventDataAccess().joinAtomically(ORGANIZER, EVENT, NOW).getOutcome());
        assertEquals(LeaveEventDataAccessInterface.Outcome.ORGANIZER,
                bundle.leaveEventDataAccess().leaveAtomically(ORGANIZER, EVENT, NOW).getOutcome());

        assertEquals(JoinEventDataAccessInterface.Outcome.JOINED,
                bundle.joinEventDataAccess().joinAtomically(FIRST, EVENT, NOW).getOutcome());
        assertEquals(LeaveEventDataAccessInterface.Outcome.LEFT,
                bundle.leaveEventDataAccess().leaveAtomically(FIRST, EVENT, NOW).getOutcome());
        assertEquals(LeaveEventDataAccessInterface.Outcome.NOT_JOINED,
                bundle.leaveEventDataAccess().leaveAtomically(FIRST, EVENT, NOW).getOutcome());
        assertEquals(1, bundle.browseEventsDataAccess().countParticipants(EVENT));
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void aChosenEndIsKeptAndShownWithTheEvent(String kind) {
        final DataAccessBundle bundle = open(kind);
        final Instant end = START.plusSeconds(5 * 3600);
        bundle.createEventDataAccess().saveEventWithOrganizer(event(EVENT).endingAt(end), NOW);

        assertEquals(end, bundle.editEventDataAccess().findEventById(EVENT).orElseThrow().getEndsAt());
        assertEquals(List.of(end), bundle.viewCalendarDataAccess().findJoinedEventsBetween(ORGANIZER, NOW, end)
                .stream().map(Event::getEndsAt).collect(Collectors.toList()));
        assertTrue(bundle.agendaEventsDataAccess().findUpcomingEvents(ORGANIZER, NOW, true).stream()
                .anyMatch(item -> end.equals(item.getEndsAt())));
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void ratingsOpenWhenTheEventEnds(String kind) {
        final DataAccessBundle bundle = open(kind);
        final Instant end = START.plusSeconds(3 * 3600);
        bundle.createEventDataAccess().saveEventWithOrganizer(event(EVENT).endingAt(end), NOW);
        bundle.joinEventDataAccess().joinAtomically(FIRST, EVENT, NOW);
        final Instant justBefore = end.minusMillis(1);

        assertTrue(bundle.viewRateableBuddiesDataAccess().findRateableBuddies(FIRST, justBefore).isEmpty());
        assertFalse(bundle.rateBuddyDataAccess().saveIfEligible(
                new BuddyRating(FIRST, ORGANIZER, EVENT, SCORE, true, "", justBefore)));
        assertEquals(List.of(ORGANIZER), bundle.viewRateableBuddiesDataAccess().findRateableBuddies(FIRST, end)
                .stream().map(item -> item.getBuddyUserId()).collect(Collectors.toList()));
        assertTrue(bundle.rateBuddyDataAccess().saveIfEligible(
                new BuddyRating(FIRST, ORGANIZER, EVENT, SCORE, true, "", end)));
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void joiningAndLeavingReportEveryoneGoingAfterwards(String kind) {
        final DataAccessBundle bundle = open(kind);
        bundle.createEventDataAccess().saveEventWithOrganizer(event(EVENT), NOW);

        final JoinAttemptResult joined = bundle.joinEventDataAccess().joinAtomically(FIRST, EVENT, NOW.plusSeconds(1));
        assertEquals(EVENT, joined.getEvent().orElseThrow().getEventId());
        assertEquals(List.of(ORGANIZER, FIRST), joined.getParticipantIds());
        bundle.joinEventDataAccess().joinAtomically(SECOND, EVENT, NOW.plusSeconds(2));
        final LeaveAttemptResult left = bundle.leaveEventDataAccess().leaveAtomically(FIRST, EVENT, NOW);
        assertEquals(LeaveEventDataAccessInterface.Outcome.LEFT, left.getOutcome());
        assertEquals(List.of(ORGANIZER, SECOND), left.getParticipantIds());

        assertTrue(bundle.joinEventDataAccess().joinAtomically(SECOND, EVENT, NOW).getParticipantIds().isEmpty());
        assertTrue(bundle.leaveEventDataAccess().leaveAtomically(FIRST, EVENT, NOW).getParticipantIds().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void anOrganizerWhoNeverJoinedAnOlderEventIsToldTheyHaveNotJoined(String kind) {
        final DataAccessBundle bundle = open(kind);
        publishAndJoin(bundle, EVENT, FIRST);
        assertEquals(LeaveEventDataAccessInterface.Outcome.NOT_JOINED,
                bundle.leaveEventDataAccess().leaveAtomically(ORGANIZER, EVENT, NOW).getOutcome());
        assertEquals(JoinEventDataAccessInterface.Outcome.JOINED,
                bundle.joinEventDataAccess().joinAtomically(ORGANIZER, EVENT, NOW).getOutcome());
        assertEquals(LeaveEventDataAccessInterface.Outcome.ORGANIZER,
                bundle.leaveEventDataAccess().leaveAtomically(ORGANIZER, EVENT, NOW).getOutcome());
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void startedEventsCannotBeCancelled(String kind) {
        final DataAccessBundle bundle = open(kind);
        publishAndJoin(bundle, EVENT, FIRST);
        assertEquals(CancelEventDataAccessInterface.Outcome.ALREADY_STARTED,
                bundle.cancelEventDataAccess().cancelAtomically(EVENT, START).getOutcome());
        assertFalse(bundle.cancelEventDataAccess().findEventById(EVENT).orElseThrow().isCancelled());
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMORY, SQLITE})
    void cancelledEventsLeaveTheCalendarAgendaAndRatings(String kind) {
        final DataAccessBundle bundle = open(kind);
        final String kept = "e-change-kept";
        publishAndJoin(bundle, EVENT, FIRST, SECOND);
        publishAndJoin(bundle, kept, FIRST, SECOND);
        bundle.cancelEventDataAccess().cancelAtomically(EVENT, NOW);

        assertEquals(List.of(kept), bundle.viewCalendarDataAccess()
                .findJoinedEventsBetween(FIRST, NOW, AFTER_START).stream().map(Event::getEventId)
                .collect(Collectors.toList()));
        assertTrue(bundle.agendaEventsDataAccess().findUpcomingEvents(FIRST, NOW, true).stream()
                .noneMatch(item -> EVENT.equals(item.getEventId())));
        assertTrue(bundle.agendaEventsDataAccess().findUpcomingEvents(FIRST, NOW, true).stream()
                .anyMatch(item -> kept.equals(item.getEventId())));
        assertEquals(List.of(kept), bundle.viewRateableBuddiesDataAccess().findRateableBuddies(FIRST, AFTER_START)
                .stream().map(item -> item.getEventId()).collect(Collectors.toList()));
        assertFalse(bundle.rateBuddyDataAccess().saveIfEligible(
                new BuddyRating(FIRST, SECOND, EVENT, SCORE, true, "", AFTER_START)));
        assertTrue(bundle.rateBuddyDataAccess().saveIfEligible(
                new BuddyRating(FIRST, SECOND, kept, SCORE, true, "", AFTER_START)));
    }
}
