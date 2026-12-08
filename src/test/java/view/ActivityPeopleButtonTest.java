package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JButton;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

/** The guest list icon shows only to the organizer and the students going. */
class ActivityPeopleButtonTest {
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");
    private static final String VIEWER = "u-viewer";
    private static final String OTHER = "u-other";

    @Test
    void onlyTheOrganizerAndStudentsGoingSeeTheGuestListIcon() throws Exception {
        final SessionViewModel session = new SessionViewModel();
        session.setState(SessionState.loggedIn(VIEWER, "viewer", "Viewer"));
        final EventRow going = row(OTHER, true);
        final EventRow hosting = row(VIEWER, false);
        final EventRow notGoing = row(OTHER, false);

        final List<Boolean> shown = SwingTestSupport.onEdt(() -> showFor(session, going, hosting, notGoing, null));

        assertEquals(List.of(false, true, true, false, false, false, true), shown);
    }

    @Test
    void everyActionOnTheDetailsHearsWhichActivityIsShown() throws Exception {
        final EventRow shown = row(VIEWER, true);

        final List<String> heard = SwingTestSupport.onEdt(() -> {
            final ActivityDetails details = new ActivityDetails(new JButton("Back"), new JButton("Join"));
            final List<String> seen = new ArrayList<>();
            details.setEventActions(row -> seen.add("edit " + describe(row)), new JButton("Edit details"));
            details.setEventActions(row -> seen.add("people " + describe(row)), new JButton("People"));
            details.showRow(shown, null);
            return seen;
        });

        assertEquals(List.of("edit none", "people none", "edit event-1", "people event-1"), heard);
    }

    private static List<Boolean> showFor(SessionViewModel session, EventRow going, EventRow... others) {
        final ActivityPeopleButton people = new ActivityPeopleButton(session, (owner, id) -> {
            throw new AssertionError("Only a click loads the guest list.");
        });
        final List<Boolean> seen = new ArrayList<>();
        seen.add(people.isVisible());
        people.display(going);
        seen.add(people.isVisible() && people.isEnabled());
        for (EventRow row : Arrays.asList(others)) {
            people.display(row);
            seen.add(people.isVisible() && people.isEnabled());
        }
        session.setState(SessionState.loggedOut());
        people.display(going);
        seen.add(people.isVisible());
        seen.add("See who's going".equals(people.getToolTipText()) && people.getText().isEmpty());
        return seen;
    }

    private static EventRow row(String creatorId, boolean joined) {
        final Event event = new Event("event-1", "study", creatorId, "Review", "", 4, START);
        return new EventRow(new EventItem(event, "Study", "Host", 1, joined, true), "Monday");
    }

    private static String describe(EventRow row) {
        String id = "none";
        if (row != null) {
            id = row.getEventId();
        }
        return id;
    }
}
