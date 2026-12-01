package use_case.recommend_events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryEventDataAccess;
import entity.Event;
import entity.Participation;

class PersonalActivityRankingTest {
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private final InMemoryCampusBuddyStore store = new InMemoryCampusBuddyStore();
    private final RecordingPresenter output = new RecordingPresenter();

    @Test
    void ranksOnlyJoinableListedEventsAndDeliversTheInjectedOrder() {
        add("a", "study", NOW.plusSeconds(1));
        add("b", "gaming", NOW.plusSeconds(2));
        add("started", "study", NOW);
        add("missing", "unlisted", NOW.plusSeconds(1));
        add("full", "gaming", NOW.plusSeconds(1));
        add("joined", "study", NOW.plusSeconds(1));
        store.putParticipation(new Participation("someone", "full", NOW));
        store.putParticipation(new Participation("other", "full", NOW));
        store.putParticipation(new Participation("student", "joined", NOW));
        final ActivityRanking ranker = (actor, eligible) -> {
            assertEquals("student", actor);
            return eligible.keySet().stream().map(row -> {
                final double points = Map.of("a", 0, "b", 1).get(row.getEventId());
                return new RankedActivity(row, eligible.get(row), false, points);
            }).collect(Collectors.toList());
        };
        final ActivityPreferencesGateway preferences = (actor, time) -> {
            assertEquals("student", actor);
            assertEquals(NOW, time);
            return new ActivityPreferences(Set.of("study"), "", null, Map.of());
        };

        interactor(preferences, ranker).execute("student");

        assertNull(output.error);
        assertEquals("student", output.owner);
        assertEquals(List.of("b", "a"), output.activities.stream().map(row -> row.getEvent().getEventId())
                .collect(Collectors.toList()));
        assertFalse(output.activities.get(0).getMatch().matchesInterest());
        assertTrue(output.activities.get(1).getMatch().matchesInterest());
        assertTrue(output.communities.containsKey("gaming"));
    }

    @Test
    void anonymousRequestDoesNotReadPreferencesOrInvokeRanking() {
        interactor((actor, time) -> fail("Anonymous preference read"),
                (actor, rows) -> fail("Anonymous ranking")).execute("  ");

        assertEquals("Sign in to see recommended activities.", output.error);
        assertNull(output.activities);
    }

    @Test
    void preferenceFailureDoesNotDeliverUnpersonalizedRows() {
        interactor((actor, time) -> {
            throw new IllegalStateException("Unavailable preference store");
        }, (actor, rows) -> fail("Ranking without preferences")).execute("student");

        assertEquals("Could not load recommended activities. Please try again.", output.error);
        assertNull(output.activities);
    }

    private RecommendEventsInteractor interactor(ActivityPreferencesGateway preferences, ActivityRanking ranking) {
        return new RecommendEventsInteractor(new InMemoryEventDataAccess(store),
                new PreferenceEventRanking(preferences, ranking), output, CLOCK);
    }

    private void add(String id, String community, Instant start) {
        store.putEvent(new Event(id, community, "organizer", id, "", 2, start));
    }

    private static final class RecordingPresenter implements RecommendEventsOutputBoundary {
        private String owner;
        private List<RankedActivity> activities;
        private Map<String, String> communities;
        private String error;

        @Override
        public void present(RecommendEventsOutputData data) {
            owner = data.getActor();
            activities = data.getEvents();
            communities = data.getCommunities();
        }

        @Override
        public void fail(String message) {
            error = message;
        }
    }
}
