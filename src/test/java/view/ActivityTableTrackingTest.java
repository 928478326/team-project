package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.JScrollPane;
import javax.swing.JTable;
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

class ActivityTableTrackingTest {
    @Test
    void deliberateMouseAndKeyboardSelectionsQualifyButReselectionAndBackgroundDoNot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final var test = new Gestures();
            test.mouseSelection();
            test.keyboardAndBackground();
            test.visibleRows();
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
        private final JTable table = new JTable(4, 1);
        private final JScrollPane scroll = new JScrollPane(table);

        private FeedViewport() {
            scroll.setSize(100, 100);
            scroll.doLayout();
            table.setSize(80, 4 * table.getRowHeight());
            scroll.getViewport().setExtentSize(new Dimension(80, table.getRowHeight()));
        }

        void verify(String actor, RecommendationHistoryFeature feature, ImpressionStore count) {
            final var session = new SessionViewModel();
            session.setState(SessionState.loggedIn(actor, actor, actor));
            final boolean[] foreground = {false};
            final var tracker = new ActivityTableTracking(new ActiveDwellController(feature.views()),
                    new VisibleImpressionController(feature.impressions(), Surface.EVENT), component -> foreground[0]);
            final List<EventRow> rows = List.of(row("a"), row("b"), row("c"), row("d"));
            tracker.attach(table, scroll, new JTextArea(), session, () -> rows);
            tracker.delivered(actor);
            assertEquals(0, count.count(actor, Surface.EVENT));
            foreground[0] = true;
            scroll.getViewport().setViewPosition(new Point(0, table.getRowHeight()));
            assertEquals(1, count.count(actor, Surface.EVENT));
            scroll.getViewport().setViewPosition(new Point(0, 0));
            scroll.getViewport().setViewPosition(new Point(0, table.getRowHeight()));
            assertEquals(2, count.count(actor, Surface.EVENT));
            tracker.delivered(actor);
            assertEquals(3, count.count(actor, Surface.EVENT));
            tracker.clear();
            scroll.getViewport().setViewPosition(new Point(0, 2 * table.getRowHeight()));
            assertEquals(3, count.count(actor, Surface.EVENT));
        }
    }

    private static final class Gestures {
        private final AtomicLong ticks = new AtomicLong();
        private final List<String> visits = new ArrayList<>();
        private final JTable table;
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
            new ActivityTableTracking(dwell, impressions, component -> foreground).install(view, model);
            view.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, event -> opened.add(event.getNewValue()));
            model.getState().setEvents(rows);
            model.firePropertyChanged();
            table = view.eventTable();
        }

        void mouseSelection() {
            table.setRowSelectionInterval(1, 1);
            tick(dwell, ticks);
            assertTrue(visits.isEmpty());
            assertTrue(opened.isEmpty());
            final var click = new MouseEvent(table, MouseEvent.MOUSE_RELEASED, 0, 0, 2, table.getRowHeight() + 1,
                    1, false, MouseEvent.BUTTON1);
            table.dispatchEvent(click);
            tick(dwell, ticks);
            assertEquals(List.of("viewer/b/study"), visits);
            assertEquals(List.of(rows.get(1)), opened);
        }

        void keyboardAndBackground() {
            foreground = false;
            table.setRowSelectionInterval(2, 2);
            final var key = new KeyEvent(table, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_DOWN, KeyEvent.CHAR_UNDEFINED);
            for (var listener : table.getKeyListeners()) {
                listener.keyReleased(key);
            }
            tick(dwell, ticks);
            assertEquals(1, visits.size());
            foreground = true;
            for (var listener : table.getKeyListeners()) {
                listener.keyReleased(key);
            }
            tick(dwell, ticks);
            assertEquals(List.of("viewer/b/study", "viewer/c/study"), visits);
            assertEquals(List.of(rows.get(1), rows.get(2), rows.get(2)), opened);
        }

        void visibleRows() {
            table.setSize(80, 3 * table.getRowHeight());
            final var visible = new Rectangle(0, table.getRowHeight() + 1, 80, table.getRowHeight());
            assertEquals(List.of("b", "c"), ActivityTableTracking.visibleIds(table, rows, visible));
            assertTrue(ActivityTableTracking.visibleIds(table, rows, new Rectangle()).isEmpty());
            assertTrue(ActivityTableTracking.visibleIds(table, rows, new Rectangle(0, 200, 80, 20)).isEmpty());
        }
    }

}
