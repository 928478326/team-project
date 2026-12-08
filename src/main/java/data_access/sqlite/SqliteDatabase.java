package data_access.sqlite;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;

import data_access.demo.DemoActivities;
import data_access.demo.DemoStudent;
import data_access.social.CardStore;
import entity.PasswordHasher;

/**
 * SQLite connection factory and schema initializer for CampusBuddy.
 *
 * <p><b>Owner: Track A (Data Platform &amp; Auth Lead)</b>
 *
 * <p>Connections enable foreign keys. Ordinary operations use the following defaults.
 * Display-time consent checks use a zero busy timeout so they can defer a locked read.
 * <pre>
 *   PRAGMA foreign_keys = ON;
 *   PRAGMA busy_timeout = 5000;
 * </pre>
 */
public final class SqliteDatabase {

    private static final int DEFAULT_BUSY_TIMEOUT_MS = 5000;
    private final Path file;

    /**
     * Creates a database handle pointing at a file path (e.g., {@code data/campusbuddy.db}).
     *
     * @param dbFilePath path to the SQLite database file
     */
    public SqliteDatabase(String dbFilePath) {
        Objects.requireNonNull(dbFilePath, "dbFilePath must not be null");
        this.file = Path.of(dbFilePath);
    }

    /**
     * Opens a new SQLite JDBC connection with foreign keys and busy timeout enabled.
     *
     * @return configured JDBC connection
     * @throws SQLException if connecting fails
     */
    public Connection openConnection() throws SQLException {
        return openConnection(DEFAULT_BUSY_TIMEOUT_MS);
    }

    Connection openConnection(int busyTimeoutMillis) throws SQLException {
        final Properties config = new Properties();
        config.setProperty("busy_timeout", Integer.toString(busyTimeoutMillis));
        final Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file, config);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        catch (SQLException ex) {
            connection.close();
            throw ex;
        }
        return connection;
    }

    /**
     * Initializes the account table on first launch and migrates pre-existing schemas idempotently
     * so existing accounts retain safe defaults across restarts.
     *
     * @throws IllegalStateException if the directory or table cannot be created or migrated
     */
    public void initializeSchema() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Connection connection = openConnection();
                    Statement sql = connection.createStatement()) {
                initializeTables(sql);
            }
        }
        catch (IOException | SQLException ex) {
            throw new IllegalStateException("Could not initialize the CampusBuddy database.", ex);
        }
    }

    private void initializeTables(Statement sql) throws SQLException {
        sql.execute("BEGIN IMMEDIATE");
        try {
            initializeUsers(sql);
            createMeetupTables(sql);
            SqliteBehaviorRows.initialize(sql);
            sql.execute("CREATE TABLE IF NOT EXISTS course_enrollments ("
                    + "user_id TEXT NOT NULL REFERENCES users(user_id), course_code TEXT NOT NULL, "
                    + "lec_section TEXT NOT NULL, tut_section TEXT NOT NULL, PRIMARY KEY (user_id, course_code))");
            sql.execute("CREATE INDEX IF NOT EXISTS enrollments_by_course ON course_enrollments (course_code)");
            sql.execute("CREATE TABLE IF NOT EXISTS social_data (bucket TEXT NOT NULL, owner TEXT NOT NULL, "
                    + "item TEXT NOT NULL, value TEXT NOT NULL, PRIMARY KEY(bucket,owner,item))");
            createNotificationTable(sql);
            createClassTimesTable(sql);
            sql.execute("COMMIT");
        }
        catch (SQLException ex) {
            sql.execute("ROLLBACK");
            throw ex;
        }
    }

    private static void createClassTimesTable(Statement sql) throws SQLException {
        sql.execute("CREATE TABLE IF NOT EXISTS class_times (user_id TEXT PRIMARY KEY NOT NULL "
                + "REFERENCES users(user_id) ON DELETE CASCADE, times_text TEXT NOT NULL)");
    }

    private static void createNotificationTable(Statement sql) throws SQLException {
        sql.execute("CREATE TABLE IF NOT EXISTS notifications (notification_id TEXT PRIMARY KEY NOT NULL, "
                + "user_id TEXT NOT NULL REFERENCES users(user_id), type TEXT NOT NULL, "
                + "message TEXT NOT NULL, target_id TEXT NOT NULL, created_at TEXT NOT NULL, "
                + "is_read INTEGER NOT NULL CHECK (is_read IN (0, 1)))");
        sql.execute("CREATE INDEX IF NOT EXISTS notifications_by_user ON notifications (user_id)");
    }

    private static void initializeUsers(Statement sql) throws SQLException {
        sql.execute("CREATE TABLE IF NOT EXISTS users ("
                + "user_id TEXT PRIMARY KEY NOT NULL, username TEXT UNIQUE NOT NULL, "
                + "password_hash TEXT NOT NULL, display_name TEXT NOT NULL, bio TEXT NOT NULL, "
                + "contact_info TEXT NOT NULL, weekend_style TEXT NOT NULL, "
                + "interested_communities TEXT NOT NULL, "
                + "utorid TEXT NOT NULL DEFAULT '', "
                + "share_contact_info INTEGER NOT NULL DEFAULT 1, "
                + "uoft_verified INTEGER NOT NULL DEFAULT 0, "
                + "llm_persona TEXT NOT NULL DEFAULT '')");
        migrateUsersColumns(sql);
    }

    private void createMeetupTables(Statement sql) throws SQLException {
        sql.execute("CREATE TABLE IF NOT EXISTS communities (community_id TEXT PRIMARY KEY NOT NULL, "
                + "name TEXT NOT NULL)");
        sql.execute("CREATE TABLE IF NOT EXISTS events (event_id TEXT PRIMARY KEY NOT NULL, "
                + "community_id TEXT NOT NULL REFERENCES communities(community_id), "
                + "creator_id TEXT NOT NULL REFERENCES users(user_id), title TEXT NOT NULL, "
                + "description TEXT NOT NULL, capacity INTEGER NOT NULL CHECK (capacity BETWEEN 1 AND 100), "
                + "starts_at_ms INTEGER NOT NULL, cancelled INTEGER NOT NULL DEFAULT 0, ends_at_ms INTEGER)");
        sql.execute("CREATE TABLE IF NOT EXISTS participations (user_id TEXT NOT NULL REFERENCES users(user_id), "
                + "event_id TEXT NOT NULL REFERENCES events(event_id), joined_at_ms INTEGER NOT NULL, "
                + "PRIMARY KEY (user_id, event_id))");
        final Set<String> eventColumns = tableColumns(sql, "events");
        if (!eventColumns.contains("cancelled")) {
            sql.execute("ALTER TABLE events ADD COLUMN cancelled INTEGER NOT NULL DEFAULT 0");
        }
        if (!eventColumns.contains("ends_at_ms")) {
            // Older events keep no end; they are read as lasting Event.DEFAULT_DURATION.
            sql.execute("ALTER TABLE events ADD COLUMN ends_at_ms INTEGER");
        }
        sql.execute("CREATE INDEX IF NOT EXISTS participants_by_event ON participations (event_id, user_id)");
        initializeRatings(sql);
        sql.execute("CREATE INDEX IF NOT EXISTS ratings_by_ratee ON buddy_ratings (ratee_id)");
    }

    private static void initializeRatings(Statement sql) throws SQLException {
        final boolean legacy = tableColumns(sql, "buddy_ratings").contains("would_meet_again");
        if (legacy) {
            sql.execute("ALTER TABLE buddy_ratings RENAME TO legacy_buddy_ratings");
        }
        sql.execute("CREATE TABLE IF NOT EXISTS buddy_ratings (rater_id TEXT NOT NULL, ratee_id TEXT NOT NULL, "
                + "event_id TEXT NOT NULL, has_met INTEGER NOT NULL CHECK (has_met IN (0,1)), "
                + "score INTEGER CHECK (score BETWEEN 1 AND 5), "
                + "meet_again TEXT CHECK (meet_again IN ('YES','UNSURE','NO','UNANSWERED')), "
                + "focus TEXT CHECK (focus IN ('INTERESTS','MAJOR_OR_COURSES','AVAILABILITY','ACTIVITY_STYLE',"
                + "'OTHER','NO_PREFERENCE')), other_focus TEXT NOT NULL, comment TEXT NOT NULL, "
                + "rated_at_ms INTEGER NOT NULL, PRIMARY KEY (rater_id, ratee_id, event_id), "
                + "CHECK (rater_id <> ratee_id), "
                + "CHECK ((has_met = 0 AND score IS NULL AND meet_again IS NULL AND focus IS NULL AND comment = '') "
                + "OR (has_met = 1 AND score IS NOT NULL AND meet_again IS NOT NULL)), "
                + "CHECK (CASE WHEN focus IS NULL THEN meet_again IS NULL OR meet_again IN ('YES','UNANSWERED') "
                + "ELSE meet_again <> 'UNANSWERED' END), "
                + "CHECK (CASE WHEN focus = 'OTHER' THEN length(trim(other_focus)) BETWEEN 1 AND 120 "
                + "ELSE other_focus = '' END), "
                + "FOREIGN KEY (rater_id, event_id) REFERENCES participations(user_id, event_id), "
                + "FOREIGN KEY (ratee_id, event_id) REFERENCES participations(user_id, event_id))");
        if (legacy) {
            sql.execute("INSERT INTO buddy_ratings "
                    + "(rater_id, ratee_id, event_id, has_met, score, meet_again, other_focus, comment, rated_at_ms) "
                    + "SELECT rater_id, ratee_id, event_id, 1, score, CASE would_meet_again "
                    + "WHEN 1 THEN 'YES' ELSE 'UNANSWERED' END, '', comment, rated_at_ms FROM legacy_buddy_ratings");
            sql.execute("DROP TABLE legacy_buddy_ratings");
        }
    }

    /**
     * Adds missing sample accounts and installs the presentation setup in the same transaction.
     * @param hasher password encoder for new sample accounts
     * @throws IllegalStateException if the accounts or cards cannot be installed
     */
    public void addSampleAccounts(PasswordHasher hasher) {
        try (Connection connection = openConnection(); Statement transaction = connection.createStatement();
                PreparedStatement existing = connection.prepareStatement(
                        "SELECT 1 FROM users WHERE username=? OR user_id=?")) {
            transaction.execute("BEGIN IMMEDIATE");
            final SqliteSocialRows rows = new SqliteSocialRows(connection);
            for (DemoStudent student : DemoStudent.values()) {
                existing.setString(1, student.username());
                existing.setString(2, student.id());
                try (ResultSet found = existing.executeQuery()) {
                    if (!found.next()) {
                        SqliteUserDataAccess.insert(connection, student.account(hasher.hash(student.password())));
                        CardStore.write(rows, student.id(), student.matchingCard());
                    }
                }
            }
            SqliteDemoSetup.install(connection, rows, hasher);
            SqliteDemoActivities.install(connection, rows, java.time.LocalDate.now(DemoActivities.TORONTO));
            transaction.execute("COMMIT");
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not initialize sample accounts.", ex);
        }
    }

    private static void migrateUsersColumns(Statement sql) throws SQLException {
        final Set<String> columns = tableColumns(sql, "users");
        addColumnIfMissing(sql, columns, "utorid", "TEXT NOT NULL DEFAULT ''");
        addColumnIfMissing(sql, columns, "share_contact_info", "INTEGER NOT NULL DEFAULT 1");
        addColumnIfMissing(sql, columns, "uoft_verified", "INTEGER NOT NULL DEFAULT 0");
        addColumnIfMissing(sql, columns, "llm_persona", "TEXT NOT NULL DEFAULT ''");
    }

    private static Set<String> tableColumns(Statement sql, String table) throws SQLException {
        final Set<String> columns = new LinkedHashSet<>();
        try (ResultSet info = sql.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (info.next()) {
                columns.add(info.getString("name"));
            }
        }
        return columns;
    }

    private static void addColumnIfMissing(
            Statement sql, Set<String> existingColumns, String columnName, String definition)
            throws SQLException {
        if (!existingColumns.contains(columnName)) {
            sql.execute("ALTER TABLE users ADD COLUMN " + columnName + " " + definition);
        }
    }
}
