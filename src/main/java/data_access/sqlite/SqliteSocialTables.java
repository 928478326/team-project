package data_access.sqlite;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Function;

import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

import data_access.social.SocialRows;
import data_access.social.SocialTransactions;
import use_case.discover_people.IcebreakerInputBoundary.OfferBusyException;

/** Uses an immediate transaction for writes so two app instances cannot issue duplicate rounds. */
public final class SqliteSocialTables implements SocialTransactions {
    // SQLite stores the primary result in the low byte of an extended error code.
    private static final int PRIMARY_CODE_MASK = 0xff;
    private final SqliteDatabase database;

    public SqliteSocialTables(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public <T> T transact(boolean write, Function<SocialRows, T> operation) {
        try (Connection connection = database.openConnection()) {
            return runTransaction(connection, write, operation);
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not access CampusBuddy social data.", ex);
        }
    }

    @Override
    public <T> T readForDisplay(Function<SocialRows, T> operation) {
        try (Connection connection = database.openConnection(0)) {
            return runTransaction(connection, false, operation);
        }
        catch (SQLException | IllegalStateException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof SQLiteException) {
                    final int code = ((SQLiteException) cause).getResultCode().code & PRIMARY_CODE_MASK;
                    if (code == SQLiteErrorCode.SQLITE_BUSY.code || code == SQLiteErrorCode.SQLITE_LOCKED.code) {
                        throw new OfferBusyException(ex);
                    }
                }
            }
            throw new IllegalStateException("Could not read the current introduction.", ex);
        }
    }

    private static <T> T runTransaction(Connection connection, boolean write, Function<SocialRows, T> operation)
            throws SQLException {
        try (Statement sql = connection.createStatement()) {
            String begin = "BEGIN";
            if (write) {
                begin = "BEGIN IMMEDIATE";
            }
            sql.execute(begin);
            final T result = operation.apply(new SqliteSocialRows(connection));
            sql.execute("COMMIT");
            return result;
        }
    }
}
