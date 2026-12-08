package use_case.recommend_events;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Event;
import entity.EventListing;

/** Ranked events and community labels from the same feed request. */
public final class RecommendEventsOutputData {
    private final String actor;
    private final List<RankedActivity> events;
    private final Map<String, String> communities;

    public RecommendEventsOutputData(String actor, List<RankedActivity> events, Map<String, String> communities) {
        this.actor = actor;
        this.events = List.copyOf(events);
        this.communities = Collections.unmodifiableMap(new LinkedHashMap<>(communities));
    }

    public String getActor() {
        return actor;
    }

    public List<RankedActivity> getEvents() {
        return events;
    }

    public Map<String, String> getCommunities() {
        return communities;
    }

    /** An activity the requesting student can still join. */
    public static final class EventItem extends EventListing {
        private final Event snapshot;

        public EventItem(Event event, String communityName, String creatorDisplayName, int joinedCount) {
            super(event, communityName, creatorDisplayName, joinedCount, false, true);
            snapshot = event;
        }

        /**
         * Checks the published details used for ranking against the latest catalog entry.
         * @param current current event for this ID, or null if removed
         * @param now time of the catalog check
         * @return whether the original details still describe an open event
         */
        public boolean matchesOpenEvent(Event current, Instant now) {
            return current != null && current.isOpenAt(now) && snapshot.hasSameDetailsAs(current);
        }
    }
}
