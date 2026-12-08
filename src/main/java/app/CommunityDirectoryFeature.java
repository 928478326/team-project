package app;

import java.awt.CardLayout;
import java.time.Clock;

import javax.swing.JPanel;

import data_access.social.CommunityActivityEvidence;
import data_access.social.CommunityCatalogStore;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewModel;
import interface_adapter.community_directory.CommunityDirectoryController;
import interface_adapter.community_directory.CommunityDirectoryPresenter;
import interface_adapter.community_directory.CommunityDirectoryState;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.recommend_communities.CommunitySuggestionsInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import view.CommunityDirectoryView;
import view.CommunityEventsView;
import view.RecommendationTracking;

/** Adds a ranked directory to the Community tab and routes each choice to the existing feed. */
final class CommunityDirectoryFeature {
    private static final String DIRECTORY = "community_directory";
    private final ViewModel<CommunityDirectoryState> results = new ViewModel<>(DIRECTORY);
    private final CardLayout layout = new CardLayout();
    private final JPanel panel = new JPanel(layout);
    private final CommunityEventsView feed;
    private final CommunityDirectoryView directory;
    private final SessionViewModel session;

    CommunityDirectoryFeature(CommunityEventsView feed, SessionViewModel session) {
        this.feed = feed;
        this.session = session;
        directory = new CommunityDirectoryView(results, session, id -> {
            layout.show(panel, feed.getViewName());
            feed.browseCommunity(id);
        }, () -> {
            layout.show(panel, feed.getViewName());
            feed.refreshData();
        });
        panel.add(feed, feed.getViewName());
        panel.add(directory, DIRECTORY);
        feed.enableDirectory();
        feed.addPropertyChangeListener(CommunityEventsView.FIND_COMMUNITIES, event -> {
            layout.show(panel, DIRECTORY);
            directory.refreshData();
        });
    }

    JPanel panel() {
        return panel;
    }

    void openEvent(String id) {
        layout.show(panel, feed.getViewName());
        feed.selectEvent(id);
    }

    void prepareForYou() {
        layout.show(panel, feed.getViewName());
        feed.prepareDirectory(true);
    }

    void refresh() {
        if (directory.isVisible()) {
            directory.refreshData();
        }
        else {
            feed.refreshData();
        }
    }

    void wire(DataAccessBundle campus, Clock clock) {
        final var history = new RecommendationHistoryFeature(campus, clock);
        final var catalog = new CommunityCatalogStore(campus.browseEventsDataAccess()::findAllCommunities,
                campus.socialTransactions());
        final var events = campus.browseEventsDataAccess();
        final var evidence = new CommunityActivityEvidence(() -> events.findEventsByCommunity("ALL"), clock);
        final var presenter = new CommunityDirectoryPresenter(results, IntentRankingFeature.create(session), evidence);
        directory.setController(new CommunityDirectoryController(new CommunitySuggestionsInteractor(catalog, clock),
                history::ranker, presenter));
        directory.enableImpressions(new VisibleImpressionController(history.impressions(), Surface.COMMUNITY));
        new CommunityFeedVisits(feed, session,
                new RecommendationTracking(feed, session, new ActiveDwellController(history.views())));
    }
}
