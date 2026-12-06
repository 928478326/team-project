package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.Notification;
import entity.NotificationType;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.notifications.MarkNotificationReadController;
import interface_adapter.notifications.NotificationViewModel;
import interface_adapter.notifications.RemindEventsPresenter;
import interface_adapter.notifications.ViewNotificationsController;
import interface_adapter.notifications.ViewNotificationsPresenter;
import use_case.view_notifications.ViewNotificationsOutputData;

/** Exercises a blocked reminder refresh, duplicate requests, and an account switch. */
class NotificationReminderThreadingTest {
    private static final String FIRST = "user-one";
    private static final String SECOND = "user-two";
    private static final long TIMEOUT_SECONDS = 5;
    private final CountDownLatch started = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);
    private final CountDownLatch secondStarted = new CountDownLatch(1);
    private final CountDownLatch secondPublished = new CountDownLatch(1);
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicBoolean offEdt = new AtomicBoolean();
    private final AtomicBoolean oldResult = new AtomicBoolean();
    private final SessionViewModel session = new SessionViewModel();
    private NotificationViewModel model;
    private NotificationPanel panel;

    @Test
    void blockedSyncDoesNotFreezeEdtAndNewOwnerIsRefreshedOnce()
            throws InterruptedException, InvocationTargetException {
        final ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            SwingUtilities.invokeAndWait(() -> {
                initialize(worker);
                panel.refreshData();
            });
            assertTrue(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            final CountDownLatch responsive = new CountDownLatch(1);
            SwingUtilities.invokeLater(responsive::countDown);
            assertTrue(responsive.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(this::switchAccountDuringRefresh);
            release.countDown();
            assertTrue(secondStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            assertTrue(secondPublished.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(SECOND, model.getState().getOwnerUserId());
                assertFalse(offEdt.get());
                assertFalse(oldResult.get());
                assertEquals(2, calls.get());
            });
        }
        finally {
            release.countDown();
            worker.shutdownNow();
        }
    }

    private void initialize(ExecutorService worker) {
        signIn(FIRST);
        model = new NotificationViewModel(session, NotificationReminderThreadingTest::runOnEdt);
        final ViewNotificationsPresenter presenter = new ViewNotificationsPresenter(model, ZoneId.of("UTC"));
        final RemindEventsPresenter reminders = new RemindEventsPresenter(model, userId -> {
            final Notification notification = new Notification("notice-" + userId, userId,
                    NotificationType.EVENT_REMINDER, "Reminder", "event-one", Instant.EPOCH, false);
            presenter.prepareSuccessView(new ViewNotificationsOutputData(userId,
                    List.of(new ViewNotificationsOutputData.NotificationItem(notification)), 1L));
        });
        panel = new NotificationPanel(model, new ViewNotificationsController(input -> { }),
                new MarkNotificationReadController(input -> { }), worker);
        panel.setRefreshAction(userId -> {
            blockFirstRefresh(userId);
            reminders.prepareSuccessView(userId);
        });
        model.addPropertyChangeListener(event -> {
            observePublication();
        });
    }

    private void observePublication() {
        if (!SwingUtilities.isEventDispatchThread()) {
            offEdt.set(true);
        }
        if (!model.getState().getRows().isEmpty()) {
            if (SECOND.equals(model.getState().getOwnerUserId())) {
                secondPublished.countDown();
            }
            else {
                oldResult.set(true);
            }
        }
    }

    private void blockFirstRefresh(String userId) {
        calls.incrementAndGet();
        if (FIRST.equals(userId)) {
            started.countDown();
            awaitRelease();
        }
        else {
            secondStarted.countDown();
        }
    }

    private void switchAccountDuringRefresh() {
        panel.refreshData();
        panel.refreshData();
        assertEquals(1, calls.get());
        signIn(SECOND);
        panel.refreshData();
        panel.refreshData();
        assertEquals(1, calls.get());
        assertEquals(SECOND, model.getState().getOwnerUserId());
    }

    private void signIn(String userId) {
        session.setState(SessionState.loggedIn(userId, userId, userId));
        session.firePropertyChanged();
    }

    private void awaitRelease() {
        try {
            if (!release.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting for the test to release reminder sync.");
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
}
