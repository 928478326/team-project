package use_case.browse_events.recommended;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryEventDataAccess;
import entity.Event;
import entity.Participation;
import use_case.browse_events.BrowseEventsOutputData.CommunityOption;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

class RecommendActivitiesInteractorTest {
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
            return eligible.keySet().stream().sorted(Comparator.comparing(EventItem::getEventId).reversed())
                    .map(row -> new RankedActivity(row, eligible.get(row), false)).collect(Collectors.toList());
        };
        final ActivityPreferencesGateway preferences = (actor, time) -> {
            assertEquals("student", actor);
            assertEquals(NOW, time);
            return new ActivityPreferences(Set.of("study"), "", null);
        };

        interactor(preferences, ranker).execute("student");

        assertNull(output.error);
        assertEquals("student", output.owner);
        assertEquals(List.of("b", "a"), output.activities.stream().map(row -> row.getEvent().getEventId())
                .collect(Collectors.toList()));
        assertFalse(output.activities.get(0).getMatch().matchesInterest());
        assertTrue(output.activities.get(1).getMatch().matchesInterest());
        assertTrue(output.communities.stream().anyMatch(option -> "gaming".equals(option.getCommunityId())));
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

    private RecommendActivitiesInteractor interactor(ActivityPreferencesGateway preferences, ActivityRanking ranking) {
        return new RecommendActivitiesInteractor(new InMemoryEventDataAccess(store), preferences, ranking,
                output, CLOCK);
    }

    private void add(String id, String community, Instant start) {
        store.putEvent(new Event(id, community, "organizer", id, "", 2, start));
    }

    private static final class RecordingPresenter implements RecommendActivitiesOutputBoundary {
        private String owner;
        private List<RankedActivity> activities;
        private List<CommunityOption> communities;
        private String error;

        @Override
        public void present(String actor, List<RankedActivity> events, List<CommunityOption> options) {
            owner = actor;
            activities = events;
            communities = options;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }
}
