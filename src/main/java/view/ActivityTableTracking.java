package view;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;

/** Binds event details and visible rows to the shared account-scoped measurement controllers. */
public final class ActivityTableTracking {
    private final ActiveDwellController dwell;
    private final VisibleImpressionController impressions;
    private final Predicate<JComponent> inForeground;
    private RecommendationExposure exposure;
    private RecommendationTracking detail;

    public ActivityTableTracking(ActiveDwellController dwell, VisibleImpressionController impressions) {
        this(dwell, impressions, RecommendationRegion::inForeground);
    }

    ActivityTableTracking(ActiveDwellController dwell, VisibleImpressionController impressions,
            Predicate<JComponent> inForeground) {
        this.inForeground = inForeground;
        this.dwell = dwell;
        this.impressions = impressions;
    }

    void attach(JTable table, JScrollPane scroll, JTextArea details, SessionViewModel session,
            Supplier<List<EventRow>> rows, Runnable opened) {
        detail = new RecommendationTracking(details, session, dwell, () -> inForeground.test(details));
        final var gestures = new ActivityTableGestures(table, rows, detail, opened);
        exposure = new RecommendationExposure(table, session, impressions,
                () -> gestures.idsIn(table.getVisibleRect()), () -> inForeground.test(table));
        scroll.getViewport().addChangeListener(event -> exposure.refresh());
    }

    void delivered(String owner) {
        if (!owner.isEmpty()) {
            exposure.delivered(owner);
        }
    }

    void clear() {
        exposure.clear();
        detail.clear();
    }
}
