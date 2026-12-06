package app;

import use_case.mark_notification_read.MarkNotificationReadDataAccessInterface;
import use_case.remind_events.ReminderNotificationStore;
import use_case.view_notifications.ViewNotificationsDataAccessInterface;

/** Groups the notification query, read-state and delivery ports for application wiring. */
public interface NotificationDataAccessBundle {

    /**
     * Provides the current user's notification query.
     * @return notification query port
     */
    ViewNotificationsDataAccessInterface viewNotificationsDataAccess();

    /**
     * Provides the notification read-state update.
     * @return notification update port
     */
    MarkNotificationReadDataAccessInterface markNotificationReadDataAccess();

    /**
     * Supplies idempotent reminder and notification delivery storage.
     * @return the notification write port
     */
    ReminderNotificationStore reminderNotificationStore();
}
