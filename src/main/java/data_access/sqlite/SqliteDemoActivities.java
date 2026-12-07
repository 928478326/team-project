package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;

import data_access.demo.DemoActivities;
import data_access.demo.DemoStudent;
import data_access.social.SocialRows;
import entity.Event;

/** Installs dated presentation activities once per occurrence in the sample-account transaction. */
final class SqliteDemoActivities {
    private static final String INSTALLED = "sample_activities";

    private SqliteDemoActivities() {
    }

    static void install(Connection connection, SocialRows rows, LocalDate today) throws SQLException {
        addOccurrence(connection, rows, DemoActivities.review(today), DemoStudent.JAMES);
        addOccurrence(connection, rows, weeklyGames(rows, today), DemoStudent.GRACIE);
        addOccurrence(connection, rows, DemoActivities.hotpot(today), DemoStudent.GRACIE, DemoStudent.HENRY,
                DemoStudent.ALEX);
        addOccurrence(connection, rows, DemoActivities.studyTable(today), DemoStudent.HERRY, DemoStudent.HENRY);
        addOccurrence(connection, rows, DemoActivities.studyTable(today.plusDays(1)), DemoStudent.HERRY,
                DemoStudent.HENRY);
    }

    private static Event weeklyGames(SocialRows rows, LocalDate today) {
        final Event games = DemoActivities.games(today);
        final String date = games.getStartsAt().atZone(DemoActivities.TORONTO).toLocalDate().toString();
        final String first = rows.entry(INSTALLED, "first_occurrence", games.getEventId());
        Event result = games;
        if (first == null) {
            rows.put(INSTALLED, "first_occurrence", games.getEventId(), date);
        }
        else if (!date.equals(first)) {
            result = new Event(games.getEventId() + "-" + date, games.getCommunityId(), games.getCreatorId(),
                    games.getTitle(), games.getDescription(), games.getCapacity(), games.getStartsAt());
        }
        return result;
    }

    private static void addOccurrence(Connection connection, SocialRows rows, Event event, DemoStudent... attendees)
            throws SQLException {
        final String id = event.getEventId();
        if (rows.entry(INSTALLED, "", id) == null) {
            final String sql = "INSERT INTO events (event_id, community_id, creator_id, title, description, "
                    + "capacity, starts_at_ms) SELECT ?, ?, user_id, ?, ?, ?, ? FROM users "
                    + "WHERE user_id=? AND username=? ON CONFLICT(event_id) DO NOTHING";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                int index = 1;
                insert.setString(index++, id);
                insert.setString(index++, event.getCommunityId());
                insert.setString(index++, event.getTitle());
                insert.setString(index++, event.getDescription());
                insert.setInt(index++, event.getCapacity());
                insert.setLong(index++, event.getStartsAt().toEpochMilli());
                insert.setString(index++, event.getCreatorId());
                insert.setString(index, event.getCreatorId().substring("u-".length()));
                if (insert.executeUpdate() == 1) {
                    enroll(connection, event, attendees);
                }
            }
            rows.put(INSTALLED, "", id, "true");
        }
    }

    private static void enroll(Connection connection, Event event, DemoStudent[] attendees) throws SQLException {
        final String sql = "INSERT INTO participations (event_id, joined_at_ms, user_id) "
                + "SELECT ?, ?, user_id FROM users WHERE user_id=? AND username=?";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            for (DemoStudent student : attendees) {
                int index = 1;
                insert.setString(index++, event.getEventId());
                insert.setLong(index++, event.getStartsAt().minus(Duration.ofDays(1)).toEpochMilli());
                insert.setString(index++, student.id());
                insert.setString(index, student.username());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
