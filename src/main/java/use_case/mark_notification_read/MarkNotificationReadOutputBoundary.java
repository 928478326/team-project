package use_case.mark_notification_read;

/** Output boundary for marking a notification as read. */
public interface MarkNotificationReadOutputBoundary {
    /**
     * Presents a successful read operation.
     * @param outputData the updated notification identifier and owner
     */
    void prepareSuccessView(MarkNotificationReadOutputData outputData);

    /**
     * Presents a failed read operation.
     * @param userId the requesting user identifier
     * @param errorMessage the user-facing error message
     */
    void prepareFailView(String userId, String errorMessage);
}
