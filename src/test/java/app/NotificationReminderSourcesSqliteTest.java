package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.sqlite.SqliteDatabase;
import data_access.sqlite.SqliteEventDataAccess;
import data_access.sqlite.SqliteNotificationDataAccess;
import data_access.sqlite.SqliteRatingDataAccess;
import entity.BuddyRating;
import entity.MeetupFeedback;
import entity.NotificationType;
import use_case.remind_events.RemindEventsInputData;
import use_case.remind_events.RemindEventsInteractor;
import use_case.remind_events.RemindEventsOutputBoundary;

/** Exercises reminder synchronization against the persisted meetup questionnaire. */
class NotificationReminderSourcesSqliteTest {
    private static final String OWNER = "owner";
    private static final String FIRST = "first";
    private static final String SECOND = "second";
    private static final String EVENT = "past-event";
    private static final Instant NOW = Instant.parse("2026-12-01T18:00:00Z");

    @TempDir
    Path directory;
    private SqliteRatingDataAccess ratings;
    private SqliteNotificationDataAccess notifications;
    private NotificationReminderSources sources;
    private RemindEventsInteractor interactor;

    @BeforeEach
    void setUp() throws SQLException {
        final SqliteDatabase database = new SqliteDatabase(directory.resolve("reminders.db").toString());
        database.initializeSchema();
        final SqliteEventDataAccess events = new SqliteEventDataAccess(database);
        seedMeetup(database);
        ratings = new SqliteRatingDataAccess(database);
        notifications = new SqliteNotificationDataAccess(database);
        sources = new NotificationReminderSources(events, ratings);
        interactor = new RemindEventsInteractor(sources, sources, notifications,
                new RemindEventsOutputBoundary() {
                    @Override
                    public void prepareSuccessView(String userId) {
                        assertEquals(OWNER, userId);
                    }

                    @Override
                    public void prepareFailView(String userId, String errorMessage) {
                        fail(errorMessage);
                    }
                }, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void completedDidNotMeetAnswersRemoveReminderOnlyAfterLastUnansweredBuddy() {
        assertEquals(1, sources.findPendingFeedback(OWNER, NOW).size());
        synchronize();
        assertOneFeedbackReminder();

        saveDidNotMeet(FIRST);
        assertEquals(1, sources.findPendingFeedback(OWNER, NOW).size());
        synchronize();
        assertOneFeedbackReminder();

        saveDidNotMeet(SECOND);
        assertTrue(sources.findPendingFeedback(OWNER, NOW).isEmpty());
        synchronize();
        assertTrue(notifications.findNotificationsByUser(OWNER).isEmpty());

        synchronize();
        assertTrue(notifications.findNotificationsByUser(OWNER).isEmpty());
    }

    private void saveDidNotMeet(String buddy) {
        assertTrue(ratings.saveIfEligible(new BuddyRating(OWNER, buddy, EVENT, MeetupFeedback.notMet(), NOW)));
        final var saved = ratings.findRateableBuddies(OWNER, NOW).stream()
                .filter(item -> buddy.equals(item.getBuddyUserId()))
                .findFirst().orElseThrow();
        assertTrue(saved.isAnswered());
        assertFalse(saved.isAlreadyRated());
    }

    private void synchronize() {
        interactor.execute(new RemindEventsInputData(OWNER));
    }

    private void assertOneFeedbackReminder() {
        final var rows = notifications.findNotificationsByUser(OWNER);
        assertEquals(1, rows.size());
        assertEquals(NotificationType.FEEDBACK_REMINDER, rows.get(0).getType());
        assertEquals(EVENT, rows.get(0).getTargetId());
    }

    private static void seedMeetup(SqliteDatabase database) throws SQLException {
        try (Connection connection = database.openConnection();
                Statement statement = connection.createStatement()) {
            final String users = "INSERT INTO users (user_id, username, password_hash, display_name, bio, "
                    + "contact_info, weekend_style, interested_communities) VALUES ";
            statement.executeUpdate(users + "('owner', 'owner', 'hash', 'Owner', '', '', '', ''), "
                    + "('first', 'first', 'hash', 'First', '', '', '', ''), "
                    + "('second', 'second', 'hash', 'Second', '', '', '', '')");
            statement.executeUpdate("INSERT INTO communities (community_id, name) VALUES ('reminder-test', 'Test')");
            statement.executeUpdate("INSERT INTO events (event_id, community_id, creator_id, title, description, "
                    + "capacity, starts_at_ms) VALUES "
                    + "('past-event', 'reminder-test', 'owner', 'Past meetup', '', 3, 0)");
            statement.executeUpdate("INSERT INTO participations (user_id, event_id, joined_at_ms) VALUES "
                    + "('owner', 'past-event', 0), ('first', 'past-event', 0), ('second', 'past-event', 0)");
        }
    }
}
