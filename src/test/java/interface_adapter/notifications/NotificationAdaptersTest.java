package interface_adapter.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.mark_notification_read.MarkNotificationReadInteractor;
import use_case.view_notifications.ViewNotificationsInteractor;
import use_case.view_notifications.ViewNotificationsOutputData;

class NotificationAdaptersTest {
    private SessionViewModel session;
    private NotificationViewModel model;
    private ViewNotificationsController viewController;
    private MarkNotificationReadController markController;
    private ViewNotificationsPresenter presenter;
    private Notification notification;

    @BeforeEach
    void setUp() {
        session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u1", "user1", "User 1"));
        model = new NotificationViewModel(session, Runnable::run);
        final InMemoryNotificationDataAccess dao = new InMemoryNotificationDataAccess();
        notification = new Notification("n1", "u1", NotificationType.NEW_MESSAGE,
                "Hello", "m1", Instant.parse("2026-12-01T15:00:00Z"), false);
        dao.addNotification(notification);
        presenter = new ViewNotificationsPresenter(model, ZoneId.of("America/Toronto"));
        viewController = new ViewNotificationsController(new ViewNotificationsInteractor(dao, presenter));
        markController = new MarkNotificationReadController(new MarkNotificationReadInteractor(dao,
                new MarkNotificationReadPresenter(model)));
    }

    @Test
    void loadsAndFormatsCurrentUsersNotifications() {
        viewController.execute(session.getState().getUserId());
        assertEquals(1L, model.getState().getUnreadCount());
        assertEquals("Dec 1, 2026 10:00", model.getState().getRows().get(0).getFormattedTime());
        assertEquals("NEW_MESSAGE", model.getState().getRows().get(0).getType());
    }

    @Test
    void marksReadAndUpdatesCountWithoutDoubleDecrement() {
        viewController.execute(session.getState().getUserId());
        markController.execute(session.getState().getUserId(), "n1");
        markController.execute(session.getState().getUserId(), "n1");
        assertTrue(model.getState().getRows().get(0).isRead());
        assertEquals(0L, model.getState().getUnreadCount());
        viewController.execute(session.getState().getUserId());
        assertTrue(model.getState().getRows().get(0).isRead());
    }

    @Test
    void clearsRowsOnAccountSwitchAndIgnoresPreviousUsersOutput() {
        viewController.execute(session.getState().getUserId());
        session.setState(SessionState.loggedIn("u2", "user2", "User 2"));
        session.firePropertyChanged();
        presenter.prepareSuccessView(new ViewNotificationsOutputData("u1",
                List.of(new ViewNotificationsOutputData.NotificationItem(notification)), 1L));
        assertEquals("u2", model.getState().getOwnerUserId());
        assertTrue(model.getState().getRows().isEmpty());
        viewController.execute(session.getState().getUserId());
        assertEquals(0L, model.getState().getUnreadCount());
    }

    @Test
    void clearsRowsOnLogout() {
        viewController.execute(session.getState().getUserId());
        session.setState(SessionState.loggedOut());
        session.firePropertyChanged();
        assertTrue(model.getState().getRows().isEmpty());
        assertEquals(0L, model.getState().getUnreadCount());
    }

    @Test
    void failedMarkReadKeepsExistingRows() {
        viewController.execute(session.getState().getUserId());
        markController.execute(session.getState().getUserId(), "missing");
        assertEquals(1L, model.getState().getUnreadCount());
        assertEquals("Notification not found.", model.getState().getErrorMessage());
    }
}
