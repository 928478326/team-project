package interface_adapter.notifications;

import java.util.Objects;

import use_case.mark_notification_read.MarkNotificationReadInputBoundary;
import use_case.mark_notification_read.MarkNotificationReadInputData;

/** Marks a selected notification as read for the signed-in user. */
public final class MarkNotificationReadController {
    private final MarkNotificationReadInputBoundary interactor;

    public MarkNotificationReadController(MarkNotificationReadInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /**
     * Sends a request for the active account.
     * @param userId signed-in user ID supplied by the view
     * @param notificationId selected notification ID
     */
    public void execute(String userId, String notificationId) {
        interactor.execute(new MarkNotificationReadInputData(userId, notificationId));
    }
}
