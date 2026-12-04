package data_access.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import app.DataAccessBundle;
import app.InMemoryDataAccessBundle;
import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

class ImpressionStoreTest {
    private static final String ACTOR = "reader";
    private static final String PEER = "second-reader";
    private static final Instant FIRST = Instant.parse("2026-12-01T20:30:00.000000001Z");
    private static final Instant LATER = FIRST.plusNanos(1);

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void countsEachDisplayOnceAcrossRetriesAndKeepsActorsAndSurfacesIndependent(boolean sqlite, @TempDir Path folder) {
        final DataAccessBundle campus;
        if (sqlite) {
            campus = new SqliteDataAccessBundle(folder.resolve("metrics.db").toString());
        }
        else {
            campus = new InMemoryDataAccessBundle();
        }
        createReaders(campus);
        final var store = new ImpressionStore(campus.socialTransactions());
        assertEquals(0, store.count(ACTOR, Surface.EVENT));
        store.saveImpression(ACTOR, Surface.EVENT, "deck:A", "item", LATER);
        store.saveImpression(ACTOR, Surface.EVENT, "deck", "A:item", LATER);
        store.saveImpression(ACTOR, Surface.EVENT, "deck:A", "item", FIRST);
        store.saveImpression(ACTOR, Surface.EVENT, "deck:A", "item", LATER);
        store.saveImpression(ACTOR, Surface.EVENT, "deck:A", "item", FIRST);
        store.saveImpression(ACTOR, Surface.BUDDY, "deck:A", "item", FIRST);
        store.saveImpression(PEER, Surface.COMMUNITY, "deck:A", "item", FIRST);
        assertTrue(store.firstShownAt(ACTOR, Surface.EVENT, "missing", "item").isEmpty());
        assertEquals(Optional.of(FIRST), store.firstShownAt(ACTOR, Surface.EVENT, "deck:A", "item"));
        assertEquals(Optional.of(LATER), store.firstShownAt(ACTOR, Surface.EVENT, "deck", "A:item"));
        assertEquals(2, store.count(ACTOR, Surface.EVENT));
        assertEquals(1, store.count(ACTOR, Surface.BUDDY));
        assertEquals(0, store.count(ACTOR, Surface.COMMUNITY));
        assertEquals(1, store.count(PEER, Surface.COMMUNITY));
        assertThrows(IllegalArgumentException.class,
                () -> store.saveImpression("missing", Surface.EVENT, "d", "c", FIRST));
        assertTrue(new BehaviorHistoryStore(campus.socialTransactions()).history(ACTOR, LATER).isEmpty());
    }

    @Test
    void concurrentAppInstancesKeepTheEarliestDisplayAcrossRestarts(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("metrics.db").toString();
        final var campus = new SqliteDataAccessBundle(file);
        createReaders(campus);
        final var first = new ImpressionStore(campus.socialTransactions());
        final var second = new ImpressionStore(new SqliteDataAccessBundle(file).socialTransactions());
        final var pool = Executors.newFixedThreadPool(2);
        try {
            final List<Callable<Void>> calls = List.of(
                    () -> saveImpression(first, LATER), () -> saveImpression(second, FIRST));
            for (var task : pool.invokeAll(calls)) {
                task.get();
            }
        }
        finally {
            pool.shutdownNow();
        }
        final var reopened = new ImpressionStore(new SqliteDataAccessBundle(file).socialTransactions());
        assertEquals(Optional.of(FIRST), reopened.firstShownAt(ACTOR, Surface.EVENT, "delivery", "candidate"));
        assertEquals(1, reopened.count(ACTOR, Surface.EVENT));
    }

    private static Void saveImpression(ImpressionStore store, Instant shownAt) {
        store.saveImpression(ACTOR, Surface.EVENT, "delivery", "candidate", shownAt);
        return null;
    }

    private static void createReaders(DataAccessBundle campus) {
        for (String id : List.of(ACTOR, PEER)) {
            assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "fixture")));
        }
    }
}
