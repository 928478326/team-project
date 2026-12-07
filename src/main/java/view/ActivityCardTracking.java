package view;

import java.util.function.Predicate;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;

/** Connects a delivered card feed and deliberately opened details to the measurement boundaries. */
public final class ActivityCardTracking {
    private final ActiveDwellController views;
    private final VisibleImpressionController impressions;
    private final Predicate<JComponent> foreground;
    private RecommendationExposure exposure;
    private RecommendationTracking detail;

    public ActivityCardTracking(ActiveDwellController views, VisibleImpressionController impressions) {
        this(views, impressions, RecommendationRegion::inForeground);
    }

    ActivityCardTracking(ActiveDwellController views, VisibleImpressionController impressions,
            Predicate<JComponent> foreground) {
        this.foreground = foreground;
        this.views = views;
        this.impressions = impressions;
    }

    void bind(ActivityFeed feed, JScrollPane scroll, JComponent details, SessionViewModel session) {
        exposure = new RecommendationExposure(feed, session, impressions, feed::visibleIds,
                () -> foreground.test(feed));
        detail = new RecommendationTracking(details, session, views, () -> foreground.test(details));
        scroll.getViewport().addChangeListener(event -> exposure.refresh());
    }

    void delivered(String actor, boolean refined) {
        if (!actor.isEmpty()) {
            if (!refined) {
                exposure.delivered(actor);
            }
            SwingUtilities.invokeLater(exposure::refresh);
        }
    }

    void clearDelivery() {
        exposure.clear();
    }

    void opened(String id, String community) {
        detail.openEvent(id, community);
    }

    void closeDetail() {
        detail.clear();
    }
}
