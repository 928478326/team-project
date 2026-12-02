package use_case.view_notifications;

import java.util.Objects;

/**
 * Input data for viewing a user's notifications.
 */
public final class ViewNotificationsInputData {
    private final String userId;

    public ViewNotificationsInputData(String userId) {
        this.userId = Objects.toString(userId, "").trim();
    }

    public String getUserId() {
        return userId;
    }
}
