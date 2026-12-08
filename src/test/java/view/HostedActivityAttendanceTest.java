package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

/** The organizer of an activity is shown as hosting it and cannot cancel their RSVP. */
class HostedActivityAttendanceTest {
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");
    private static final String VIEWER = "u-viewer";
    private static final String CHECK = "\u2713";

    @Test
    void theOrganizerIsHostingAndOnlyOtherStudentsCanCancelTheirRsvp() throws Exception {
        final EventRow hosted = joinedRow(new Event("event-hosted", "study", VIEWER, "Review", "", 4, START));
        final EventRow attended = joinedRow(new Event("event-attended", "study", "u-other", "Review", "", 4, START));

        final List<String> seen = SwingTestSupport.onEdt(() -> {
            final ActivityAttendance attendance = new ActivityAttendance(
                    new JButton("Join"), new JButton("My plans"), new JButton("Edit details"));
            attendance.enableCancellation(() -> { }, row -> VIEWER.equals(row.getCreatorId()));
            attendance.display(hosted, false);
            final String asHost = describe(attendance);
            attendance.display(attended, false);
            return List.of(asHost, describe(attendance));
        });

        assertEquals(List.of(CHECK + "  You're hosting, Cancel RSVP hidden",
                CHECK + "  You're going, Cancel RSVP shown"), seen);
    }

    private static EventRow joinedRow(Event event) {
        return new EventRow(new EventItem(event, "Study", "Host", 1, true, true), "Monday");
    }

    private static String describe(ActivityAttendance attendance) {
        final JLabel status = SwingTestSupport.find(attendance, JLabel.class, label -> label.isVisible());
        final JButton cancel = SwingTestSupport.find(attendance, JButton.class,
                button -> "Cancel RSVP".equals(button.getText()));
        String visibility = "hidden";
        if (cancel.isVisible()) {
            visibility = "shown";
        }
        return status.getText() + ", Cancel RSVP " + visibility;
    }
}
