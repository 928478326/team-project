package use_case.view_notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;

class ViewNotificationsInteractorTest {
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");
    private static final long ONE_MINUTE = 60L;

    private InMemoryNotificationDataAccess dataAccess;
    private TestPresenter presenter;
    private ViewNotificationsInteractor interactor;

    @BeforeEach
    void setUp() {
        dataAccess = new InMemoryNotificationDataAccess();
        presenter = new TestPresenter();
        interactor = new ViewNotificationsInteractor(dataAccess, presenter);
    }

    private Notification createNotification(String id, String userId, Instant time, boolean read) {
        return new Notification(id, userId, NotificationType.EVENT_REMINDER,
                "Test notification", "event1", time, read);
    }

    @Test
    void returnsNotificationsNewestFirst() {
        dataAccess.addNotification(createNotification("n1", "user1", NOW, false));
        dataAccess.addNotification(createNotification("n2", "user1", NOW.plusSeconds(ONE_MINUTE), true));
        interactor.execute(new ViewNotificationsInputData("user1"));
        assertNotNull(presenter.outputData);
        assertNull(presenter.errorMessage);
        assertEquals(2, presenter.outputData.getNotifications().size());
        assertEquals("n2", presenter.outputData.getNotifications().get(0).getNotificationId());
        assertEquals("n1", presenter.outputData.getNotifications().get(1).getNotificationId());
    }

    @Test
    void countsOnlyUnreadNotifications() {
        dataAccess.addNotification(createNotification("n1", "user1", NOW, false));
        dataAccess.addNotification(createNotification("n2", "user1", NOW, true));
        dataAccess.addNotification(createNotification("n3", "user1", NOW, false));
        interactor.execute(new ViewNotificationsInputData("user1"));
        assertEquals(2L, presenter.outputData.getUnreadCount());
    }

    @Test
    void doesNotReturnAnotherUsersNotifications() {
        dataAccess.addNotification(createNotification("n1", "user1", NOW, false));
        dataAccess.addNotification(createNotification("n2", "user2", NOW, false));
        interactor.execute(new ViewNotificationsInputData("user1"));
        assertEquals("user1", presenter.outputData.getUserId());
        assertEquals(1, presenter.outputData.getNotifications().size());
        assertEquals("n1", presenter.outputData.getNotifications().get(0).getNotificationId());
    }

    @Test
    void returnsEmptyListWhenUserHasNoNotifications() {
        interactor.execute(new ViewNotificationsInputData("user1"));
        assertNotNull(presenter.outputData);
        assertTrue(presenter.outputData.getNotifications().isEmpty());
        assertEquals(0L, presenter.outputData.getUnreadCount());
        assertNull(presenter.errorMessage);
    }

    @Test
    void rejectsMissingUserId() {
        interactor.execute(new ViewNotificationsInputData(" "));
        assertNull(presenter.outputData);
        assertEquals("Sign in to view your notifications.", presenter.errorMessage);
    }

    @Test
    void handlesDataAccessFailure() {
        final ViewNotificationsDataAccessInterface failingDataAccess = userId -> {
            throw new IllegalStateException("Database unavailable");
        };
        final ViewNotificationsInteractor failingInteractor =
                new ViewNotificationsInteractor(failingDataAccess, presenter);
        failingInteractor.execute(new ViewNotificationsInputData("user1"));
        assertNull(presenter.outputData);
        assertEquals("Could not load notifications. Please try again.", presenter.errorMessage);
    }

    /**
     * Test double recording the interactor's output.
     */
    private static final class TestPresenter implements ViewNotificationsOutputBoundary {
        private ViewNotificationsOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ViewNotificationsOutputData result) {
            this.outputData = result;
        }

        @Override
        public void prepareFailView(String userId, String message) {
            this.errorMessage = message;
        }
    }
}
