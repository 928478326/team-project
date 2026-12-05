package use_case.mark_notification_read;

/** Data access contract for updating a notification owned by the requesting user. */
public interface MarkNotificationReadDataAccessInterface {
    /**
     * Marks an owned notification as read, including if it was already read.
     * @param userId notification owner
     * @param notificationId notification identifier
     * @return true if the notification exists and belongs to the user
     */
    boolean markAsRead(String userId, String notificationId);
}
