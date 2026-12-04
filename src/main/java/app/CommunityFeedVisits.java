package app;

import java.beans.PropertyChangeListener;

import interface_adapter.SessionViewModel;
import view.CommunityEventsView;
import view.RecommendationTracking;

/** Starts community dwell only when the feed displays the community chosen by the current account. */
final class CommunityFeedVisits {
    private String actor;
    private String requested;

    CommunityFeedVisits(CommunityEventsView feed, SessionViewModel session, RecommendationTracking tracking) {
        feed.addPropertyChangeListener(CommunityEventsView.FILTER_SELECTED, event -> {
            tracking.clear();
            actor = session.getState().getUserId();
            requested = (String) event.getNewValue();
        });
        feed.addPropertyChangeListener(CommunityEventsView.COMMUNITY_SHOWN, event -> {
            if (event.getNewValue().equals(requested) && session.getState().getUserId().equals(actor)) {
                tracking.openCommunity(requested);
                requested = null;
            }
        });
        final PropertyChangeListener closed = event -> {
            requested = null;
            tracking.clear();
        };
        feed.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, closed);
        feed.addPropertyChangeListener(CommunityEventsView.FIND_COMMUNITIES, closed);
        session.addPropertyChangeListener(event -> {
            if (!session.getState().getUserId().equals(actor)) {
                requested = null;
            }
        });
    }
}
