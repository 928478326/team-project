package data_access.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Event;
import entity.MeetupFeedback;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;

class SqliteRatingTest {
    private static final Instant STARTED = Instant.ofEpochMilli(40);
    private static final Instant ENDED = Instant.ofEpochMilli(100);

    @TempDir
    private Path directory;

    private SqliteDatabase database() {
        return new SqliteDatabase(directory.resolve("campusbuddy.db").toString());
    }

    @Test
    void upgradesAnAccountOnlyFileAndKeepsItsExistingUser() throws SQLException {
        final SqliteDatabase database = database();
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE users (user_id TEXT PRIMARY KEY NOT NULL, username TEXT UNIQUE NOT NULL, "
                    + "password_hash TEXT NOT NULL, display_name TEXT NOT NULL, bio TEXT NOT NULL, "
                    + "contact_info TEXT NOT NULL, weekend_style TEXT NOT NULL, interested_communities TEXT NOT NULL)");
            sql.execute("INSERT INTO users VALUES ('henry', 'henry', 'old-hash', 'Henry', '', '', "
                    + "'STUDY_FOCUS', '[]')");
        }
        database.initializeSchema();
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement();
                ResultSet result = sql.executeQuery("SELECT username, (SELECT COUNT(*) FROM sqlite_master "
                        + "WHERE type = 'table' AND name IN ('events','participations','buddy_ratings')) FROM users")) {
            assertTrue(result.next());
            assertEquals("henry", result.getString(1));
            assertEquals(3, result.getInt(2));
        }
    }

    @Test
    void listsOnlyOtherParticipantsInSharedEndedMeetups() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        assertTrue(ratings.findRateableBuddies("gracie", ENDED.minusMillis(1)).isEmpty());
        assertTrue(ratings.findRateableBuddies("alex", ENDED).isEmpty());
        final List<RateableBuddyItem> items = ratings.findRateableBuddies("gracie", ENDED);
        assertEquals(1, items.size());
        final RateableBuddyItem item = items.get(0);
        assertEquals("henry", item.getBuddyUserId());
        assertEquals("henry", item.getBuddyDisplayName());
        assertEquals("study-1", item.getEventId());
        assertEquals("Study together", item.getEventTitle());
        assertEquals(STARTED, item.getEventStartsAt());
        assertFalse(item.isAlreadyRated());
    }

    @Test
    void refusesFutureOrUnsharedMeetupsAndRechecksEligibilityWhenEditing() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        assertFalse(ratings.saveIfEligible(feedback("gracie", "henry", ENDED.minusMillis(1))));
        assertFalse(ratings.saveIfEligible(feedback("alex", "henry", ENDED)));
        assertFalse(ratings.saveIfEligible(feedback("gracie", "alex", ENDED)));
        assertFalse(ratings.saveIfEligible(new BuddyRating("gracie", "henry", "missing", 3, false, "", ENDED)));
        assertTrue(ratings.saveIfEligible(feedback("gracie", "henry", ENDED)));
        try (Connection connection = database().openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("UPDATE events SET ends_at_ms = 101 WHERE event_id = 'study-1'");
        }
        assertFalse(ratings.saveIfEligible(new BuddyRating("gracie", "henry", "study-1", 5, true, "Edit", ENDED)));
        final RateableBuddyItem previous = ratings.findRateableBuddies("gracie", ENDED.plusMillis(1)).get(0);
        assertEquals("First", previous.getExistingComment());
    }

    @Test
    void aMeetupSavedWithoutAnEndOpensOneHourAfterItsStart() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        try (Connection connection = database().openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("UPDATE events SET ends_at_ms = NULL WHERE event_id = 'study-1'");
        }
        final Instant defaultEnd = STARTED.plus(Event.DEFAULT_DURATION);
        assertTrue(ratings.findRateableBuddies("gracie", defaultEnd.minusMillis(1)).isEmpty());
        assertFalse(ratings.saveIfEligible(feedback("gracie", "henry", defaultEnd.minusMillis(1))));
        assertEquals(1, ratings.findRateableBuddies("gracie", defaultEnd).size());
        assertTrue(ratings.saveIfEligible(feedback("gracie", "henry", defaultEnd)));
    }

    @Test
    void keepsTwoMeetupsWithTheSameBuddySeparate() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        try (Connection connection = database().openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("INSERT INTO events (event_id, community_id, creator_id, title, description, capacity, "
                    + "starts_at_ms, ends_at_ms) VALUES ('study-2', 'study', 'henry', 'Another meetup', '', 3, "
                    + "41, 101)");
            sql.execute("INSERT INTO participations (user_id, event_id, joined_at_ms) VALUES "
                    + "('gracie', 'study-2', 0), ('henry', 'study-2', 0)");
        }
        assertTrue(ratings.saveIfEligible(feedback("gracie", "henry", ENDED)));
        final Instant later = ENDED.plusMillis(1);
        final List<RateableBuddyItem> items = ratings.findRateableBuddies("gracie", later);
        assertEquals(2, items.size());
        assertEquals("study-2", items.get(0).getEventId());
        assertFalse(items.get(0).isAlreadyRated());
        assertEquals("First", items.get(1).getExistingComment());
        assertTrue(ratings.saveIfEligible(new BuddyRating("gracie", "henry", "study-2", 5, true, "Second", later)));
        final List<RateableBuddyItem> updated = ratings.findRateableBuddies("gracie", later);
        assertEquals("Second", updated.get(0).getExistingComment());
        assertEquals("First", updated.get(1).getExistingComment());
    }

    @Test
    void reopeningShowsOnlyTheAuthorsLatestFeedback() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        assertTrue(ratings.saveIfEligible(feedback("gracie", "henry", ENDED)));
        assertFalse(ratings.findRateableBuddies("henry", ENDED).get(0).isAlreadyRated());
        assertTrue(ratings.saveIfEligible(feedback("henry", "gracie", ENDED)));
        final Instant later = ENDED.plusSeconds(60);
        assertTrue(ratings.saveIfEligible(new BuddyRating("gracie", "henry", "study-1", 5, true, "Updated", later)));

        final SqliteDatabase reopened = database();
        reopened.initializeSchema();
        final SqliteRatingDataAccess reader = new SqliteRatingDataAccess(reopened);
        final List<RateableBuddyItem> items = reader.findRateableBuddies("gracie", later);
        assertEquals(1, items.size());
        assertTrue(items.get(0).isAlreadyRated());
        assertEquals(5, items.get(0).getExistingScore());
        assertTrue(items.get(0).isExistingWouldMeetAgain());
        assertEquals("Updated", items.get(0).getExistingComment());
        assertEquals("First", reader.findRateableBuddies("henry", later).get(0).getExistingComment());
        final List<BuddyRating> history = new SqliteRecommendationDataAccess(reopened).findAllRatings();
        assertEquals(2, history.size());
        final BuddyRating updated = history.stream().filter(rating -> "gracie".equals(rating.getRaterId()))
                .findFirst().orElseThrow();
        assertEquals("henry", updated.getRateeId());
        assertEquals("study-1", updated.getEventId());
        assertEquals(5, updated.getScore());
        assertEquals(later, updated.getRatedAt());
    }

    @Test
    void preservesLegacyRatingsAndNeverConvertsUncheckedToRefusal() throws SQLException {
        setupMeetup();
        final SqliteDatabase database = database();
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE buddy_ratings");
            sql.execute("CREATE TABLE buddy_ratings (rater_id TEXT, ratee_id TEXT, event_id TEXT, "
                    + "score INTEGER NOT NULL, would_meet_again INTEGER NOT NULL, comment TEXT, rated_at_ms INTEGER)");
            sql.execute("INSERT INTO buddy_ratings VALUES ('gracie','henry','study-1',5,0,'old note',101), "
                    + "('henry','gracie','study-1',4,1,'',102)");
        }
        database.initializeSchema();
        database.initializeSchema();
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement();
                ResultSet rows = sql.executeQuery("SELECT * FROM buddy_ratings ORDER BY rater_id")) {
            assertTrue(rows.next());
            assertEquals("UNANSWERED", rows.getString("meet_again"));
            assertEquals(5, rows.getInt("score"));
            assertEquals("old note", rows.getString("comment"));
            assertEquals(101, rows.getLong("rated_at_ms"));
            assertTrue(rows.next());
            assertEquals("YES", rows.getString("meet_again"));
            assertFalse(rows.next());
        }
        final List<BuddyRating> history = new SqliteRecommendationDataAccess(database).findAllRatings();
        assertEquals(MeetAgain.UNANSWERED, history.get(0).getFeedback().getMeetAgain());
        assertEquals(MeetAgain.YES, history.get(1).getFeedback().getMeetAgain());
    }

    @Test
    void keepsNonMeetingsOutOfHistoryAndAllowsCorrectionsInEitherDirection() throws SQLException {
        final SqliteRatingDataAccess ratings = setupMeetup();
        final SqliteRecommendationDataAccess history = new SqliteRecommendationDataAccess(database());
        saveSurvey(ratings, MeetupFeedback.met(5, MeetAgain.UNSURE, Focus.OTHER, "Quieter venue", "Great!"));
        final MeetupFeedback saved = history.findAllRatings().get(0).getFeedback();
        assertEquals(MeetAgain.UNSURE, saved.getMeetAgain());
        assertEquals(Focus.OTHER, saved.getFocus());
        assertEquals("Quieter venue", saved.getOtherFocus());
        saveSurvey(ratings, MeetupFeedback.notMet());

        final SqliteDatabase reopened = database();
        reopened.initializeSchema();
        final SqliteRatingDataAccess reader = new SqliteRatingDataAccess(reopened);
        final RateableBuddyItem absent = reader.findRateableBuddies("gracie", ENDED).get(0);
        assertTrue(absent.isAnswered());
        assertFalse(absent.hasMet());
        try (Connection connection = reopened.openConnection(); Statement sql = connection.createStatement();
                ResultSet rows = sql.executeQuery("SELECT COUNT(*) FROM buddy_ratings WHERE has_met = 0 "
                        + "AND score IS NULL AND meet_again IS NULL AND focus IS NULL AND other_focus = ''")) {
            assertTrue(rows.next());
            assertEquals(1, rows.getInt(1));
        }
        assertTrue(history.findAllRatings().isEmpty());
        assertFalse(reader.findRateableBuddies("henry", ENDED).get(0).isAnswered());
        saveSurvey(reader, MeetupFeedback.met(2, MeetAgain.NO, Focus.AVAILABILITY, "", ""));
        final List<BuddyRating> updated = history.findAllRatings();
        assertEquals(1, updated.size());
        assertEquals(2, updated.get(0).getScore());
        assertEquals(MeetAgain.NO, updated.get(0).getFeedback().getMeetAgain());
        assertEquals(Focus.AVAILABILITY, updated.get(0).getFeedback().getFocus());
        assertEquals("", updated.get(0).getFeedback().getOtherFocus());
    }

    private void saveSurvey(SqliteRatingDataAccess ratings, MeetupFeedback answers) {
        assertTrue(ratings.saveIfEligible(new BuddyRating("gracie", "henry", "study-1", answers, ENDED)));
    }

    private BuddyRating feedback(String author, String buddy, Instant time) {
        return new BuddyRating(author, buddy, "study-1", 3, false, "First", time);
    }

    private SqliteRatingDataAccess setupMeetup() throws SQLException {
        final SqliteDatabase database = database();
        database.initializeSchema();
        insertUser(database, "gracie");
        insertUser(database, "henry");
        insertUser(database, "alex");
        try (Connection connection = database.openConnection(); Statement sql = connection.createStatement()) {
            sql.execute("INSERT INTO communities (community_id, name) VALUES ('study', 'Study')");
            sql.execute("INSERT INTO events (event_id, community_id, creator_id, title, description, capacity, "
                    + "starts_at_ms, ends_at_ms) VALUES ('study-1', 'study', 'gracie', 'Study together', '', 3, "
                    + "40, 100)");
            sql.execute("INSERT INTO participations (user_id, event_id, joined_at_ms) VALUES "
                    + "('gracie', 'study-1', 0), ('henry', 'study-1', 0)");
        }
        return new SqliteRatingDataAccess(database);
    }

    private void insertUser(SqliteDatabase database, String name) {
        assertTrue(new SqliteUserDataAccess(database).saveUser(new CommonUserFactory().create(name, name, "fixture")));
    }
}
