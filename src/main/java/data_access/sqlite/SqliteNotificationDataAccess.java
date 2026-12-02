package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import entity.Notification;
import entity.NotificationType;
import use_case.mark_notification_read.MarkNotificationReadDataAccessInterface;
import use_case.remind_events.ReminderNotificationStore;
import use_case.view_notifications.ViewNotificationsDataAccessInterface;

/** Persistent notification storage, scoped to the recipient on every read and update. */
public final class SqliteNotificationDataAccess implements ViewNotificationsDataAccessInterface,
        MarkNotificationReadDataAccessInterface, ReminderNotificationStore {
    private static final int TYPE_PARAMETER = 3;
    private static final int MESSAGE_PARAMETER = 4;
    private static final int TARGET_PARAMETER = 5;
    private static final int TIME_PARAMETER = 6;
    private static final int READ_PARAMETER = 7;
    private final SqliteDatabase database;

    public SqliteNotificationDataAccess(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    /**
     * Stores a notification for an existing user.
     * @param notification notification to insert
     * @throws IllegalStateException if the insert fails
     */
    public void addNotification(Notification notification) {
        final String sql = "INSERT INTO notifications (notification_id, user_id, type, message, "
                + "target_id, created_at, is_read) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            bindNotification(statement, notification);
            statement.executeUpdate();
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not store notification.", exception);
        }
    }

    @Override
    public List<Notification> findNotificationsByUser(String userId) {
        final String sql = "SELECT notification_id, user_id, type, message, target_id, created_at, is_read "
                + "FROM notifications WHERE user_id = ?";
        final List<Notification> notifications = new ArrayList<>();
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    notifications.add(readNotification(rows));
                }
            }
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not load notifications.", exception);
        }
        return notifications;
    }

    @Override
    public boolean markAsRead(String userId, String notificationId) {
        final String sql = "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND notification_id = ?";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.setString(2, notificationId);
            return statement.executeUpdate() == 1;
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not mark notification as read.", exception);
        }
    }

    private static void bindNotification(PreparedStatement statement, Notification notification)
            throws SQLException {
        statement.setString(1, notification.getNotificationId());
        statement.setString(2, notification.getUserId());
        statement.setString(TYPE_PARAMETER, notification.getType().name());
        statement.setString(MESSAGE_PARAMETER, notification.getMessage());
        statement.setString(TARGET_PARAMETER, notification.getTargetId());
        statement.setString(TIME_PARAMETER, notification.getCreatedAt().toString());
        statement.setBoolean(READ_PARAMETER, notification.isRead());
    }

    private static Notification readNotification(ResultSet rows) throws SQLException {
        return new Notification(rows.getString("notification_id"), rows.getString("user_id"),
                NotificationType.valueOf(rows.getString("type")), rows.getString("message"),
                rows.getString("target_id"), Instant.parse(rows.getString("created_at")),
                rows.getBoolean("is_read"));
    }

    @Override
    public boolean saveIfAbsent(Notification notification) {
        final String sql = "INSERT INTO notifications (notification_id, user_id, type, message, "
                + "target_id, created_at, is_read) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(notification_id) DO NOTHING";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            bindNotification(statement, notification);
            return statement.executeUpdate() == 1;
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not deliver notification.", exception);
        }
    }

    @Override
    public void deleteOwned(String userId, String notificationId) {
        final String sql = "DELETE FROM notifications WHERE user_id = ? AND notification_id = ?";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.setString(2, notificationId);
            statement.executeUpdate();
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not remove notification.", exception);
        }
    }
}
