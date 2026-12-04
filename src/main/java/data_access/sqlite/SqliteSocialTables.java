package data_access.sqlite;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Function;

import data_access.social.SocialRows;
import data_access.social.SocialTransactions;

/** Uses an immediate transaction for writes so two app instances cannot issue duplicate rounds. */
public final class SqliteSocialTables implements SocialTransactions {
    private final SqliteDatabase database;

    public SqliteSocialTables(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public <T> T transact(boolean write, Function<SocialRows, T> operation) {
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement()) {
            String begin = "BEGIN";
            if (write) {
                begin = "BEGIN IMMEDIATE";
            }
            sql.execute(begin);
            final T result = operation.apply(new SqliteSocialRows(connection));
            sql.execute("COMMIT");
            return result;
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not access CampusBuddy social data.", ex);
        }
    }
}
