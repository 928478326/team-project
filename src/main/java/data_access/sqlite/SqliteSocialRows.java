package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;

import data_access.social.SocialRows;
import entity.ActivityEvidence;
import entity.CourseEnrollment;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;
import entity.MeetupSignal;

/** Parameterized queries scoped to one database transaction. */
final class SqliteSocialRows implements SocialRows {
    private final Connection connection;

    SqliteSocialRows(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Map<String, String> entries(String bucket, String owner) {
        final Map<String, String> result = new HashMap<>();
        try (PreparedStatement sql = prepare("SELECT item, value FROM social_data WHERE bucket=? AND owner=?",
                bucket, owner); ResultSet rows = sql.executeQuery()) {
            while (rows.next()) {
                result.put(rows.getString(1), rows.getString(2));
            }
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
        return result;
    }

    @Override
    public String entry(String bucket, String owner, String key) {
        String value = null;
        try (PreparedStatement sql = prepare("SELECT value FROM social_data WHERE bucket=? AND owner=? AND item=?",
                bucket, owner, key); ResultSet row = sql.executeQuery()) {
            if (row.next()) {
                value = row.getString(1);
            }
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
        return value;
    }

    @Override
    public int count(String bucket, String owner) {
        try (PreparedStatement sql = prepare("SELECT COUNT(*) FROM social_data WHERE bucket=? AND owner=?",
                bucket, owner); ResultSet row = sql.executeQuery()) {
            row.next();
            return row.getInt(1);
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
    }

    @Override
    public void put(String bucket, String owner, String key, String value) {
        try (PreparedStatement sql = prepare("INSERT INTO social_data(bucket,owner,item,value) VALUES(?,?,?,?) "
                + "ON CONFLICT(bucket,owner,item) DO UPDATE SET value=excluded.value", bucket, owner, key, value)) {
            sql.executeUpdate();
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
    }

    @Override
    public String name(String id) {
        return field("SELECT display_name FROM users WHERE user_id=?", id);
    }

    @Override
    public String bio(String id) {
        return field("SELECT bio FROM users WHERE user_id=?", id);
    }

    @Override
    public Set<String> interests(String id) {
        final JSONArray array = new JSONArray(field("SELECT interested_communities FROM users WHERE user_id=?", id));
        final Set<String> ids = new LinkedHashSet<>();
        array.forEach(value -> ids.add(value.toString()));
        return ids;
    }

    @Override
    public List<MeetupSignal> meetupSignals(String actor) {
        final List<MeetupSignal> signals = new ArrayList<>();
        final String query = "SELECT rater_id, ratee_id, event_id, rated_at_ms, score, meet_again, focus "
                + "FROM buddy_ratings WHERE has_met=1 AND (rater_id=? OR ratee_id=?)";
        try (PreparedStatement sql = prepare(query, actor, actor); ResultSet rows = sql.executeQuery()) {
            while (rows.next()) {
                final String focusName = rows.getString("focus");
                Focus focus = null;
                if (focusName != null) {
                    focus = Focus.valueOf(focusName);
                }
                signals.add(new MeetupSignal(rows.getString("rater_id"), rows.getString("ratee_id"),
                        rows.getString("event_id"), Instant.ofEpochMilli(rows.getLong("rated_at_ms")),
                        rows.getInt("score"), MeetAgain.valueOf(rows.getString("meet_again")), focus));
            }
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
        return signals;
    }

    @Override
    public List<ActivityEvidence> activityHistory(String actor, Instant asOf) {
        return new SqliteBehaviorRows(connection).history(actor, asOf);
    }

    @Override
    public void recordView(String actor, ActivityEvidence view, LocalDate day) {
        new SqliteBehaviorRows(connection).recordView(actor, view, day);
    }

    @Override
    public Set<String> courses(String userId) {
        final Set<String> courses = new LinkedHashSet<>();
        try (PreparedStatement sql = prepare("SELECT course_code FROM course_enrollments WHERE user_id=?", userId);
                ResultSet rows = sql.executeQuery()) {
            while (rows.next()) {
                courses.add(CourseEnrollment.normalizeCourseCode(rows.getString("course_code")));
            }
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
        return courses;
    }

    @Override
    public void updateProfile(String id, String bio, Set<String> interests) {
        try (PreparedStatement sql = prepare("UPDATE users SET bio=?, interested_communities=? WHERE user_id=?",
                bio, new JSONArray(interests).toString(), id)) {
            if (sql.executeUpdate() != 1) {
                throw new IllegalArgumentException("Unknown student.");
            }
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
    }

    private String field(String query, String id) {
        try (PreparedStatement sql = prepare(query, id); ResultSet row = sql.executeQuery()) {
            if (!row.next()) {
                throw new IllegalArgumentException("Unknown student.");
            }
            return row.getString(1);
        }
        catch (SQLException ex) {
            throw failure(ex);
        }
    }

    private PreparedStatement prepare(String query, String... values) throws SQLException {
        final PreparedStatement sql = connection.prepareStatement(query);
        for (int index = 0; index < values.length; index++) {
            sql.setString(index + 1, values[index]);
        }
        return sql;
    }

    private static IllegalStateException failure(SQLException cause) {
        return new IllegalStateException("Could not read or save social data.", cause);
    }
}
