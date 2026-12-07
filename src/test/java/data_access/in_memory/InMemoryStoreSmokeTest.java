package data_access.in_memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.Event;
import use_case.join_event.JoinEventDataAccessInterface;

/**
 * Smoke tests verifying the Day-1 {@link InMemoryCampusBuddyStore} seed data and atomic join
 * semantics so Tracks B, C, and D can rely on it for independent development.
 */
class InMemoryStoreSmokeTest {

    @Test
    void testSeededStoreContainsEightDemoAccountsAndFiveCommunities() {
        final Sha256PasswordHasher hasher = new Sha256PasswordHasher();
        final InMemoryCampusBuddyStore store = InMemoryCampusBuddyStore.createSeeded(hasher);
        final InMemoryUserDataAccess userDao = new InMemoryUserDataAccess(store);
        final InMemoryEventDataAccess eventDao = new InMemoryEventDataAccess(store);

        assertEquals(8, store.usersById().size());
        assertTrue(userDao.existsByUsername("james"));
        assertTrue(userDao.existsByUsername("herry"));
        assertTrue(userDao.existsByUsername("gracie"));
        assertTrue(userDao.existsByUsername("henry"));
        assertTrue(userDao.existsByUsername("alex"));
        assertEquals(5, eventDao.findAllCommunities().size());
    }

    @Test
    void testAtomicJoinEnforcesIdempotencyCapacityAndClosedWindow() {
        final InMemoryCampusBuddyStore store = new InMemoryCampusBuddyStore();
        final InMemoryEventDataAccess eventDao = new InMemoryEventDataAccess(store);
        final Instant start = Instant.parse("2026-12-10T18:00:00Z");
        final Event smallEvent = new Event("e-cap-1", Community.STUDY_ID, "u-host", "Mini Study", "", 1, start);
        eventDao.saveEvent(smallEvent);

        final Instant beforeStart = start.minusSeconds(3600);
        final JoinEventDataAccessInterface.JoinAttemptResult first =
                eventDao.joinAtomically("u-a", "e-cap-1", beforeStart);
        assertEquals(JoinEventDataAccessInterface.Outcome.JOINED, first.getOutcome());
        assertEquals(1, first.getJoinedCount());

        // Repeat join by same user is idempotent and preserves original joinedAt.
        final JoinEventDataAccessInterface.JoinAttemptResult repeat =
                eventDao.joinAtomically("u-a", "e-cap-1", beforeStart.plusSeconds(60));
        assertEquals(JoinEventDataAccessInterface.Outcome.ALREADY_JOINED, repeat.getOutcome());
        assertEquals(beforeStart, repeat.getJoinedAt());
        assertEquals(1, repeat.getJoinedCount());

        // Second distinct user is rejected because capacity == 1.
        final JoinEventDataAccessInterface.JoinAttemptResult full =
                eventDao.joinAtomically("u-b", "e-cap-1", beforeStart.plusSeconds(120));
        assertEquals(JoinEventDataAccessInterface.Outcome.FULL, full.getOutcome());

        // Join attempt at or after startsAt returns EVENT_CLOSED.
        final Event openEvent = new Event("e-closed", Community.STUDY_ID, "u-host", "Closed", "", 5, start);
        eventDao.saveEvent(openEvent);
        final JoinEventDataAccessInterface.JoinAttemptResult closed =
                eventDao.joinAtomically("u-c", "e-closed", start);
        assertEquals(JoinEventDataAccessInterface.Outcome.EVENT_CLOSED, closed.getOutcome());
    }
}
