package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.function.Predicate;

import data_access.social.ActivityPreferencesStore;
import interface_adapter.SessionViewModel;
import interface_adapter.community.ActivityRankingAdapter;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.community.RecommendEventsController;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.recommend_events.PreferenceEventRanking;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import view.ActivityCardTracking;
import view.CommunityEventsView;

/** Wires ordinary browsing and personalized recommendations to the Community screen. */
final class ActivityFeedFeature {
    private ActivityFeedFeature() {
    }

    static void install(CommunityEventsView view, CommunityEventsViewModel model, DataAccessBundle dataAccessBundle,
            Clock clock, ZoneId zoneId, SessionViewModel session) {
        final var browsePresenter = new BrowseEventsPresenter(model, zoneId);
        final var browseInteractor = new BrowseEventsInteractor(
                dataAccessBundle.browseEventsDataAccess(), browsePresenter, clock);
        final var history = new RecommendationHistoryFeature(dataAccessBundle, clock);
        view.enableTracking(new ActivityCardTracking(new ActiveDwellController(history.views()),
                new VisibleImpressionController(history.impressions(), Surface.EVENT)));
        final var recommendations = personalized(dataAccessBundle, clock, zoneId, model,
                view::isPersonalizedFeed, session);
        view.setFeedController(new CommunityFeedController(new BrowseEventsController(browseInteractor),
                new RecommendEventsController(recommendations)));
    }

    static PersonalizedActivityFeed personalized(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId,
            CommunityEventsViewModel model, Predicate<String> current, SessionViewModel session) {
        final var history = new RecommendationHistoryFeature(dataAccessBundle, clock);
        final var preferences = new ActivityPreferencesStore(dataAccessBundle.socialTransactions());
        final var ranking = new PreferenceEventRanking(preferences, new ActivityRankingAdapter(history::ranker));
        return new PersonalizedActivityFeed(dataAccessBundle, ranking, clock, zoneId, model, current,
                IntentRankingFeature.create(session));
    }
}
