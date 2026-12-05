package entity;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable domain entity representing a notification sent to a CampusBuddy user.
 */
public final class Notification {

    private final String notificationId;
    private final String userId;
    private final NotificationType type;
    private final String message;
    private final String targetId;
    private final Instant createdAt;
    private final boolean read;

    public Notification(String notificationId, String userId, NotificationType type,
            String message, String targetId, Instant createdAt, boolean read) {
        this.notificationId = requireNonBlank(notificationId, "notificationId");
        this.userId = requireNonBlank(userId, "userId");
        this.type = Objects.requireNonNull(type);
        this.message = requireNonBlank(message, "message");
        this.targetId = requireNonBlank(targetId, "targetId");
        this.createdAt = Objects.requireNonNull(createdAt);
        this.read = read;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public String getUserId() {
        return userId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public String getTargetId() {
        return targetId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    /**
     * Returns a notification marked as read without mutating this instance.
     * @return the read notification
     */
    public Notification markAsRead() {
        return new Notification(notificationId, userId, type, message, targetId, createdAt, true);
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
