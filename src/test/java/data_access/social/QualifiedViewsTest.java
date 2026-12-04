package data_access.social;

import static data_access.social.BehaviorStoreFixture.ACTOR;
import static data_access.social.BehaviorStoreFixture.EVENT;
import static data_access.social.BehaviorStoreFixture.PEER;
import static entity.Community.FOOD_ID;
import static entity.Community.STUDY_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import app.SqliteDataAccessBundle;
import data_access.in_memory.InMemoryCampusBuddyStore;
import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;
import entity.CommonUserFactory;

class QualifiedViewsTest {
    // Two different UTC dates, one Toronto date. Local midnight is one second after LATER.
    private static final Instant FIRST = Instant.parse("2026-12-01T23:59:59.123456789Z");
    private static final Instant LATER = Instant.parse("2026-12-02T04:59:59Z");
    private static final Instant MIDNIGHT = LATER.plusSeconds(1);

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void viewsKeepEarliestVisitPerActorSubjectKindAndTorontoDate(boolean sqlite, @TempDir Path folder) {
        final var store = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db")).store();
        final var event = new ActivityEvidence(Kind.EVENT_VIEW, EVENT, STUDY_ID, FIRST);
        final var community = new ActivityEvidence(Kind.COMMUNITY_VIEW, STUDY_ID, STUDY_ID, LATER);
        store.recordView(ACTOR, new ActivityEvidence(Kind.EVENT_VIEW, EVENT, STUDY_ID, LATER));
        store.recordView(ACTOR, event);
        store.recordView(ACTOR, event);
        store.recordView(ACTOR, community);
        store.recordView(ACTOR, new ActivityEvidence(Kind.EVENT_VIEW, EVENT, STUDY_ID, MIDNIGHT));
        store.recordView(PEER, community);
        assertTrue(store.history(ACTOR, FIRST.minusNanos(1)).isEmpty());
        assertEquals(1, store.history(ACTOR, FIRST).size());
        assertEquals(Set.of(FIRST, LATER), times(store.history(ACTOR, LATER)));
        assertEquals(3, store.history(ACTOR, MIDNIGHT).size());
        assertEquals(Set.of(FIRST, LATER, MIDNIGHT), times(store.history(ACTOR, MIDNIGHT)));
        final List<ActivityEvidence> peer = store.history(PEER, MIDNIGHT);
        assertEquals(1, peer.size());
        assertEquals(Kind.COMMUNITY_VIEW, peer.get(0).getKind());
        assertEquals(STUDY_ID, peer.get(0).getSubjectId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsUnknownSubjectsActorsAndForgedCategoryOrAction(boolean sqlite, @TempDir Path folder) {
        final var store = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db")).store();
        rejects(store, "missing", Kind.EVENT_VIEW, EVENT, STUDY_ID);
        rejects(store, ACTOR, Kind.EVENT_VIEW, "missing", STUDY_ID);
        rejects(store, ACTOR, Kind.EVENT_VIEW, EVENT, FOOD_ID);
        rejects(store, ACTOR, Kind.COMMUNITY_VIEW, STUDY_ID, FOOD_ID);
        rejects(store, ACTOR, Kind.COMMUNITY_VIEW, "all", "all");
        rejects(store, ACTOR, Kind.MET, EVENT, STUDY_ID);
        assertTrue(store.history(ACTOR, MIDNIGHT).isEmpty());
    }

    private static void rejects(BehaviorHistoryStore store, String actor, Kind kind, String subject, String community) {
        assertThrows(IllegalArgumentException.class, () -> {
            store.recordView(actor, new ActivityEvidence(kind, subject, community, FIRST));
        });
    }

    @Test
    void concurrentWritersRetainOneEarliestVisitAfterReopening(@TempDir Path folder) throws Exception {
        final Path file = folder.resolve("activities.db");
        final var first = new BehaviorStoreFixture(true, file).store();
        final var second = reopen(file);
        final var pool = Executors.newFixedThreadPool(2);
        try {
            final List<Callable<Void>> calls = List.of(
                    () -> recordEvent(first, LATER), () -> recordEvent(second, FIRST));
            for (var task : pool.invokeAll(calls)) {
                task.get();
            }
        }
        finally {
            pool.shutdownNow();
        }
        final List<ActivityEvidence> entries = reopen(file).history(ACTOR, MIDNIGHT);
        assertEquals(1, entries.size());
        assertEquals(FIRST, entries.get(0).getOccurredAt());
    }

    @Test
    void memoryAdaptersConnectedToTheSameAccountStoreShareVisits() {
        final var accounts = new InMemoryCampusBuddyStore();
        accounts.putUser(new CommonUserFactory().create(ACTOR, ACTOR, "fixture"));
        final var first = new BehaviorHistoryStore(new MemorySocialTables(accounts));
        final var second = new BehaviorHistoryStore(new MemorySocialTables(accounts));
        first.recordView(ACTOR, new ActivityEvidence(Kind.COMMUNITY_VIEW, STUDY_ID, STUDY_ID, FIRST));
        second.recordView(ACTOR, new ActivityEvidence(Kind.COMMUNITY_VIEW, STUDY_ID, STUDY_ID, LATER));
        assertEquals(Set.of(FIRST), times(second.history(ACTOR, LATER)));
    }

    private static Void recordEvent(BehaviorHistoryStore store, Instant visited) {
        store.recordView(ACTOR, new ActivityEvidence(Kind.EVENT_VIEW, EVENT, STUDY_ID, visited));
        return null;
    }

    private static Set<Instant> times(List<ActivityEvidence> evidence) {
        return evidence.stream().map(ActivityEvidence::getOccurredAt).collect(Collectors.toSet());
    }

    private static BehaviorHistoryStore reopen(Path file) {
        return new BehaviorHistoryStore(new SqliteDataAccessBundle(file.toString()).socialTransactions());
    }
}
