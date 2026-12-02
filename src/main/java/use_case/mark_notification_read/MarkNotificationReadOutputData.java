package use_case.mark_notification_read;

/** Identifies the notification successfully marked as read. */
public final class MarkNotificationReadOutputData {
    private final String userId;
    private final String notificationId;

    public MarkNotificationReadOutputData(String userId, String notificationId) {
        this.userId = userId;
        this.notificationId = notificationId;
    }

    public String getUserId() {
        return userId;
    }

    public String getNotificationId() {
        return notificationId;
    }
}
