package app;

import java.time.Clock;
import java.time.ZoneId;

import data_access.social.ActivityPreferencesStore;
import interface_adapter.community.ActivityRankingAdapter;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.community.RecommendEventsController;
import interface_adapter.community.RecommendEventsPresenter;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.recommend_events.PreferenceEventRanking;
import use_case.recommend_events.RecommendEventsInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import view.ActivityTableTracking;
import view.CommunityEventsView;

/** Wires ordinary browsing and personalized recommendations to the Community screen. */
final class ActivityFeedFeature {
    private ActivityFeedFeature() {
    }

    static void install(CommunityEventsView view, CommunityEventsViewModel model, DataAccessBundle dataAccessBundle,
            Clock clock, ZoneId zoneId) {
        final var browsePresenter = new BrowseEventsPresenter(model, zoneId);
        final var browseInteractor = new BrowseEventsInteractor(
                dataAccessBundle.browseEventsDataAccess(), browsePresenter, clock);
        final var history = new RecommendationHistoryFeature(dataAccessBundle, clock);
        final var tracking = new ActivityTableTracking(new ActiveDwellController(history.views()),
                new VisibleImpressionController(history.impressions(), Surface.EVENT));
        tracking.install(view, model);
        final var preferences = new ActivityPreferencesStore(dataAccessBundle.socialTransactions());
        final var ranking = new PreferenceEventRanking(preferences, new ActivityRankingAdapter(history::ranker));
        final var recommendations = new RecommendEventsInteractor(dataAccessBundle.recommendEventsDataAccess(), ranking,
                new RecommendEventsPresenter(model, zoneId), clock);
        view.setFeedController(new CommunityFeedController(new BrowseEventsController(browseInteractor),
                new RecommendEventsController(recommendations)));
    }
}
