package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import entity.BuddyRating;
import entity.Event;
import entity.MeetupFeedback;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;
import use_case.rate_buddy.RateBuddyDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.SharedMeetup;

/** Reads shared meetups and stores feedback for eligible participants. */
public final class SqliteRatingDataAccess
        implements ViewRateableBuddiesDataAccessInterface, RateBuddyDataAccessInterface {
    static final String ANSWER_COLUMNS = "r.has_met, r.score, r.meet_again, r.focus, r.other_focus, r.comment";
    private static final String SHARED_MEETUPS = " FROM events e "
            + "JOIN participations author ON author.event_id = e.event_id "
            + "JOIN participations buddy ON buddy.event_id = e.event_id AND buddy.user_id <> author.user_id ";
    private static final String ELIGIBLE = " WHERE author.user_id = ? AND COALESCE(e.ends_at_ms, e.starts_at_ms + "
            + Event.DEFAULT_DURATION.toMillis() + ") <= ? AND e.cancelled=0 ";
    private final SqliteDatabase database;

    public SqliteRatingDataAccess(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public List<RateableBuddyItem> findRateableBuddies(String userId, Instant asOf) {
        final String query = "SELECT e.event_id, e.title, e.starts_at_ms, buddy.user_id, u.display_name, "
                + ANSWER_COLUMNS + SHARED_MEETUPS
                + "JOIN users u ON u.user_id = buddy.user_id "
                + "LEFT JOIN buddy_ratings r ON r.event_id = e.event_id "
                + "AND r.rater_id = author.user_id AND r.ratee_id = buddy.user_id" + ELIGIBLE
                + "ORDER BY e.starts_at_ms DESC, e.event_id, buddy.user_id";
        try (Connection connection = database.openConnection();
                PreparedStatement sql = connection.prepareStatement(query)) {
            sql.setString(1, userId);
            sql.setLong(2, asOf.toEpochMilli());
            final List<RateableBuddyItem> items = new ArrayList<>();
            try (ResultSet rows = sql.executeQuery()) {
                while (rows.next()) {
                    items.add(readItem(rows));
                }
            }
            return items;
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not read shared meetups.", ex);
        }
    }

    private RateableBuddyItem readItem(ResultSet row) throws SQLException {
        return new RateableBuddyItem(
                new SharedMeetup(row.getString("event_id"), row.getString("title"),
                        Instant.ofEpochMilli(row.getLong("starts_at_ms"))),
                row.getString("user_id"), row.getString("display_name"), readFeedback(row));
    }

    static MeetupFeedback readFeedback(ResultSet row) throws SQLException {
        final boolean met = row.getBoolean("has_met");
        MeetupFeedback answers = null;
        if (met) {
            final int score = row.getInt("score");
            final MeetAgain again = MeetAgain.valueOf(row.getString("meet_again"));
            final String focus = row.getString("focus");
            final String comment = row.getString("comment");
            if (focus == null) {
                answers = MeetupFeedback.legacy(score, again == MeetAgain.YES, comment);
            }
            else {
                answers = MeetupFeedback.met(score, again, Focus.valueOf(focus), row.getString("other_focus"), comment);
            }
        }
        else if (!row.wasNull()) {
            answers = MeetupFeedback.notMet();
        }
        return answers;
    }

    @Override
    public boolean saveIfEligible(BuddyRating rating) {
        final String update = "INSERT INTO buddy_ratings "
                + "(rater_id, ratee_id, event_id, has_met, score, meet_again, focus, other_focus, comment, rated_at_ms)"
                + " SELECT author.user_id, buddy.user_id, e.event_id, ?, ?, ?, ?, ?, ?, ?" + SHARED_MEETUPS + ELIGIBLE
                + "AND buddy.user_id = ? AND e.event_id = ? "
                + "ON CONFLICT(rater_id, ratee_id, event_id) DO UPDATE SET has_met = excluded.has_met, "
                + "score = excluded.score, meet_again = excluded.meet_again, focus = excluded.focus, "
                + "other_focus = excluded.other_focus, comment = excluded.comment, rated_at_ms = excluded.rated_at_ms";
        try (Connection connection = database.openConnection();
                PreparedStatement sql = connection.prepareStatement(update)) {
            final long ratedAt = rating.getRatedAt().toEpochMilli();
            final MeetupFeedback answers = rating.getFeedback();
            Integer score = null;
            String meetAgain = null;
            if (answers.hasMet()) {
                score = answers.getScore();
                meetAgain = answers.getMeetAgain().name();
            }
            bind(sql, answers.hasMet(), score, meetAgain, Objects.toString(answers.getFocus(), null),
                    answers.getOtherFocus(), answers.getComment(), ratedAt,
                    rating.getRaterId(), ratedAt, rating.getRateeId(), rating.getEventId());
            return sql.executeUpdate() == 1;
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not save buddy rating.", ex);
        }
    }

    private void bind(PreparedStatement sql, Object... values) throws SQLException {
        int parameter = 1;
        for (Object value : values) {
            sql.setObject(parameter, value);
            parameter++;
        }
    }
}
