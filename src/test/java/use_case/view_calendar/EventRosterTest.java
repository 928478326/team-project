package use_case.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import app.InMemoryDataAccessBundle;
import entity.Event;
import use_case.join_event.JoinEventDataAccessInterface.Outcome;

class EventRosterTest {
    private final InMemoryDataAccessBundle campus = new InMemoryDataAccessBundle();
    private final CalendarPeopleDataAccessInterface people = campus.calendarPeopleDataAccess();

    @Test
    void completedActivityKeepsItsOrganizerAndOnlyActualParticipants() {
        final EventRoster roster = EventRoster.load(people, "u-henry", "e-midterm-hotpot");
        assertEquals("u-james", roster.getOrganizerId());
        assertEquals("James", roster.getOrganizerName());
        assertTrue(roster.getDescription().contains("Midterm"));
        assertEquals(Map.of("u-alex", "Alex", "u-gracie", "Gracie", "u-henry", "Henry"),
                roster.getParticipants());
    }

    @Test
    void upcomingActivityReflectsNewRegistrationsAndIncludesOrganizerWhenTheyJoined() {
        final String event = "e-csc207-review";
        assertThrows(IllegalArgumentException.class, () -> EventRoster.load(people, "u-henry", event));
        assertEquals(Outcome.JOINED, campus.joinEventDataAccess()
                .joinAtomically("u-henry", event, Instant.parse("2026-11-30T12:00:00Z")).getOutcome());
        final EventRoster roster = EventRoster.load(people, "u-henry", event);
        assertEquals("James", roster.getOrganizerName());
        assertEquals(Map.of("u-henry", "Henry", "u-james", "James"), roster.getParticipants());
        assertEquals(Map.of("u-henry", "Henry"), roster.getGuests());
    }

    @Test
    void aNewlyPublishedEventListsItsOrganizerApartFromTheGuests() {
        final String event = "e-new";
        campus.createEventDataAccess().saveEventWithOrganizer(new Event(event, "study", "u-gracie", "Reading group",
                "Chapter 4", 4, Instant.parse("2026-12-10T15:00:00Z")), Instant.parse("2026-11-30T11:00:00Z"));
        campus.joinEventDataAccess().joinAtomically("u-alex", event, Instant.parse("2026-11-30T12:00:00Z"));

        final EventRoster roster = EventRoster.load(people, "u-alex", event);

        assertEquals("u-gracie", roster.getOrganizerId());
        assertEquals(Map.of("u-alex", "Alex", "u-gracie", "Gracie"), roster.getParticipants());
        assertEquals(Map.of("u-alex", "Alex"), roster.getGuests());
    }

    @Test
    void organizerWhoNeverJoinedTheirOlderEventCanStillSeeWhoIsGoing() {
        final String event = "e-older";
        campus.createEventDataAccess().saveEvent(new Event(event, "study", "u-gracie", "Reading group", "Chapter 4",
                4, Instant.parse("2026-12-10T15:00:00Z")));
        campus.joinEventDataAccess().joinAtomically("u-alex", event, Instant.parse("2026-11-30T12:00:00Z"));

        final EventRoster roster = EventRoster.load(people, "u-gracie", event);

        assertEquals("Gracie", roster.getOrganizerName());
        assertEquals(Map.of("u-alex", "Alex"), roster.getParticipants());
        assertEquals(roster.getParticipants(), roster.getGuests());
        assertThrows(IllegalArgumentException.class, () -> EventRoster.load(people, "u-henry", event));
    }

    @Test
    void aMissingActivityHasNoGuestList() {
        assertThrows(IllegalArgumentException.class, () -> EventRoster.load(people, "u-james", "e-missing"));
    }
}
