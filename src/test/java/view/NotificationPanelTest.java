package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.time.ZoneId;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.notifications.MarkNotificationReadController;
import interface_adapter.notifications.MarkNotificationReadPresenter;
import interface_adapter.notifications.NotificationViewModel;
import interface_adapter.notifications.ViewNotificationsController;
import interface_adapter.notifications.ViewNotificationsPresenter;
import use_case.mark_notification_read.MarkNotificationReadInteractor;
import use_case.view_notifications.ViewNotificationsInteractor;

/** Headless Swing tests for notification actions and account changes. */
class NotificationPanelTest {
    private static final String OWNER = "user-one";
    private static final String NOTICE = "notice-one";

    @Test
    void selectingAndReadingUpdatesTheTableAndBell() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(NotificationPanelTest::verifyReadUpdatesTableAndBell);
    }

    private static void verifyReadUpdatesTableAndBell() {
        final Fixture fixture = new Fixture();
        fixture.signIn(OWNER);
        fixture.panel.refreshData();
        final JTable table = (JTable) find(fixture.panel, "notificationTable");
        final JButton button = (JButton) find(fixture.panel, "markNotificationRead");
        assertEquals(1, table.getRowCount());
        assertTrue(fixture.bell.getText().endsWith("(1)"));
        table.setRowSelectionInterval(0, 0);
        assertTrue(button.isEnabled());
        button.doClick();
        assertEquals("Read", table.getValueAt(0, 0));
        assertTrue(fixture.bell.getText().endsWith("(0)"));
        assertFalse(button.isEnabled());
    }

    @Test
    void accountSwitchAndLogoutClearPreviousRows() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(NotificationPanelTest::verifyAccountSwitchAndLogout);
    }

    private static void verifyAccountSwitchAndLogout() {
        final Fixture fixture = new Fixture();
        fixture.signIn(OWNER);
        fixture.panel.refreshData();
        final JTable table = (JTable) find(fixture.panel, "notificationTable");
        fixture.signIn("user-two");
        assertEquals(0, table.getRowCount());
        assertTrue(fixture.bell.getText().endsWith("(0)"));
        fixture.session.setState(SessionState.loggedOut());
        fixture.session.firePropertyChanged();
        assertFalse(fixture.bell.isEnabled());
    }

    @Test
    void refreshPreservesSelectionAndOpeningMarksRead() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(NotificationPanelTest::verifyOpenAndRefresh);
    }

    private static void verifyOpenAndRefresh() {
        final Fixture fixture = new Fixture();
        fixture.signIn(OWNER);
        fixture.panel.refreshData();
        final JTable table = (JTable) find(fixture.panel, "notificationTable");
        fixture.panel.setOpenAction((type, target) -> {
            assertEquals("EVENT_REMINDER", type);
            assertEquals("event-one", target);
            return true;
        });
        table.setRowSelectionInterval(0, 0);
        fixture.panel.refreshData();
        assertEquals(0, table.getSelectedRow());
        final JButton open = (JButton) find(fixture.panel, "openNotificationTarget");
        open.doClick();
        assertTrue(fixture.dao.findNotificationsByUser(OWNER).get(0).isRead());
    }

    @Test
    void unavailableTargetDoesNotMarkRead() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(NotificationPanelTest::verifyUnavailableTarget);
    }

    private static void verifyUnavailableTarget() {
        final Fixture fixture = new Fixture();
        fixture.signIn(OWNER);
        fixture.panel.refreshData();
        fixture.panel.setOpenAction((type, target) -> {
            return false;
        });
        final JTable table = (JTable) find(fixture.panel, "notificationTable");
        table.setRowSelectionInterval(0, 0);
        final JButton open = (JButton) find(fixture.panel, "openNotificationTarget");
        open.doClick();
        assertFalse(fixture.dao.findNotificationsByUser(OWNER).get(0).isRead());
    }

    static Component find(Component component, String name) {
        Component found = null;
        if (name.equals(component.getName())) {
            found = component;
        }
        else if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (found == null) {
                    found = find(child, name);
                }
            }
        }
        return found;
    }

    private static final class Fixture {
        private final SessionViewModel session = new SessionViewModel();
        private final InMemoryNotificationDataAccess dao = new InMemoryNotificationDataAccess();
        private final NotificationViewModel model = new NotificationViewModel(session, Runnable::run);
        private final NotificationPanel panel;
        private final NotificationBell bell;

        private Fixture() {
            dao.addNotification(new Notification(NOTICE, OWNER, NotificationType.EVENT_REMINDER,
                    "Review starts soon", "event-one", Instant.EPOCH, false));
            final ViewNotificationsController viewController = new ViewNotificationsController(
                    new ViewNotificationsInteractor(dao, new ViewNotificationsPresenter(model, ZoneId.of("UTC"))));
            final MarkNotificationReadController readController = new MarkNotificationReadController(
                    new MarkNotificationReadInteractor(dao, new MarkNotificationReadPresenter(model)));
            panel = new NotificationPanel(model, viewController, readController, Runnable::run);
            bell = new NotificationBell(model, panel::refreshData);
        }

        private void signIn(String userId) {
            session.setState(SessionState.loggedIn(userId, userId, userId));
            session.firePropertyChanged();
        }
    }
}
