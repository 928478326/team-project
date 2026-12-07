package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.Set;

import data_access.demo.DemoStudent;
import data_access.social.DemoConversations;
import data_access.social.SocialRows;
import entity.PasswordHasher;

/** Upgrades the original sample identities once, leaving user-created accounts and profile edits intact. */
final class SqliteDemoSetup {
    private static final String SETUP = "demo_setup";
    private static final String VERSION = "presentation-v1";

    private SqliteDemoSetup() {
    }

    static void install(Connection connection, SocialRows rows, PasswordHasher hasher) throws SQLException {
        if (rows.entry(SETUP, "", VERSION) == null) {
            final Set<DemoStudent> samples = EnumSet.noneOf(DemoStudent.class);
            try (PreparedStatement identity = connection.prepareStatement(
                    "SELECT password_hash FROM users WHERE user_id=? AND username=?")) {
                for (DemoStudent student : DemoStudent.values()) {
                    identity.setString(1, student.id());
                    identity.setString(2, student.username());
                    try (ResultSet found = identity.executeQuery()) {
                        if (found.next()) {
                            samples.add(student);
                            if (student == DemoStudent.HENRY && hasher.matches(DemoStudent.DEFAULT_PASSWORD,
                                    found.getString("password_hash"))) {
                                updateHenryPassword(connection, hasher);
                            }
                        }
                    }
                }
            }
            DemoConversations.install(rows, samples);
            rows.put(SETUP, "", VERSION, "true");
        }
    }

    private static void updateHenryPassword(Connection connection, PasswordHasher hasher) throws SQLException {
        final String sql = "UPDATE users SET password_hash=? WHERE user_id=?";
        try (PreparedStatement update = connection.prepareStatement(sql)) {
            update.setString(1, hasher.hash(DemoStudent.HENRY.password()));
            update.setString(2, DemoStudent.HENRY.id());
            update.executeUpdate();
        }
    }
}
