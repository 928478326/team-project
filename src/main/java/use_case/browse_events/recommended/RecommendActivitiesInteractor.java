package use_case.browse_events.recommended;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.browse_events.EventCatalog;
import use_case.browse_events.EventCatalogGateway;
import use_case.browse_events.recommended.ActivityPreferences.Match;

/** Selects events a student can join and requests their personalized order. */
public final class RecommendActivitiesInteractor implements RecommendActivitiesInputBoundary {
    private final EventCatalogGateway events;
    private final ActivityPreferencesGateway preferences;
    private final ActivityRanking ranking;
    private final RecommendActivitiesOutputBoundary presenter;
    private final Clock clock;

    public RecommendActivitiesInteractor(EventCatalogGateway events, ActivityPreferencesGateway preferences,
            ActivityRanking ranking, RecommendActivitiesOutputBoundary presenter, Clock clock) {
        this.events = events;
        this.preferences = preferences;
        this.ranking = ranking;
        this.presenter = presenter;
        this.clock = clock;
    }

    @Override
    public void execute(String actor) {
        if (actor == null || actor.isBlank()) {
            presenter.prepareFailView("Sign in to see recommended activities.");
        }
        else {
            loadRecommendations(actor);
        }
    }

    private void loadRecommendations(String actor) {
        try {
            final Instant now = clock.instant();
            final EventCatalog catalog = new EventCatalog(events, actor, EventCatalogGateway.ALL_COMMUNITIES, now);
            final ActivityPreferences profile = preferences.read(actor, now);
            final Map<EventItem, Match> eligible = new HashMap<>();
            for (EventItem item : catalog.getEvents()) {
                if (catalog.containsCommunity(item.getCommunityId()) && item.isOpenForJoin()
                        && !item.isJoinedByCurrentUser() && item.getJoinedCount() < item.getCapacity()) {
                    eligible.put(item, profile.match(item.getCommunityId(), item.getStartsAt()));
                }
            }
            presenter.present(actor, ranking.rank(actor, eligible), catalog.getCommunities());
        }
        catch (IllegalStateException ex) {
            presenter.prepareFailView("Could not load recommended activities. Please try again.");
        }
    }
}
