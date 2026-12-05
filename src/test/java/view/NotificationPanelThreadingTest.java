package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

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

/** Regression coverage for the worker-to-EDT notification flow. */
class NotificationPanelThreadingTest {
    private static final String OWNER = "user-one";
    private static final String NOTICE = "notice-one";
    private static final String OTHER = "user-two";
    private static final long TIMEOUT_SECONDS = 5;

    @Test
    void loginTriggeredRefreshPublishesOnEdt() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = createFixture(() -> { });
        final AtomicBoolean offEdt = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            fixture.table.getModel().addTableModelListener(event -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    offEdt.set(true);
                }
            });
        });
        fixture.signIn(OWNER);
        takeNext(fixture).run();
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(offEdt.get());
            assertEquals(1, fixture.table.getRowCount());
            assertEquals("Unread", fixture.table.getValueAt(0, 0));
            assertTrue(fixture.bell.getText().endsWith("(1)"));
        });
    }

    @Test
    void queuedRefreshRechecksOwnerBeforePublishing() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = createFixture(() -> { });
        fixture.signIn(OWNER);
        final Runnable refresh = takeNext(fixture);
        SwingUtilities.invokeAndWait(() -> {
            CompletableFuture.runAsync(refresh).join();
            fixture.signIn(OTHER);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(OTHER, fixture.model.getState().getOwnerUserId());
            assertEquals(0, fixture.table.getRowCount());
        });
    }

    @Test
    void successfulWorkerWritePublishesOnEdt() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = createFixture(() -> { });
        final AtomicBoolean offEdt = new AtomicBoolean();
        fixture.signIn(OWNER);
        takeNext(fixture).run();
        SwingUtilities.invokeAndWait(() -> {
            fixture.table.getModel().addTableModelListener(event -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    offEdt.set(true);
                }
            });
            fixture.table.setRowSelectionInterval(0, 0);
            fixture.button.doClick(0);
        });
        takeNext(fixture).run();
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(offEdt.get());
            assertEquals("Read", fixture.table.getValueAt(0, 0));
            assertTrue(fixture.bell.getText().endsWith("(0)"));
        });
    }

    @Test
    void blockedWriteLeavesEdtResponsiveAndDiscardsOldAccountResult()
            throws InterruptedException, InvocationTargetException {
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final Fixture fixture = createFixture(() -> {
            started.countDown();
            awaitRelease(release);
        });
        fixture.signIn(OWNER);
        takeNext(fixture).run();
        SwingUtilities.invokeAndWait(() -> {
            fixture.table.setRowSelectionInterval(0, 0);
            assertTrue(fixture.button.isEnabled());
            fixture.button.doClick(0);
            assertFalse(fixture.button.isEnabled());
        });
        final CompletableFuture<Void> write = CompletableFuture.runAsync(takeNext(fixture));
        try {
            assertTrue(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            final CountDownLatch responsive = new CountDownLatch(1);
            SwingUtilities.invokeLater(responsive::countDown);
            assertTrue(responsive.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                fixture.signIn(OTHER);
                assertEquals(0, fixture.table.getRowCount());
            });
        }
        finally {
            release.countDown();
        }
        write.join();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(OTHER, fixture.model.getState().getOwnerUserId());
            assertEquals(0, fixture.table.getRowCount());
            assertTrue(fixture.bell.getText().endsWith("(0)"));
        });
        assertTrue(fixture.dao.findNotificationsByUser(OWNER).get(0).isRead());
    }

    private static Fixture createFixture(Runnable beforeWrite)
            throws InterruptedException, InvocationTargetException {
        final AtomicReference<Fixture> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            result.set(new Fixture(beforeWrite));
        });
        return result.get();
    }

    private static Runnable takeNext(Fixture fixture) throws InterruptedException, InvocationTargetException {
        final AtomicReference<Runnable> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, fixture.tasks.size());
            result.set(fixture.tasks.remove(0));
        });
        return result.get();
    }

    private static void awaitRelease(CountDownLatch release) {
        try {
            if (!release.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting for the test to release the write.");
            }
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        }
    }

    private static void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        }
        else {
            SwingUtilities.invokeLater(task);
        }
    }

    private static final class Fixture {
        private final List<Runnable> tasks = new ArrayList<>();
        private final SessionViewModel session = new SessionViewModel();
        private final InMemoryNotificationDataAccess dao = new InMemoryNotificationDataAccess();
        private final NotificationViewModel model = new NotificationViewModel(session,
                NotificationPanelThreadingTest::runOnEdt);
        private final NotificationBell bell;
        private final JTable table;
        private final JButton button;

        private Fixture(Runnable beforeWrite) {
            dao.addNotification(new Notification(NOTICE, OWNER, NotificationType.EVENT_REMINDER,
                    "Review starts soon", "event-one", Instant.EPOCH, false));
            final ViewNotificationsController viewController = new ViewNotificationsController(
                    new ViewNotificationsInteractor(dao, new ViewNotificationsPresenter(model, ZoneId.of("UTC"))));
            final MarkNotificationReadController readController = new MarkNotificationReadController(
                    new MarkNotificationReadInteractor((userId, notificationId) -> {
                        beforeWrite.run();
                        return dao.markAsRead(userId, notificationId);
                    }, new MarkNotificationReadPresenter(model)));
            final NotificationPanel panel = new NotificationPanel(model, viewController, readController, tasks::add);
            bell = new NotificationBell(model, panel::refreshData);
            table = (JTable) NotificationPanelTest.find(panel, "notificationTable");
            button = (JButton) NotificationPanelTest.find(panel, "markNotificationRead");
            session.addPropertyChangeListener(event -> {
                if (SessionViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
                    panel.refreshData();
                }
            });
        }

        private void signIn(String userId) {
            session.setState(SessionState.loggedIn(userId, userId, userId));
            session.firePropertyChanged();
        }
    }
}
