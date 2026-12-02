package use_case.view_notifications;

import java.time.Instant;
import java.util.List;

import entity.Notification;

/**
 * Immutable output data for the notification center.
 */
public final class ViewNotificationsOutputData {
    private final String userId;
    private final List<NotificationItem> notifications;
    private final long unreadCount;

    public ViewNotificationsOutputData(String userId,
            List<NotificationItem> notifications, long unreadCount) {
        this.userId = userId;
        this.notifications = List.copyOf(notifications);
        this.unreadCount = unreadCount;
    }

    public String getUserId() {
        return userId;
    }

    public List<NotificationItem> getNotifications() {
        return notifications;
    }

    public long getUnreadCount() {
        return unreadCount;
    }

    /**
     * Immutable DTO representing one notification.
     */
    public static final class NotificationItem {
        private final String notificationId;
        private final String type;
        private final String message;
        private final String targetId;
        private final Instant createdAt;
        private final boolean read;

        public NotificationItem(Notification notification) {
            this.notificationId = notification.getNotificationId();
            this.type = notification.getType().name();
            this.message = notification.getMessage();
            this.targetId = notification.getTargetId();
            this.createdAt = notification.getCreatedAt();
            this.read = notification.isRead();
        }

        public String getNotificationId() {
            return notificationId;
        }

        public String getType() {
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
    }
}
