package use_case.view_notifications;

import java.util.List;

import entity.Notification;

/**
 * Data access boundary for retrieving notifications.
 */
public interface ViewNotificationsDataAccessInterface {
    /**
     * Returns only notifications belonging to the specified user.
     * @param userId recipient ID
     * @return notifications, or an empty list
     * @throws IllegalStateException if storage cannot be read
     */
    List<Notification> findNotificationsByUser(String userId);
}
