package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import data_access.EventChangeRules;
import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.cancel_event.CancelEventDataAccessInterface.CancelAttemptResult;
import use_case.edit_event.EditEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface.EditAttemptResult;

/**
 * Edit and cancel steps for {@link SqliteEventDataAccess}.
 *
 * <p>Each step receives the connection that already holds SQLite's write lock, the same
 * {@code BEGIN IMMEDIATE} transaction used for joining and leaving, so a join, leave, edit or cancel
 * from another window on the same database file cannot slip in between the check and the write.
 */
final class SqliteEventChanges {

    private static final String PARTICIPANT_IDS =
            "SELECT user_id FROM participations WHERE event_id = ? ORDER BY joined_at_ms, user_id";

    private SqliteEventChanges() {
    }

    /**
     * Saves new details if the event is still open and the new capacity fits everyone who joined.
     *
     * @param connection connection holding the write lock
     * @param edited event with the new details
     * @param now current instant
     * @return the outcome, the joined count, and who to notify after an update
     * @throws SQLException if the event cannot be read or written
     */
    static EditAttemptResult updateIn(Connection connection, Event edited, Instant now) throws SQLException {
        final Event stored = SqliteEventDataAccess.findEventIn(connection, edited.getEventId()).orElse(null);
        final List<String> joined = participantIds(connection, edited.getEventId());
        final EditEventDataAccessInterface.Outcome outcome = EventChangeRules.edit(stored, edited, joined.size(), now);
        List<String> notified = List.of();
        if (outcome == EditEventDataAccessInterface.Outcome.UPDATED) {
            writeDetails(connection, edited);
            notified = joined;
        }
        return new EditAttemptResult(outcome, joined.size(), notified);
    }

    /**
     * Marks an event cancelled if it has not started. Participations are kept.
     *
     * @param connection connection holding the write lock
     * @param eventId event ID
     * @param now current instant
     * @return the outcome, the event, and who to notify after a cancellation
     * @throws SQLException if the event cannot be read or written
     */
    static CancelAttemptResult cancelIn(Connection connection, String eventId, Instant now) throws SQLException {
        Event event = SqliteEventDataAccess.findEventIn(connection, eventId).orElse(null);
        final CancelEventDataAccessInterface.Outcome outcome = EventChangeRules.cancel(event, now);
        List<String> joined = List.of();
        if (outcome == CancelEventDataAccessInterface.Outcome.CANCELLED) {
            try (PreparedStatement cancel = connection.prepareStatement(
                    "UPDATE events SET cancelled = 1 WHERE event_id = ?")) {
                cancel.setString(1, eventId);
                cancel.executeUpdate();
            }
            event = event.cancel();
            joined = participantIds(connection, eventId);
        }
        return new CancelAttemptResult(outcome, event, joined);
    }

    private static void writeDetails(Connection connection, Event edited) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE events SET title = ?, description = ?, capacity = ?, starts_at_ms = ? WHERE event_id = ?")) {
            final int next = SqliteEventDataAccess.bindStrings(update, edited.getTitle(), edited.getDescription());
            update.setInt(next, edited.getCapacity());
            update.setLong(next + 1, edited.getStartsAt().toEpochMilli());
            update.setString(next + 2, edited.getEventId());
            update.executeUpdate();
        }
    }

    private static List<String> participantIds(Connection connection, String eventId) throws SQLException {
        final List<String> ids = new ArrayList<>();
        try (PreparedStatement sql = connection.prepareStatement(PARTICIPANT_IDS)) {
            sql.setString(1, eventId);
            try (ResultSet rows = sql.executeQuery()) {
                while (rows.next()) {
                    ids.add(rows.getString("user_id"));
                }
            }
        }
        return ids;
    }
}
