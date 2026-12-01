package app;

import java.time.Clock;
import java.time.ZoneId;

import data_access.social.DiscoveryStore;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.community.RecommendEventsController;
import interface_adapter.community.RecommendEventsPresenter;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.recommend_events.PreferenceEventRanking;
import use_case.recommend_events.RecommendEventsInteractor;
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
        final var preferences = new DiscoveryStore(dataAccessBundle.socialTransactions());
        final var ranking = new PreferenceEventRanking(preferences::eventScorer);
        final var recommendations = new RecommendEventsInteractor(dataAccessBundle.recommendEventsDataAccess(), ranking,
                new RecommendEventsPresenter(model, zoneId), clock);
        view.setFeedController(new CommunityFeedController(new BrowseEventsController(browseInteractor),
                new RecommendEventsController(recommendations)));
    }
}
