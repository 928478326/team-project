package view;

import static interface_adapter.community.FeaturedRowFixture.pick;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.Point;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.RecommendationHistoryFeature;
import app.SqliteDataAccessBundle;
import data_access.social.ImpressionStore;
import entity.CommonUserFactory;
import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import use_case.recommendation_history.QualifiedViewInputBoundary;

class ActivityCardTrackingTest {
    @Test
    void deliberateMouseAndKeyboardSelectionsQualifyButReselectionAndBackgroundDoNot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final var test = new Gestures();
            test.mouseSelection();
            test.keyboardAndBackground();
        });
    }

    @Test
    void foregroundViewportScrollSavesOnlyShownRowsOncePerDelivery(@TempDir Path directory) throws Exception {
        final String db = directory.resolve("impressions.db").toString();
        final var campus = new SqliteDataAccessBundle(db);
        final String actor = "viewer";
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(actor, actor, "hash")));
        final var feature = new RecommendationHistoryFeature(campus, Clock.systemUTC());
        final var count = new ImpressionStore(campus.socialTransactions());
        SwingUtilities.invokeAndWait(() -> new FeedViewport().verify(actor, feature, count));
        final var reopened = new SqliteDataAccessBundle(db);
        assertEquals(3, new ImpressionStore(reopened.socialTransactions()).count(actor, Surface.EVENT));
    }

    private static void tick(ActiveDwellController tracking, AtomicLong ticks) {
        for (int i = 0; i < 10; i++) {
            ticks.addAndGet(TimeUnit.SECONDS.toNanos(1));
            tracking.heartbeat();
        }
    }

    private static EventRow row(String id) {
        final var event = new Event(id, "study", "host", id, "", 3, Instant.EPOCH);
        return new EventRow(new EventItem(event, "Study", "Host", 0, false, true), "Tomorrow");
    }

    private static final class FeedViewport {
        private final ActivityFeed table = new ActivityFeed(row -> { });
        private final JScrollPane scroll = new JScrollPane(table);

        private FeedViewport() {
            scroll.setSize(100, 100);
            scroll.doLayout();
            table.display(List.of(pick("viewer", "a"), pick("viewer", "b"), row("c"), row("d")));
            table.setSize(400, table.getPreferredSize().height);
            table.doLayout();
            scroll.getViewport().setExtentSize(new Dimension(400, 50));
        }

        void verify(String actor, RecommendationHistoryFeature feature, ImpressionStore count) {
            final var session = new SessionViewModel();
            session.setState(SessionState.loggedIn(actor, actor, actor));
            final boolean[] foreground = {false};
            final var tracker = new ActivityCardTracking(new ActiveDwellController(feature.views()),
                    new VisibleImpressionController(feature.impressions(), Surface.EVENT), component -> foreground[0]);
            tracker.bind(table, scroll, new JTextArea(), session);
            tracker.delivered(actor, false);
            assertEquals(0, count.count(actor, Surface.EVENT));
            foreground[0] = true;
            scroll.getViewport().setViewPosition(new Point(0, table.getComponent(1).getY()));
            assertEquals(1, count.count(actor, Surface.EVENT));
            tracker.delivered(actor, true);
            scroll.getViewport().setViewPosition(new Point(0, 0));
            scroll.getViewport().setViewPosition(new Point(0, table.getComponent(1).getY()));
            assertEquals(2, count.count(actor, Surface.EVENT));
            tracker.delivered(actor, false);
            assertEquals(3, count.count(actor, Surface.EVENT));
            tracker.clearDelivery();
            scroll.getViewport().setViewPosition(new Point(0, table.getComponent(2).getY()));
            assertEquals(3, count.count(actor, Surface.EVENT));
        }
    }

    private static final class Gestures {
        private final AtomicLong ticks = new AtomicLong();
        private final List<String> visits = new ArrayList<>();
        private final ActivityFeed table;
        private final List<Object> opened = new ArrayList<>();
        private final List<EventRow> rows = List.of(row("a"), row("b"), row("c"));
        private boolean foreground = true;
        private final ActiveDwellController dwell;

        private Gestures() {
            final var session = new SessionViewModel();
            session.setState(SessionState.loggedIn("viewer", "viewer", "Viewer"));
            dwell = new ActiveDwellController(new QualifiedViewInputBoundary() {
                @Override
                public Runnable eventVisit(String actor, String eventId, String communityId) {
                    return () -> visits.add(actor + "/" + eventId + "/" + communityId);
                }

                @Override
                public Runnable communityVisit(String actor, String communityId) {
                    throw new AssertionError();
                }
            }, ticks::get);
            final var model = new CommunityEventsViewModel();
            final var view = new CommunityEventsView(model, session);
            final var impressions = new VisibleImpressionController((actor, surface, delivery, id) -> {
                throw new AssertionError("Ordinary browse rows cannot generate impressions");
            }, Surface.EVENT);
            view.enableTracking(new ActivityCardTracking(dwell, impressions, component -> foreground));
            view.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, event -> opened.add(event.getNewValue()));
            model.getState().setEvents(rows);
            model.firePropertyChanged();
            table = SwingTestSupport.find(view, ActivityFeed.class, item -> true);
        }

        void mouseSelection() {
            table.getComponent(1).requestFocusInWindow();
            tick(dwell, ticks);
            assertTrue(visits.isEmpty());
            assertTrue(opened.isEmpty());
            ((JButton) table.getComponent(1)).doClick();
            tick(dwell, ticks);
            assertEquals(List.of("viewer/b/study"), visits);
            assertEquals(List.of(rows.get(1)), opened);
        }

        void keyboardAndBackground() {
            foreground = false;
            final var card = (JButton) table.getComponent(2);
            card.doClick();
            tick(dwell, ticks);
            assertEquals(1, visits.size());
            foreground = true;
            card.doClick();
            tick(dwell, ticks);
            assertEquals(List.of("viewer/b/study", "viewer/c/study"), visits);
            assertEquals(List.of(rows.get(1), rows.get(2), rows.get(2)), opened);
        }

    }
}
