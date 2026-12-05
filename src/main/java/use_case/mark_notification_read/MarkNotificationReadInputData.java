package use_case.mark_notification_read;

import java.util.Objects;

/** Request to mark one notification belonging to the current user as read. */
public final class MarkNotificationReadInputData {
    private final String userId;
    private final String notificationId;

    public MarkNotificationReadInputData(String userId, String notificationId) {
        this.userId = Objects.toString(userId, "").trim();
        this.notificationId = Objects.toString(notificationId, "").trim();
    }

    public String getUserId() {
        return userId;
    }

    public String getNotificationId() {
        return notificationId;
    }
}
