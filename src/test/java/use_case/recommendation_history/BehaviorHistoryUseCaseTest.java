package use_case.recommendation_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;

class BehaviorHistoryUseCaseTest {
    private static final Instant NOW = Instant.parse("2026-12-01T14:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final String ACTOR = "gracie";
    private final HistoryStub store = new HistoryStub();
    private final List<RankedCandidate> deck = new ArrayList<>();
    private final RankCandidatesInputBoundary ranker = new RankCandidatesInteractor(store, CLOCK, deck::addAll);
    private final QualifiedViewInputBoundary views = new RecordViewInteractor(store, CLOCK);

    @Test
    void oneSnapshotRanksOnlySuppliedCandidatesAndUsesIdsToBreakColdStartTies() {
        final CandidateInput movie = new CandidateInput(Set.of("movies"), 1, 0, 1, 1, false);
        final CandidateInput study = new CandidateInput(Set.of("study"), 1, 0, 1, 1, false);
        final Map<String, CandidateInput> candidates = Map.of("alex", movie, "zoe", study);
        ranker.execute(ACTOR, candidates);
        assertEquals("alex", deck.get(0).getId());
        assertEquals(60.0, deck.get(0).getPoints());
        assertFalse(deck.get(0).matchesActivityHistory());
        deck.clear();
        store.recordView(ACTOR, new ActivityEvidence(Kind.JOIN, "review", "study", NOW));
        ranker.execute(ACTOR, candidates);
        assertEquals("zoe", deck.get(0).getId());
        assertTrue(deck.get(0).getPoints() > deck.get(1).getPoints());
        assertTrue(deck.get(0).matchesActivityHistory());
        assertFalse(deck.get(1).matchesActivityHistory());
        assertEquals(2, store.reads);
        deck.clear();
        ranker.execute("other", candidates);
        assertEquals("alex", deck.get(0).getId());
        deck.clear();
        ranker.execute(ACTOR, Map.of());
        assertTrue(deck.isEmpty());
    }

    @Test
    void recordsOnlyTheTwoViewTypesAtTheUseCaseClock() {
        views.communityVisit(ACTOR, "study").run();
        views.eventVisit(ACTOR, "review", "study").run();
        final var result = store.history(ACTOR, NOW);
        assertEquals(Kind.COMMUNITY_VIEW, result.get(0).getKind());
        assertEquals("study", result.get(0).getSubjectId());
        assertEquals(Kind.EVENT_VIEW, result.get(1).getKind());
        assertEquals("review", result.get(1).getSubjectId());
        assertEquals(NOW, result.get(1).getOccurredAt());
        assertThrows(IllegalArgumentException.class, () -> views.communityVisit(" ", "study"));
        assertThrows(IllegalArgumentException.class, () -> ranker.execute(null, Map.of()));
    }

    private static final class HistoryStub implements BehaviorHistoryGateway, QualifiedViewGateway {
        private final Map<String, List<ActivityEvidence>> byActor = new HashMap<>();
        private int reads;

        @Override
        public List<ActivityEvidence> history(String actor, Instant asOf) {
            assertEquals(NOW, asOf);
            reads++;
            return byActor.getOrDefault(actor, List.of());
        }

        @Override
        public void recordView(String actor, ActivityEvidence view) {
            byActor.computeIfAbsent(actor, ignored -> new ArrayList<>()).add(view);
        }
    }
}
