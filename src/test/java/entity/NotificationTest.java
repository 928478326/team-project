package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class NotificationTest {
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");

    private Notification createNotification() {
        return new Notification("n1", "user1", NotificationType.EVENT_REMINDER,
                "CSC207 review starts soon.", "event1", NOW, false);
    }

    @Test
    void createsValidNotification() {
        final Notification notification = createNotification();
        assertEquals("n1", notification.getNotificationId());
        assertEquals("user1", notification.getUserId());
        assertEquals(NotificationType.EVENT_REMINDER, notification.getType());
        assertEquals("CSC207 review starts soon.", notification.getMessage());
        assertEquals("event1", notification.getTargetId());
        assertEquals(NOW, notification.getCreatedAt());
        assertFalse(notification.isRead());
    }

    @Test
    void markAsReadPreservesOriginalNotification() {
        final Notification original = createNotification();
        final Notification updated = original.markAsRead();
        assertFalse(original.isRead());
        assertTrue(updated.isRead());
        assertNotSame(original, updated);
        assertEquals(original.getNotificationId(), updated.getNotificationId());
        assertEquals(original.getUserId(), updated.getUserId());
        assertEquals(original.getType(), updated.getType());
        assertEquals(original.getMessage(), updated.getMessage());
        assertEquals(original.getTargetId(), updated.getTargetId());
        assertEquals(original.getCreatedAt(), updated.getCreatedAt());
    }

    @Test
    void rejectsBlankNotificationId() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Notification(
                    " ", "user1", NotificationType.EVENT_REMINDER, "Reminder", "event1", NOW, false);
        });
    }

    @Test
    void rejectsNullNotificationType() {
        assertThrows(NullPointerException.class, () -> {
            new Notification(
                    "n1", "user1", null, "Reminder", "event1", NOW, false);
        });
    }

    @Test
    void rejectsNullCreationTime() {
        assertThrows(NullPointerException.class, () -> {
            new Notification(
                    "n1", "user1", NotificationType.EVENT_REMINDER, "Reminder", "event1", null, false);
        });
    }
}
