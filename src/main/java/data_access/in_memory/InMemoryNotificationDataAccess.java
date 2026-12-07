package data_access.in_memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import entity.Notification;
import use_case.mark_notification_read.MarkNotificationReadDataAccessInterface;
import use_case.remind_events.ReminderNotificationStore;
import use_case.view_notifications.ViewNotificationsDataAccessInterface;

/**
 * In-memory implementation of notification data access.
 */
public final class InMemoryNotificationDataAccess implements ViewNotificationsDataAccessInterface,
        MarkNotificationReadDataAccessInterface, ReminderNotificationStore {
    private final Map<String, Notification> notifications = new LinkedHashMap<>();

    /**
     * Adds a new notification to the store.
     * @param notification notification to store
     * @throws IllegalArgumentException if the notification ID already exists
     */
    public synchronized void addNotification(Notification notification) {
        Objects.requireNonNull(notification);
        if (notifications.containsKey(notification.getNotificationId())) {
            throw new IllegalArgumentException("Notification ID already exists.");
        }
        notifications.put(notification.getNotificationId(), notification);
    }

    @Override
    public synchronized List<Notification> findNotificationsByUser(String userId) {
        final List<Notification> result = new ArrayList<>();
        for (Notification notification : notifications.values()) {
            if (notification.getUserId().equals(userId)) {
                result.add(notification);
            }
        }
        return result;
    }

    /** Updates only a notification owned by the specified user. */
    @Override
    public synchronized boolean markAsRead(String userId, String notificationId) {
        final Notification notification = notifications.get(notificationId);
        final boolean owned = notification != null && notification.getUserId().equals(userId);
        if (owned) {
            notifications.put(notificationId, notification.markAsRead());
        }
        return owned;
    }

    @Override
    public synchronized boolean saveIfAbsent(Notification notification) {
        Objects.requireNonNull(notification);
        return notifications.putIfAbsent(notification.getNotificationId(), notification) == null;
    }

    @Override
    public synchronized void deleteOwned(String userId, String notificationId) {
        final Notification notification = notifications.get(notificationId);
        if (notification != null && notification.getUserId().equals(userId)) {
            notifications.remove(notificationId);
        }
    }
}
