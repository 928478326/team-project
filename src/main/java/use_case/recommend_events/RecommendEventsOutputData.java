package use_case.recommend_events;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Event;
import entity.EventListing;

/** Ranked events and community labels from the same feed request. */
public final class RecommendEventsOutputData {
    private final List<EventItem> events;
    private final Map<String, String> communities;

    public RecommendEventsOutputData(List<EventItem> events, Map<String, String> communities) {
        this.events = List.copyOf(events);
        this.communities = Collections.unmodifiableMap(new LinkedHashMap<>(communities));
    }

    public List<EventItem> getEvents() {
        return events;
    }

    public Map<String, String> getCommunities() {
        return communities;
    }

    /** An activity the requesting student can still join. */
    public static final class EventItem extends EventListing {
        public EventItem(Event event, String communityName, String creatorDisplayName, int joinedCount) {
            super(event, communityName, creatorDisplayName, joinedCount, false, true);
        }
    }
}
