package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.find;

import java.awt.Dimension;
import java.awt.Point;
import java.nio.file.Path;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.IntentTestSupport;
import app.RecommendationHistoryFeature;
import app.SqliteDataAccessBundle;
import data_access.social.CommunityCatalogStore;
import data_access.social.ImpressionStore;
import entity.CommonUserFactory;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewModel;
import interface_adapter.community_directory.CommunityDirectoryController;
import interface_adapter.community_directory.CommunityDirectoryPresenter;
import interface_adapter.community_directory.CommunityDirectoryState;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.recommend_communities.CommunitySuggestionsInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

/** Uses a real JTable viewport and SQLite, with foreground supplied independently of the test runner's window. */
class CommunityDirectoryExposureTest {
    private static final String ACTOR = "maple";
    private static final int ROW_HEIGHT = 80;
    private static final int WIDTH = 640;
    private static final int HEIGHT = 200;

    @Test
    void scrollingShowsNewCardsAndRepeatedViewportUpdatesKeepTheSameDelivery(@TempDir Path folder) throws Exception {
        final var campus = new SqliteDataAccessBundle(folder.resolve("exposures.db").toString());
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(ACTOR, ACTOR, "hash")));
        SwingUtilities.invokeAndWait(() -> scrollThroughResults(campus));
    }

    private static void scrollThroughResults(SqliteDataAccessBundle campus) {
        final var foreground = new AtomicBoolean();
        final var page = createPage(campus, foreground);
        page.setSize(WIDTH, HEIGHT);
        page.doLayout();
        final var scroll = find(page, JScrollPane.class, item -> true);
        final var table = find(page, JTable.class, item -> true);
        table.setRowHeight(ROW_HEIGHT);
        page.refreshData();
        scroll.doLayout();
        final Dimension extent = scroll.getViewport().getExtentSize();
        table.setSize(extent.width, table.getRowCount() * ROW_HEIGHT);
        final var impressions = new ImpressionStore(campus.socialTransactions());
        assertEquals(0, impressions.count(ACTOR, Surface.COMMUNITY));
        foreground.set(true);
        scroll.getViewport().setViewPosition(new Point(0, 1));
        final long before = impressions.count(ACTOR, Surface.COMMUNITY);
        assertTrue(before > 0 && before < table.getRowCount());
        scroll.getViewport().setViewPosition(new Point(0, table.getHeight() - extent.height));
        final long after = impressions.count(ACTOR, Surface.COMMUNITY);
        assertTrue(after > before);
        scroll.getViewport().setViewPosition(new Point(0, 0));
        assertEquals(after, impressions.count(ACTOR, Surface.COMMUNITY));
    }

    private static CommunityDirectoryView createPage(SqliteDataAccessBundle campus, AtomicBoolean foreground) {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn(ACTOR, ACTOR, ACTOR));
        final var results = new ViewModel<CommunityDirectoryState>("directory");
        final var page = new CommunityDirectoryView(results, session, id -> { }, () -> { });
        final Clock clock = Clock.systemUTC();
        final var history = new RecommendationHistoryFeature(campus, clock);
        final var catalog = new CommunityCatalogStore(campus.browseEventsDataAccess()::findAllCommunities,
                campus.socialTransactions());
        final var refinement = IntentTestSupport.refinement(session, (surface, intent, texts) -> java.util.Map.of());
        page.setController(new CommunityDirectoryController(new CommunitySuggestionsInteractor(catalog, clock),
                history::ranker, new CommunityDirectoryPresenter(results, refinement, java.util.Map::of)));
        page.enableImpressions(new VisibleImpressionController(history.impressions(), Surface.COMMUNITY),
                foreground::get);
        return page;
    }
}
