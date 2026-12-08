package data_access.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.Community;
import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.cancel_event.CancelEventDataAccessInterface.Outcome;

class SqliteEventChangesTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final Instant NOW = ZonedDateTime.of(2026, 11, 24, 12, 0, 0, 0, TORONTO).toInstant();
    private static final Instant START = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, TORONTO).toInstant();
    private static final String HOST = "u-old-host";
    private static final String EVENT = "e-old";
    private static final int CAPACITY = 4;
    private static final int RACERS = 8;

    @TempDir
    Path directory;

    private String dbPath() {
        return directory.resolve("campusbuddy.db").toString();
    }

    @Test
    void aCancelledEventStaysCancelledAfterReopening() {
        final SqliteDataAccessBundle first = new SqliteDataAccessBundle(dbPath());
        assertTrue(first.signupDataAccess().saveUser(
                new CommonUserFactory().create(HOST, "oldhost", first.passwordHasher().hash("secret1"))));
        first.createEventDataAccess().saveEvent(
                new Event(EVENT, Community.STUDY_ID, HOST, "Review", "Notes", CAPACITY, START));
        assertEquals(Outcome.CANCELLED, first.cancelEventDataAccess().cancelAtomically(EVENT, NOW).getOutcome());

        final SqliteDataAccessBundle reopened = new SqliteDataAccessBundle(dbPath());
        assertTrue(reopened.cancelEventDataAccess().findEventById(EVENT).orElseThrow().isCancelled());
        assertEquals(Outcome.ALREADY_CANCELLED,
                reopened.cancelEventDataAccess().cancelAtomically(EVENT, NOW).getOutcome());
    }

    @Test
    void publishingForAnUnknownOrganizerSavesNothing() {
        final SqliteDataAccessBundle bundle = new SqliteDataAccessBundle(dbPath());
        final Event orphan = new Event(EVENT, Community.STUDY_ID, "u-nobody", "Review", "Notes", CAPACITY, START);
        assertThrows(IllegalStateException.class,
                () -> bundle.createEventDataAccess().saveEventWithOrganizer(orphan, NOW));
        assertTrue(bundle.cancelEventDataAccess().findEventById(EVENT).isEmpty());
        assertEquals(0, bundle.browseEventsDataAccess().countParticipants(EVENT));
    }

    @Test
    void aDatabaseFromBeforeCancellingGainsTheColumnAndKeepsItsEvents() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath());
                Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE users (user_id TEXT PRIMARY KEY NOT NULL, username TEXT UNIQUE NOT NULL, "
                    + "password_hash TEXT NOT NULL, display_name TEXT NOT NULL, bio TEXT NOT NULL, "
                    + "contact_info TEXT NOT NULL, weekend_style TEXT NOT NULL, interested_communities TEXT NOT NULL)");
            sql.execute("CREATE TABLE communities (community_id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL)");
            sql.execute("CREATE TABLE events (event_id TEXT PRIMARY KEY NOT NULL, community_id TEXT NOT NULL, "
                    + "creator_id TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, "
                    + "capacity INTEGER NOT NULL CHECK (capacity BETWEEN 1 AND 100), starts_at_ms INTEGER NOT NULL)");
            sql.execute("INSERT INTO users VALUES ('" + HOST + "', 'oldhost', 'hash', 'Old Host', '', '', '', '')");
            sql.execute("INSERT INTO communities VALUES ('study', 'Study')");
            sql.execute("INSERT INTO events VALUES ('" + EVENT + "', 'study', '" + HOST + "', 'Review', 'Notes', "
                    + CAPACITY + ", " + START.toEpochMilli() + ")");
        }

        final SqliteDataAccessBundle bundle = new SqliteDataAccessBundle(dbPath());
        assertTrue(eventColumns().containsAll(List.of("cancelled", "ends_at_ms")));
        final CancelEventDataAccessInterface cancel = bundle.cancelEventDataAccess();
        assertFalse(cancel.findEventById(EVENT).orElseThrow().isCancelled());
        assertEquals(START.plus(Event.DEFAULT_DURATION), cancel.findEventById(EVENT).orElseThrow().getEndsAt());
        assertEquals(Outcome.CANCELLED, cancel.cancelAtomically(EVENT, NOW).getOutcome());
        assertTrue(new SqliteDataAccessBundle(dbPath()).cancelEventDataAccess().findEventById(EVENT).orElseThrow()
                .isCancelled());
    }

    @Test
    void concurrentCancelsFromSeparateConnectionsCancelExactlyOnce() throws Exception {
        final SqliteDataAccessBundle bundle = new SqliteDataAccessBundle(dbPath());
        assertTrue(bundle.signupDataAccess().saveUser(
                new CommonUserFactory().create(HOST, "oldhost", bundle.passwordHasher().hash("secret1"))));
        bundle.createEventDataAccess().saveEvent(
                new Event(EVENT, Community.STUDY_ID, HOST, "Review", "Notes", CAPACITY, START));
        final ExecutorService pool = Executors.newFixedThreadPool(RACERS);
        final CountDownLatch go = new CountDownLatch(1);
        final List<Future<Outcome>> results = new ArrayList<>();
        try {
            for (int racer = 0; racer < RACERS; racer++) {
                final CancelEventDataAccessInterface cancel = new SqliteDataAccessBundle(dbPath())
                        .cancelEventDataAccess();
                results.add(pool.submit(() -> {
                    go.await();
                    return cancel.cancelAtomically(EVENT, NOW).getOutcome();
                }));
            }
            go.countDown();
            int cancelled = 0;
            for (Future<Outcome> result : results) {
                final Outcome outcome = result.get(30, TimeUnit.SECONDS);
                if (outcome == Outcome.CANCELLED) {
                    cancelled++;
                }
                else {
                    assertEquals(Outcome.ALREADY_CANCELLED, outcome);
                }
            }
            assertEquals(1, cancelled);
        }
        finally {
            pool.shutdownNow();
        }
    }

    private List<String> eventColumns() throws Exception {
        final List<String> columns = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath());
                Statement sql = connection.createStatement();
                ResultSet info = sql.executeQuery("PRAGMA table_info(events)")) {
            while (info.next()) {
                columns.add(info.getString("name"));
            }
        }
        return columns;
    }
}
