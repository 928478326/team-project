package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.CommonUserFactory;
import entity.Event;
import interface_adapter.recommendation_history.ActiveDwellController;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import use_case.recommendation_history.RankedCandidate;

/** Drives the shared input and output boundaries across separate SQLite launches. */
class RecommendationHistoryFeatureTest {
    private static final String ACTOR = "student";
    private static final String STUDY = "study";
    private static final String GAMES = "gaming";
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void qualifiedVisitSurvivesRestartAndRegistrationThenOutweighsBrowsing(@TempDir Path folder) {
        final String file = folder.resolve("behavior.db").toString();
        final var campus = new SqliteDataAccessBundle(file);
        final var accounts = new CommonUserFactory();
        for (String student : List.of(ACTOR, "observer")) {
            assertTrue(campus.signupDataAccess().saveUser(accounts.create(student, student, "hash")));
        }
        campus.createEventDataAccess().saveEvent(new Event("review", STUDY, ACTOR, "Exam review", "", 3,
                NOW.plusSeconds(3600)));
        final var feature = new RecommendationHistoryFeature(campus, CLOCK);
        feature.impressions().recordShown(ACTOR, Surface.COMMUNITY, "first", STUDY);
        assertEquals(10, best(feature, ACTOR).getPoints());
        final AtomicLong ticks = new AtomicLong();
        final var tracker = new ActiveDwellController(feature.views(), ticks::get);
        tracker.setActor(ACTOR);
        tracker.setForeground(true);
        tracker.openCommunity(GAMES);
        for (int seconds = 0; seconds < 10; seconds++) {
            ticks.addAndGet(TimeUnit.SECONDS.toNanos(1));
            tracker.heartbeat();
        }
        final var reopened = new SqliteDataAccessBundle(file);
        final var next = new RecommendationHistoryFeature(reopened, CLOCK);
        assertEquals(10.25, best(next, ACTOR).getPoints());
        assertEquals(GAMES, best(next, ACTOR).getId());
        assertEquals(10, best(next, "observer").getPoints());
        reopened.joinEventDataAccess().joinAtomically(ACTOR, "review", NOW);
        assertEquals(STUDY, best(next, ACTOR).getId());
        assertEquals(17.5, best(next, ACTOR).getPoints());
    }

    private static RankedCandidate best(RecommendationHistoryFeature feature, String actor) {
        final List<RankedCandidate> result = new ArrayList<>();
        feature.ranker(result::addAll).execute(actor, Map.of(
                GAMES, new CandidateInput(Set.of(GAMES), 0, 0, 0, 0, false),
                STUDY, new CandidateInput(Set.of(STUDY), 0, 0, 0, 0, false)));
        return result.get(0);
    }
}
