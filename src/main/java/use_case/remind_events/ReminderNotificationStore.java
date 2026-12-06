package use_case.remind_events;

import java.util.List;

import entity.Notification;

/** Persistence port supporting idempotent delivery and recipient-scoped removal. */
public interface ReminderNotificationStore {
    /**
     * Inserts once without resetting an existing read flag.
     * @param notification notification to deliver
     * @return true if inserted, false if its ID already exists
     */
    boolean saveIfAbsent(Notification notification);

    /**
     * Retrieves a recipient's notifications.
     * @param userId recipient
     * @return owned notifications
     */
    List<Notification> findNotificationsByUser(String userId);

    /**
     * Removes an owned notification if present.
     * @param userId recipient
     * @param notificationId notification identifier
     */
    void deleteOwned(String userId, String notificationId);
}
