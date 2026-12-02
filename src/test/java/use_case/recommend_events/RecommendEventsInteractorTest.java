package use_case.recommend_events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.RecommendEventsController;
import interface_adapter.community.RecommendEventsPresenter;

class RecommendEventsInteractorTest {
    private static final Instant NOW = Instant.parse("2026-12-01T16:00:00Z");
    private static final String VIEWER = "viewer";
    private static final String DESCRIPTION = "Bring your notes.";
    private final InMemoryCampusBuddyStore campus = new InMemoryCampusBuddyStore();
    private final CommunityEventsViewModel model = new CommunityEventsViewModel();

    @Test
    void selectsOnlyJoinableEventsAndDeliversPreferenceOrderToTheFeed() {
        add("early", "study", NOW.plusSeconds(1));
        add("later", "gaming", NOW.plusSeconds(2));
        add("started", "gaming", NOW);
        add("full", "gaming", NOW.plusSeconds(3));
        add("joined", "gaming", NOW.plusSeconds(4));
        campus.putParticipation(new Participation("other", "full", NOW));
        campus.putParticipation(new Participation(VIEWER, "joined", NOW));
        final var controller = controller(new PreferenceEventRanking(
                (actor, now) -> new ActivityPreferences(Set.of(), "", null, Map.of("gaming", 1)),
                (actor, eligible) -> {
                    return eligible.entrySet().stream()
                            .map(entry -> new RankedActivity(entry.getKey(), entry.getValue(), false, 0))
                            .collect(Collectors.toList());
                }));
        controller.execute(VIEWER);
        final var state = model.getState();
        assertEquals(List.of("later", "early"),
                state.getEvents().stream().map(EventRow::getEventId).collect(Collectors.toList()));
        assertEquals("recommended", state.getSelectedCommunityId());
        assertFalse(state.getCommunities().isEmpty());
        assertEquals("Unknown organizer", state.getEvents().get(0).getCreatorDisplayName());
        assertEquals(DESCRIPTION, state.getEvents().get(0).getDescription());
        assertEquals("Open event in Gaming with seats available.", state.getEvents().get(0).getExplanation());
        assertEquals(VIEWER, state.getEvents().get(0).getRecommendationOwner());
        controller.execute("");
        assertTrue(state.getEvents().isEmpty());
        assertTrue(state.getErrorMessage().contains("Sign in"));
        controller.execute(VIEWER);
        assertEquals("", state.getErrorMessage());
        controller((actor, time, candidates) -> {
            throw new IllegalStateException("Offline");
        }).execute(VIEWER);
        assertTrue(state.getEvents().isEmpty());
        assertTrue(state.getErrorMessage().contains("try again"));
    }

    private void add(String id, String community, Instant start) {
        campus.putEvent(new Event(id, community, "host", id, DESCRIPTION, 1, start));
    }

    private RecommendEventsController controller(EventRanking ranking) {
        return new RecommendEventsController(new RecommendEventsInteractor(new InMemoryEventDataAccess(campus),
                ranking, new RecommendEventsPresenter(model, ZoneOffset.UTC), Clock.fixed(NOW, ZoneOffset.UTC)));
    }
}
