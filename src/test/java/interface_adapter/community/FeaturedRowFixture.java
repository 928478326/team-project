package interface_adapter.community;

import java.time.Instant;

import entity.Event;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Personal card supplied to the viewport and its impression tracker. */
public final class FeaturedRowFixture {
    private FeaturedRowFixture() {
    }

    /**
     * Creates a recommendation delivered to one viewer.
     * @param actor recipient
     * @param id activity ID
     * @return featured row
     */
    public static EventRow pick(String actor, String id) {
        final var event = new Event(id, "study", "host", id, "", 2, Instant.EPOCH);
        return new EventRow(new EventItem(event, "Study", "Host", 0), "Friday", actor, "Study");
    }
}
