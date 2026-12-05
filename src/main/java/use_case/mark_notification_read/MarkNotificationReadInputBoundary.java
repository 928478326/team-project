package use_case.mark_notification_read;

/** Input boundary for marking a notification as read. */
public interface MarkNotificationReadInputBoundary {
    /**
     * Marks a notification as read for the requesting user.
     * @param inputData the user and notification identifiers
     */
    void execute(MarkNotificationReadInputData inputData);
}
