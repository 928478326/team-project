package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import data_access.social.CommunityActivityEvidence;
import data_access.social.CommunityCatalogStore;
import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewModel;
import interface_adapter.community_directory.CommunityDirectoryController;
import interface_adapter.community_directory.CommunityDirectoryPresenter;
import interface_adapter.community_directory.CommunityDirectoryState;
import use_case.intent_ranking.IntentRatingGateway.Rating;
import use_case.intent_ranking.TwoStageRanking.Surface;
import use_case.recommend_communities.CommunitySuggestionsInteractor;

class CommunityIntentRankingTest {
    @Test
    void onlyUpcomingPublishedActivitiesSupportCommunityRatings() {
        final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u-henry", "henry", "Henry"));
        session.setRecommendationIntent("weekly walks");
        final var campus = new InMemoryDataAccessBundle(clock);
        final var model = new ViewModel<CommunityDirectoryState>("directory");
        final var proof = new CommunityActivityEvidence(() -> {
            return List.of(event("Weekly walks", 1), event("Old activity", -1), event("Cancelled", 2).cancel());
        }, clock);
        final var refinement = IntentTestSupport.refinement(session, (surface, intent, texts) -> {
            assertEquals(Surface.COMMUNITY, surface);
            assertEquals(1, texts.stream().filter(text -> !text.isEmpty()).count());
            final String title = texts.stream().filter(text -> !text.isEmpty()).findFirst().orElseThrow();
            assertTrue(title.contains("Weekly walks"));
            assertFalse(title.contains("Cancelled"));
            assertFalse(title.contains("Old activity"));
            return Map.of(texts.indexOf(title), new Rating(5, "Hosts weekly walks."));
        });
        final var catalog = new CommunityCatalogStore(campus.browseEventsDataAccess()::findAllCommunities,
                campus.socialTransactions());
        final var presenter = new CommunityDirectoryPresenter(model, refinement, proof);
        final var history = new RecommendationHistoryFeature(campus, clock);
        final var controller = new CommunityDirectoryController(new CommunitySuggestionsInteractor(catalog, clock),
                history::ranker, presenter);
        controller.refresh("u-henry");
        final var chill = model.getState().getRows().stream().filter(row -> "chill".equals(row.getId()))
                .findFirst().orElseThrow();
        assertTrue(chill.getReason().contains("Hosts weekly walks."));
    }

    private static Event event(String title, long seconds) {
        return new Event(title, "chill", "host", title, "Public description", 5, Instant.EPOCH.plusSeconds(seconds));
    }
}
