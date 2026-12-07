package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

import use_case.edit_class_times.ClassTimesDataAccessInterface;

/** Persistent confirmed class times, isolated by account. */
public final class SqliteClassTimesDataAccess implements ClassTimesDataAccessInterface {
    private final SqliteDatabase database;

    public SqliteClassTimesDataAccess(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public String load(String userId) {
        final String sql = "SELECT times_text FROM class_times WHERE user_id = ?";
        String text = "";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    text = rows.getString("times_text");
                }
            }
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not load class times.", exception);
        }
        return text;
    }

    @Override
    public void save(String userId, String text) {
        final String sql = "INSERT INTO class_times (user_id, times_text) VALUES (?, ?) "
                + "ON CONFLICT(user_id) DO UPDATE SET times_text = excluded.times_text";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.setString(2, text);
            statement.executeUpdate();
        }
        catch (SQLException exception) {
            throw new IllegalStateException("Could not save class times.", exception);
        }
    }
}
