package data_access.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.Notification;
import entity.NotificationType;

/** Verifies persistent notification storage and recipient isolation. */
class SqliteNotificationDataAccessTest {
    private static final Instant NOW = Instant.parse("2026-12-01T18:00:00.123456789Z");
    private static final String OWNER = "user-one";
    private static final String OTHER = "user-two";
    private static final String NOTICE = "notice-one";
    private static final String DB_NAME = "test.db";

    @TempDir
    Path directory;
    private SqliteDatabase database;
    private SqliteNotificationDataAccess dao;

    @BeforeEach
    void setUp() throws SQLException {
        database = new SqliteDatabase(directory.resolve(DB_NAME).toString());
        database.initializeSchema();
        insertUser(OWNER);
        insertUser(OTHER);
        dao = new SqliteNotificationDataAccess(database);
    }

    @Test
    void preservesNotificationAcrossDatabaseHandles() {
        dao.addNotification(notification(NOTICE, OWNER));
        final SqliteDatabase reopened = new SqliteDatabase(directory.resolve(DB_NAME).toString());
        reopened.initializeSchema();
        final Notification saved = new SqliteNotificationDataAccess(reopened).findNotificationsByUser(OWNER).get(0);
        assertEquals(NOTICE, saved.getNotificationId());
        assertEquals(OWNER, saved.getUserId());
        assertEquals(NOW, saved.getCreatedAt());
        assertEquals(NotificationType.EVENT_REMINDER, saved.getType());
        assertEquals("Review starts soon", saved.getMessage());
        assertEquals("event-one", saved.getTargetId());
        assertFalse(saved.isRead());
    }

    @Test
    void repeatedReadPersistsAndRemainsSuccessful() {
        dao.addNotification(notification(NOTICE, OWNER));
        assertTrue(dao.markAsRead(OWNER, NOTICE));
        assertTrue(dao.markAsRead(OWNER, NOTICE));
        final SqliteNotificationDataAccess reopened = new SqliteNotificationDataAccess(database);
        assertTrue(reopened.findNotificationsByUser(OWNER).get(0).isRead());
    }

    @Test
    void isolatesUsersForBothQueriesAndUpdates() {
        dao.addNotification(notification(NOTICE, OWNER));
        dao.addNotification(notification("notice-two", OTHER));
        assertEquals(1, dao.findNotificationsByUser(OTHER).size());
        assertFalse(dao.markAsRead(OTHER, NOTICE));
        assertFalse(dao.findNotificationsByUser(OWNER).get(0).isRead());
    }

    @Test
    void missingNotificationsAreNotSuccessfulUpdates() {
        assertTrue(dao.findNotificationsByUser(OWNER).isEmpty());
        assertFalse(dao.markAsRead(OWNER, NOTICE));
    }

    @Test
    void duplicateDeliveryDoesNotResetReadFlagAfterReopening() {
        assertTrue(dao.saveIfAbsent(notification(NOTICE, OWNER)));
        assertTrue(dao.markAsRead(OWNER, NOTICE));
        final SqliteDatabase reopened = new SqliteDatabase(directory.resolve(DB_NAME).toString());
        reopened.initializeSchema();
        final SqliteNotificationDataAccess second = new SqliteNotificationDataAccess(reopened);
        assertFalse(second.saveIfAbsent(notification(NOTICE, OWNER)));
        assertEquals(1, second.findNotificationsByUser(OWNER).size());
        assertTrue(second.findNotificationsByUser(OWNER).get(0).isRead());
    }

    @Test
    void deletionIsRecipientScopedAndIdempotent() {
        assertTrue(dao.saveIfAbsent(notification(NOTICE, OWNER)));
        dao.deleteOwned(OTHER, NOTICE);
        assertEquals(1, dao.findNotificationsByUser(OWNER).size());
        dao.deleteOwned(OWNER, NOTICE);
        dao.deleteOwned(OWNER, NOTICE);
        assertTrue(dao.findNotificationsByUser(OWNER).isEmpty());
    }

    private static Notification notification(String noticeId, String userId) {
        return new Notification(noticeId, userId, NotificationType.EVENT_REMINDER,
                "Review starts soon", "event-one", NOW, false);
    }

    private void insertUser(String userId) throws SQLException {
        final String sql = "INSERT INTO users (user_id, username, password_hash, display_name, bio, "
                + "contact_info, weekend_style, interested_communities) VALUES (?, ?, 'hash', 'Test', '', '', '', '')";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.setString(2, userId);
            statement.executeUpdate();
        }
    }
}
