package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;

/** Queries the actor's participation and current outbound survey answers in one existing transaction. */
final class SqliteBehaviorRows {
    private static final String VISITS = "SELECT kind, subject_id, community_id, visited_sec, visited_nano "
            + "FROM activity_views WHERE actor=? AND (visited_sec,visited_nano) <= (?,?)";
    private static final String PARTICIPATIONS = "SELECT e.event_id, e.community_id, e.starts_at_ms, p.joined_at_ms, "
            + "e.starts_at_ms <= ?2 AND EXISTS (SELECT 1 FROM buddy_ratings r WHERE r.rater_id=?1 "
            + "AND r.event_id=p.event_id AND r.has_met=1 AND r.focus IS NOT NULL AND r.rated_at_ms<=?2) AS met "
            + "FROM participations p JOIN events e ON p.event_id=e.event_id WHERE p.user_id=?1 AND p.joined_at_ms<=?2";
    private static final String SAVE_VIEW = "INSERT INTO activity_views "
            + "(actor,kind,subject_id,community_id,local_day,visited_sec,visited_nano) VALUES (?,?,?,?,?,?,?) "
            + "ON CONFLICT(actor,kind,subject_id,local_day) DO UPDATE SET "
            + "visited_sec=excluded.visited_sec, visited_nano=excluded.visited_nano "
            + "WHERE (excluded.visited_sec,excluded.visited_nano) < (visited_sec,visited_nano)";
    private final Connection connection;

    SqliteBehaviorRows(Connection connection) {
        this.connection = connection;
    }

    static void initialize(Statement sql) throws SQLException {
        sql.execute("CREATE TABLE IF NOT EXISTS activity_views (actor TEXT NOT NULL REFERENCES users(user_id), "
                + "kind TEXT NOT NULL CHECK(kind IN ('EVENT_VIEW','COMMUNITY_VIEW')), subject_id TEXT NOT NULL, "
                + "community_id TEXT NOT NULL REFERENCES communities(community_id), local_day TEXT NOT NULL, "
                + "visited_sec INTEGER NOT NULL, visited_nano INTEGER NOT NULL, "
                + "PRIMARY KEY(actor,kind,subject_id,local_day))");
        sql.execute("CREATE INDEX IF NOT EXISTS activity_views_by_time "
                + "ON activity_views(actor,visited_sec,visited_nano)");
        sql.execute("CREATE INDEX IF NOT EXISTS attendance_by_author_event "
                + "ON buddy_ratings(rater_id,event_id,rated_at_ms) WHERE has_met=1 AND focus IS NOT NULL");
    }

    List<ActivityEvidence> history(String actor, Instant asOf) {
        final List<ActivityEvidence> result = new ArrayList<>();
        try (PreparedStatement sql = prepare(VISITS, actor, asOf.getEpochSecond(), asOf.getNano());
                ResultSet views = sql.executeQuery()) {
            while (views.next()) {
                final Instant at = Instant.ofEpochSecond(views.getLong("visited_sec"), views.getInt("visited_nano"));
                result.add(new ActivityEvidence(Kind.valueOf(views.getString("kind")), views.getString("subject_id"),
                        views.getString("community_id"), at));
            }
            if (!asOf.isBefore(Instant.ofEpochMilli(Long.MIN_VALUE))) {
                final Instant latest = Instant.ofEpochMilli(Long.MAX_VALUE);
                long cutoff = Long.MAX_VALUE;
                if (asOf.isBefore(latest)) {
                    cutoff = asOf.toEpochMilli();
                }
                addParticipations(actor, cutoff, result);
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not read activity history.", ex);
        }
        return result;
    }

    private void addParticipations(String actor, long cutoff, List<ActivityEvidence> result) throws SQLException {
        try (PreparedStatement sql = prepare(PARTICIPATIONS, actor, cutoff);
                ResultSet rows = sql.executeQuery()) {
            while (rows.next()) {
                Kind kind = Kind.JOIN;
                long millis = rows.getLong("joined_at_ms");
                if (rows.getBoolean("met")) {
                    kind = Kind.MET;
                    millis = rows.getLong("starts_at_ms");
                }
                result.add(new ActivityEvidence(kind, rows.getString("event_id"), rows.getString("community_id"),
                        Instant.ofEpochMilli(millis)));
            }
        }
    }

    void recordView(String actor, ActivityEvidence view, LocalDate day) {
        try {
            verifySubject(actor, view);
            final Instant at = view.getOccurredAt();
            try (PreparedStatement sql = prepare(SAVE_VIEW, actor, view.getKind().name(), view.getSubjectId(),
                    view.getCommunityId(), day.toString(), at.getEpochSecond(), at.getNano())) {
                sql.executeUpdate();
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not save the visit.", ex);
        }
    }

    private void verifySubject(String actor, ActivityEvidence view) throws SQLException {
        String subject = "SELECT 1 FROM communities WHERE community_id=?2 AND community_id=?3";
        if (view.getKind() == Kind.EVENT_VIEW) {
            subject = "SELECT 1 FROM events WHERE event_id=?2 AND community_id=?3";
        }
        final String query = "SELECT 1 FROM users WHERE user_id=?1 AND EXISTS (" + subject + ")";
        try (PreparedStatement sql = prepare(query, actor, view.getSubjectId(), view.getCommunityId());
                ResultSet found = sql.executeQuery()) {
            if (!found.next()) {
                throw new IllegalArgumentException("Unknown student or view subject.");
            }
        }
    }

    private PreparedStatement prepare(String query, Object... values) throws SQLException {
        final PreparedStatement sql = connection.prepareStatement(query);
        for (int index = 0; index < values.length; index++) {
            sql.setObject(index + 1, values[index]);
        }
        return sql;
    }
}
