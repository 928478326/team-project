package use_case.view_notifications;

/**
 * Input boundary for viewing notifications.
 */
public interface ViewNotificationsInputBoundary {
    /**
     * Executes the notification query.
     * @param inputData query input
     */
    void execute(ViewNotificationsInputData inputData);
}
