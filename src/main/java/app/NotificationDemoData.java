package app;

import java.time.Instant;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;
import use_case.login.LoginDataAccessInterface;

/** Example notifications in the in-memory demo only; never inserts into a persistent database. */
final class NotificationDemoData {
    private static final long DEMO_SPACING_SECONDS = 60;
    private static final Instant DEMO_TIME = Instant.parse("2026-12-01T18:00:00Z");

    private NotificationDemoData() {
    }

    static void seed(LoginDataAccessInterface users, InMemoryNotificationDataAccess notifications) {
        users.findByUsername("herry").ifPresent(user -> {
            notifications.addNotification(new Notification("demo-notification-herry-1", user.getUserId(),
                    NotificationType.EVENT_REMINDER, "Demo: CSC207 study session starts soon.",
                    "demo-event", DEMO_TIME, false));
            notifications.addNotification(new Notification("demo-notification-herry-2", user.getUserId(),
                    NotificationType.NEW_MESSAGE, "Demo: You received a message.",
                    "demo-message", DEMO_TIME.minusSeconds(DEMO_SPACING_SECONDS), false));
        });
        users.findByUsername("james").ifPresent(user -> {
            notifications.addNotification(new Notification("demo-notification-james-1", user.getUserId(),
                    NotificationType.EVENT_UPDATED, "Demo: An event was updated.",
                    "demo-event", DEMO_TIME, false));
        });
    }
}
