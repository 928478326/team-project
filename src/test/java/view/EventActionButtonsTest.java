package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CancelEventController;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.EditEventController;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.edit_event.EditEventInputData;

/** The organizer's edit and cancel buttons on an activity's details. */
class EventActionButtonsTest {
    private static final String OWNER = "student-one";
    private static final String HOST = "host";
    private static final String EVENT_ID = "event-one";
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");
    private static final String JOIN = "Join event";
    private static final String EDIT = "Edit details";
    private static final String CANCEL = "Cancel event";
    private static final String TOO_SMALL = "Capacity cannot be below the 2 students who joined.";

    @Test
    void theOrganizerCanEditOrCancelUntilTheEventIsCancelled() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(OWNER, false, false));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(fixture.button(EDIT).isVisible());
            assertTrue(fixture.button(CANCEL).isVisible());
        });

        fixture.show(fixture.row(OWNER, true, true));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(fixture.button(EDIT).isVisible());
            assertFalse(fixture.button(CANCEL).isVisible());
            assertFalse(fixture.button(JOIN).isVisible());
            assertTrue(SwingTestSupport.find(fixture.view, JLabel.class,
                    label -> "Cancelled".equals(label.getText())).isVisible());
        });
    }

    @Test
    void otherStudentsSeeNoOrganizerActions() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(HOST, true, false));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(fixture.button(EDIT).isVisible());
            assertFalse(fixture.button(CANCEL).isVisible());
        });
    }

    @Test
    void editingShowsTheReasonAgainUntilTheChangeIsSaved() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(OWNER, false, false));
        fixture.dialogs.edits.add(new EventEditFields("Review", "Notes", "1", "2026-12-07 10:30", "2026-12-07 12:00"));
        fixture.dialogs.edits.add(new EventEditFields("Review", "Notes", "3", "2026-12-07 10:30", "2026-12-07 12:00"));

        fixture.click(EDIT, () -> true);

        assertEquals(List.of("edit 1 until 2026-12-07 12:00", "edit 3 until 2026-12-07 12:00"), fixture.calls);
        assertEquals(List.of("", TOO_SMALL), fixture.dialogs.problems);
        assertEquals("2026-12-07 10:30", fixture.dialogs.firstFields.getStartsAt());
        assertEquals("2026-12-07 11:30", fixture.dialogs.firstFields.getEndsAt());
        assertEquals("2", fixture.dialogs.firstFields.getCapacity());
    }

    @Test
    void theOrganizerCancelsAfterConfirmingAndClosingTheEditDialogSavesNothing() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(OWNER, false, false));
        fixture.click(EDIT, () -> true);
        assertTrue(fixture.calls.isEmpty());
        fixture.click(CANCEL, () -> false);
        assertTrue(fixture.calls.isEmpty());
        fixture.click(CANCEL, () -> true);
        assertEquals(List.of("cancel " + EVENT_ID), fixture.calls);
    }

    @Test
    void leavingTheActivityDuringConfirmationCancelsNothing() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(OWNER, false, false));
        fixture.click(CANCEL, () -> {
            fixture.view.openDirectory();
            return true;
        });
        assertTrue(fixture.calls.isEmpty());
    }

    @Test
    void switchingAccountsDuringConfirmationCancelsNothing() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.show(fixture.row(OWNER, false, false));
        fixture.click(CANCEL, () -> {
            fixture.session.setState(SessionState.loggedIn(HOST, HOST, HOST));
            return true;
        });
        assertTrue(fixture.calls.isEmpty());
    }

    private static final class Fixture {
        private final SessionViewModel session = new SessionViewModel();
        private final CommunityEventsViewModel model = new CommunityEventsViewModel();
        private final List<String> calls = new ArrayList<>();
        private final FakeDialogs dialogs = new FakeDialogs();
        private CommunityEventsView view;

        private Fixture() throws Exception {
            SwingUtilities.invokeAndWait(this::build);
        }

        private void build() {
            session.setState(SessionState.loggedIn(OWNER, OWNER, OWNER));
            view = new CommunityEventsView(model, session);
            final EventActionButtons buttons = new EventActionButtons(model, session,
                    new EditEventController(this::edit),
                    new CancelEventController(input -> calls.add("cancel " + input.getEventId())));
            buttons.setDialogs(dialogs);
            buttons.attachTo(view);
            view.selectEvent(EVENT_ID);
        }

        /** Rejects a limit of 1 the way the edit use case does, and accepts anything else. */
        private void edit(EditEventInputData input) {
            calls.add("edit " + input.getCapacityText() + " until " + input.getEndsAtLocalText());
            String problem = "";
            if ("1".equals(input.getCapacityText())) {
                problem = TOO_SMALL;
            }
            model.getState().setErrorMessage(problem);
        }

        private EventRow row(String creatorId, boolean joined, boolean cancelled) {
            Event event = new Event(EVENT_ID, "study", creatorId, "Review", "Notes", 2, START);
            if (cancelled) {
                event = event.cancel();
            }
            return new EventRow(new EventItem(event, "Study", "Host", 1, joined, !cancelled), "Monday");
        }

        private void show(EventRow row) throws Exception {
            SwingUtilities.invokeAndWait(() -> {
                model.getState().setEvents(List.of(row));
                model.firePropertyChanged();
            });
        }

        private JButton button(String text) {
            return SwingTestSupport.find(view, JButton.class, item -> text.equals(item.getText()));
        }

        private void click(String text, BooleanSupplier answer) throws Exception {
            dialogs.answer = answer;
            SwingUtilities.invokeAndWait(() -> {
                final JButton button = button(text);
                assertTrue(button.isVisible());
                button.doClick(0);
            });
        }
    }

    private static final class FakeDialogs implements EventActionDialogs {
        private final Deque<EventEditFields> edits = new ArrayDeque<>();
        private final List<String> problems = new ArrayList<>();
        private BooleanSupplier answer = () -> false;
        private EventEditFields firstFields;

        @Override
        public boolean confirm(Component parent, String title, String message) {
            return answer.getAsBoolean();
        }

        @Override
        public Optional<EventEditFields> edit(Component parent, EventEditFields fields, String problem) {
            if (firstFields == null) {
                firstFields = fields;
            }
            problems.add(problem);
            return Optional.ofNullable(edits.pollFirst());
        }
    }
}
