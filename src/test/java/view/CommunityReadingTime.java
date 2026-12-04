package view;

import java.util.concurrent.TimeUnit;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;
import use_case.recommendation_history.QualifiedViewInputBoundary;

/** Drives genuine Swing selection callbacks with deterministic foreground and elapsed time. */
public final class CommunityReadingTime {
    private final RecommendationTracking tracking;
    private long nanos;
    private boolean foreground = true;

    public CommunityReadingTime(CommunityEventsView feed, SessionViewModel session, QualifiedViewInputBoundary views) {
        tracking = new RecommendationTracking(feed, session, new ActiveDwellController(views, () -> nanos),
                () -> foreground && feed.isVisible());
    }

    public RecommendationTracking getTracking() {
        return tracking;
    }

    public void setForeground(boolean focused) {
        foreground = focused;
        tracking.heartbeat();
    }

    /**
     * Runs a ten-second reading interval on the same heartbeat used by the visible window.
     */
    public void read() {
        for (int i = 0; i < 10; i++) {
            nanos += TimeUnit.SECONDS.toNanos(1);
            tracking.heartbeat();
        }
    }
}
