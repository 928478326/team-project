package interface_adapter.notifications;

import java.util.List;
import java.util.Objects;

/** Immutable UI state for a single user's notification center. */
public final class NotificationState {
    private final String ownerUserId;
    private final List<NotificationRow> rows;
    private final String errorMessage;

    public NotificationState(String ownerUserId, List<NotificationRow> rows, String errorMessage) {
        this.ownerUserId = Objects.requireNonNull(ownerUserId);
        this.rows = List.copyOf(rows);
        this.errorMessage = Objects.requireNonNull(errorMessage);
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public List<NotificationRow> getRows() {
        return rows;
    }

    public long getUnreadCount() {
        return rows.stream().filter(row -> !row.isRead()).count();
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /** One formatted notification row, independent of Swing. */
    public static final class NotificationRow {
        private final String notificationId;
        private final String type;
        private final String message;
        private final String targetId;
        private final String formattedTime;
        private final boolean read;

        public NotificationRow(String notificationId, String type, String message,
                String targetId, String formattedTime, boolean read) {
            this.notificationId = notificationId;
            this.type = type;
            this.message = message;
            this.targetId = targetId;
            this.formattedTime = formattedTime;
            this.read = read;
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

        public String getFormattedTime() {
            return formattedTime;
        }

        public boolean isRead() {
            return read;
        }

        /**
         * Returns a read copy of this row.
         * @return a new row marked as read
         */
        public NotificationRow withRead() {
            return new NotificationRow(notificationId, type, message, targetId, formattedTime, true);
        }
    }
}
