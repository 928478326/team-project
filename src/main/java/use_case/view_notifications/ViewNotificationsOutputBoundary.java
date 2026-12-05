package use_case.view_notifications;

/**
 * Output boundary for viewing notifications.
 */
public interface ViewNotificationsOutputBoundary {
    /**
     * Presents the notification list and unread count.
     * @param outputData query result
     */
    void prepareSuccessView(ViewNotificationsOutputData outputData);

    /**
     * Presents a query failure.
     * @param userId requested user ID
     * @param errorMessage user-facing error message
     */
    void prepareFailView(String userId, String errorMessage);
}
