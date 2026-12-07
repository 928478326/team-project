package view;

import static interface_adapter.community.FeaturedRowFixture.pick;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Dimension;
import java.awt.Point;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

class ActivityCardExposureTest {
    @Test
    void scrollingActivityCardsOnlyCountsVisibleEventsOnce() throws Exception {
        SwingUtilities.invokeAndWait(this::scrollVisibleCards);
    }

    private void scrollVisibleCards() {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("a", "a", "a"));
        final List<String> records = new ArrayList<>();
        final var viewport = new JViewport();
        viewport.setSize(new Dimension(400, 100));
        final var feed = new ActivityFeed(row -> { });
        viewport.setView(feed);
        feed.display(List.of(pick("a", "first"), pick("a", "second"), row("third")));
        feed.setSize(400, feed.getPreferredSize().height);
        feed.doLayout();
        final var recorder = new VisibleImpressionController((actor, surface, batch, candidate) -> {
            return () -> records.add(candidate);
        }, Surface.EVENT);
        final var exposure = new RecommendationExposure(feed, session, recorder, feed::visibleIds, () -> true);
        exposure.delivered("a");
        assertEquals(List.of("first"), records);
        viewport.setViewPosition(new Point(0, feed.getComponent(1).getY()));
        exposure.refresh();
        viewport.setViewPosition(new Point(0, feed.getComponent(2).getY()));
        exposure.refresh();
        viewport.setViewPosition(new Point());
        exposure.refresh();
        assertEquals(List.of("first", "second"), records);
    }

    private static EventRow row(String id) {
        final var event = new Event(id, "study", "host", id, "", 2, Instant.EPOCH);
        return new EventRow(new EventItem(event, "Study", "Host", 0, false, true), "Friday");
    }

}
