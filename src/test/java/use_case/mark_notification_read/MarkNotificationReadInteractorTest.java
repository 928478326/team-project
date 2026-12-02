package use_case.mark_notification_read;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;

class MarkNotificationReadInteractorTest {
    private InMemoryNotificationDataAccess dao;
    private RecordingPresenter presenter;
    private MarkNotificationReadInteractor interactor;

    @BeforeEach
    void setUp() {
        dao = new InMemoryNotificationDataAccess();
        dao.addNotification(new Notification("n1", "u1", NotificationType.NEW_MESSAGE,
                "Hello", "m1", Instant.EPOCH, false));
        presenter = new RecordingPresenter();
        interactor = new MarkNotificationReadInteractor(dao, presenter);
    }

    @Test
    void marksOwnedNotificationRead() {
        interactor.execute(new MarkNotificationReadInputData("u1", "n1"));
        assertTrue(dao.findNotificationsByUser("u1").get(0).isRead());
        assertEquals("n1", presenter.result.getNotificationId());
        assertEquals("u1", presenter.result.getUserId());
        assertNull(presenter.error);
    }

    @Test
    void repeatedRequestIsIdempotent() {
        interactor.execute(new MarkNotificationReadInputData("u1", "n1"));
        interactor.execute(new MarkNotificationReadInputData("u1", "n1"));
        assertTrue(dao.findNotificationsByUser("u1").get(0).isRead());
        assertEquals(1, dao.findNotificationsByUser("u1").size());
        assertEquals("n1", presenter.result.getNotificationId());
        assertNull(presenter.error);
    }

    @Test
    void rejectsAnotherUsersNotification() {
        interactor.execute(new MarkNotificationReadInputData("u2", "n1"));
        assertEquals("Notification not found.", presenter.error);
        assertNull(presenter.result);
        assertFalse(dao.findNotificationsByUser("u1").get(0).isRead());
    }

    @Test
    void rejectsMissingNotification() {
        interactor.execute(new MarkNotificationReadInputData("u1", "unknown"));
        assertEquals("Notification not found.", presenter.error);
        assertNull(presenter.result);
    }

    @Test
    void rejectsSignedOutRequest() {
        interactor.execute(new MarkNotificationReadInputData(null, "n1"));
        assertEquals("Sign in to manage your notifications.", presenter.error);
        assertFalse(dao.findNotificationsByUser("u1").get(0).isRead());
    }

    @Test
    void rejectsBlankNotificationId() {
        interactor.execute(new MarkNotificationReadInputData("u1", " "));
        assertEquals("Choose a notification first.", presenter.error);
        assertNull(presenter.result);
    }

    @Test
    void handlesStorageFailure() {
        final MarkNotificationReadInteractor failing = new MarkNotificationReadInteractor((user, id) -> {
            throw new IllegalStateException("Storage unavailable");
        }, presenter);
        failing.execute(new MarkNotificationReadInputData("u1", "n1"));
        assertEquals("Could not mark notification as read. Please try again.", presenter.error);
        assertNull(presenter.result);
    }

    private static final class RecordingPresenter implements MarkNotificationReadOutputBoundary {
        private MarkNotificationReadOutputData result;
        private String error;

        @Override
        public void prepareSuccessView(MarkNotificationReadOutputData outputData) {
            result = outputData;
        }

        @Override
        public void prepareFailView(String userId, String errorMessage) {
            error = errorMessage;
        }
    }
}
