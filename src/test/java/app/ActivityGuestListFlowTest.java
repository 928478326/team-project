package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import javax.swing.JButton;
import javax.swing.JLabel;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import view.MainShellView;
import view.SwingTestSupport;

/** A student going to an activity opens who is going from its details, then goes back to it. */
class ActivityGuestListFlowTest {
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");
    private static final String EVENT = "e-guest-list";
    private static final String PEOPLE = "activityPeople";

    @Test
    void aStudentGoingOpensTheGuestListFromTheActivityAndComesBack() throws Exception {
        final MainShellView shell = openAsAlex(false);

        SwingTestSupport.awaitControl(() -> onScreen(button(shell, PEOPLE), shell));
        SwingTestSupport.onEdt(() -> {
            button(shell, PEOPLE).doClick();
            assertTrue(showsLabel(shell, "Loading people..."), "The guest list must open in place of the activity.");
            assertFalse(onScreen(button(shell, PEOPLE), shell));
            SwingTestSupport.find(shell, JButton.class, item -> "Back to activity".equals(item.getText())).doClick();
            assertFalse(showsLabel(shell, "Loading people..."));
            assertTrue(onScreen(button(shell, PEOPLE), shell));
            return null;
        });
    }

    @Test
    void aNewlyPublishedActivityListsItsOrganizerOnce() throws Exception {
        final MainShellView shell = openAsAlex(true);

        SwingTestSupport.awaitControl(() -> onScreen(button(shell, PEOPLE), shell));
        SwingTestSupport.onEdt(() -> {
            button(shell, PEOPLE).doClick();
            return null;
        });
        SwingTestSupport.awaitControl(() -> showsLabel(shell, "Guests (1)"));
        SwingTestSupport.onEdt(() -> {
            assertEquals(1, people(shell, "Gracie"), "The organizer is going but must be listed once.");
            assertEquals(1, people(shell, "Alex (you)"));
            return null;
        });
    }

    private static MainShellView openAsAlex(boolean displayable) throws Exception {
        final InMemoryDataAccessBundle campus = new InMemoryDataAccessBundle();
        campus.createEventDataAccess().saveEventWithOrganizer(new Event(EVENT, Community.STUDY_ID, "u-gracie",
                "Reading group", "Chapter 4", 4, NOW.plusSeconds(86_400)), NOW);
        campus.joinEventDataAccess().joinAtomically("u-alex", EVENT, NOW);
        final SessionViewModel session = new SessionViewModel();
        return SwingTestSupport.onEdt(() -> {
            final MainShellView view = new MainShellView(session);
            if (displayable) {
                view.addNotify();
            }
            showActivity(view, session, campus);
            return view;
        });
    }

    private static void showActivity(MainShellView view, SessionViewModel session, InMemoryDataAccessBundle campus) {
        final CommunityFeature feature = new CommunityFeature(view, session);
        feature.wire(campus, Clock.fixed(NOW, ZoneOffset.UTC), AppBuilder.TORONTO_ZONE);
        session.setState(SessionState.loggedIn("u-alex", "alex", "Alex"));
        session.firePropertyChanged();
        feature.openActivity(EVENT);
    }

    private static JButton button(Container root, String name) {
        return SwingTestSupport.find(root, JButton.class, item -> name.equals(item.getName()));
    }

    private static int people(Container root, String caption) {
        int count = 0;
        for (Component child : root.getComponents()) {
            if (child instanceof JButton && (caption + " - View profile")
                    .equals(((JButton) child).getAccessibleContext().getAccessibleName())) {
                count++;
            }
            else if (child instanceof Container) {
                count += people((Container) child, caption);
            }
        }
        return count;
    }

    private static boolean showsLabel(Container root, String text) {
        boolean found = false;
        for (Component child : root.getComponents()) {
            if (!found && child.isVisible()) {
                found = child instanceof JLabel && text.equals(((JLabel) child).getText())
                        || child instanceof Container && showsLabel((Container) child, text);
            }
        }
        return found;
    }

    private static boolean onScreen(Component component, Component root) {
        Component next = component;
        while (next != null && next != root && next.isVisible()) {
            next = next.getParent();
        }
        return next == root;
    }
}
