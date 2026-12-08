package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

class EventLifecycleTest {

    private static final Instant STARTS_AT = Instant.parse("2026-12-03T19:00:00Z");
    private static final Instant BEFORE_START = STARTS_AT.minusSeconds(60);
    private static final Instant LATER_START = STARTS_AT.plusSeconds(3600);
    private static final String ORGANIZER = "u-james";
    private static final String TITLE = "Final review";

    private final Event event = new Event("e-1", "Study", ORGANIZER, "Review", "Bring notes", 4, STARTS_AT);

    @Test
    void newEventsAreNotCancelledAndOpenBeforeTheStart() {
        assertFalse(event.isCancelled());
        assertTrue(event.isOpenAt(BEFORE_START));
        assertFalse(event.isOpenAt(STARTS_AT));
    }

    @Test
    void cancellingKeepsTheDetailsAndClosesJoining() {
        final Event cancelled = event.cancel();

        assertTrue(cancelled.isCancelled());
        assertFalse(event.isCancelled());
        assertFalse(cancelled.isOpenAt(BEFORE_START));
        assertEquals(event.getEventId(), cancelled.getEventId());
        assertEquals(event.getCommunityId(), cancelled.getCommunityId());
        assertEquals(event.getCreatorId(), cancelled.getCreatorId());
        assertEquals(event.getTitle(), cancelled.getTitle());
        assertEquals(event.getDescription(), cancelled.getDescription());
        assertEquals(event.getCapacity(), cancelled.getCapacity());
        assertEquals(event.getStartsAt(), cancelled.getStartsAt());
    }

    @Test
    void editingKeepsTheIdentityAndCancellationState() {
        final Event edited = event.withDetails("  Final review  ", "Room 2", 6, LATER_START);

        assertEquals("e-1", edited.getEventId());
        assertEquals("study", edited.getCommunityId());
        assertEquals(ORGANIZER, edited.getCreatorId());
        assertEquals(TITLE, edited.getTitle());
        assertEquals("Room 2", edited.getDescription());
        assertEquals(6, edited.getCapacity());
        assertEquals(LATER_START, edited.getStartsAt());
        assertFalse(edited.isCancelled());
        assertTrue(event.cancel().withDetails(TITLE, "", 6, LATER_START).isCancelled());
    }

    @Test
    void sameDetailsIgnoreIdentityAndCancellation() {
        assertTrue(event.hasSameDetailsAs(event.cancel()));
        assertTrue(event.hasSameDetailsAs(event.withDetails("Review", "Bring notes", 4, STARTS_AT)));
        assertFalse(event.hasSameDetailsAs(event.withDetails(TITLE, "Bring notes", 4, STARTS_AT)));
        assertFalse(event.hasSameDetailsAs(event.withDetails("Review", "", 4, STARTS_AT)));
        assertFalse(event.hasSameDetailsAs(event.withDetails("Review", "Bring notes", 5, STARTS_AT)));
        assertFalse(event.hasSameDetailsAs(event.withDetails("Review", "Bring notes", 4, LATER_START)));
    }

    @Test
    void editingFollowsThePublishingRules() {
        assertThrows(IllegalArgumentException.class, () -> event.withDetails(" ", "", 4, STARTS_AT));
        assertThrows(IllegalArgumentException.class, () -> event.withDetails(TITLE, "", 0, STARTS_AT));
        assertThrows(IllegalArgumentException.class, () -> event.withDetails(TITLE, "", 101, STARTS_AT));
    }

    @Test
    void joinAndLeaveNoticesGoToTheOrganizerAndEveryoneGoingExceptTheStudentWhoActed() {
        assertEquals(List.of(ORGANIZER, "u-alex"),
                event.noticeRecipients(List.of("u-alex", ORGANIZER, "u-gracie"), "u-gracie"));
        assertEquals(List.of(ORGANIZER), event.noticeRecipients(List.of(), "u-gracie"));
        assertEquals(List.of("u-alex"), event.noticeRecipients(List.of(ORGANIZER, "u-alex"), ORGANIZER));
    }

    @Test
    void startAndOrganizerChecks() {
        assertFalse(event.hasStartedAt(BEFORE_START));
        assertTrue(event.hasStartedAt(STARTS_AT));
        assertTrue(event.hasStartedAt(LATER_START));
        assertTrue(event.isOrganizer(ORGANIZER));
        assertFalse(event.isOrganizer("u-gracie"));
    }
}
