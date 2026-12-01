package app;

import java.time.Clock;
import java.time.ZoneId;

import data_access.social.ActivityPreferencesStore;
import interface_adapter.community.ActivityRankingAdapter;
import interface_adapter.community.ActivityRecommendationsPresenter;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.browse_events.recommended.RecommendActivitiesInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import view.ActivityTableTracking;
import view.CommunityEventsView;

/** Composes event browsing, personalized ordering and Swing visibility measurements. */
final class ActivityFeedFeature {
    private ActivityFeedFeature() {
    }

    static void install(CommunityEventsView view, CommunityEventsViewModel model, DataAccessBundle dataAccessBundle,
            Clock clock, ZoneId zoneId) {
        final var browsePresenter = new BrowseEventsPresenter(model, zoneId);
        final var history = new RecommendationHistoryFeature(dataAccessBundle, clock);
        view.enableActivityTracking(new ActivityTableTracking(new ActiveDwellController(history.views()),
                new VisibleImpressionController(history.impressions(), Surface.EVENT)));
        final var catalog = dataAccessBundle.browseEventsDataAccess();
        final var browse = new BrowseEventsInteractor(catalog, browsePresenter, clock);
        final var recommendations = new RecommendActivitiesInteractor(catalog,
                new ActivityPreferencesStore(dataAccessBundle.socialTransactions()),
                new ActivityRankingAdapter(history::ranker),
                new ActivityRecommendationsPresenter(browsePresenter), clock);
        view.setBrowseEventsController(new BrowseEventsController(browse, recommendations));
    }
}
