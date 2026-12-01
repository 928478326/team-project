package use_case.recommend_events;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Event;
import entity.EventListing;

/** Ranked events and community labels from the same feed request. */
public final class RecommendEventsOutputData {
    private final String owner;
    private final List<EventItem> events;
    private final Map<String, String> communities;

    public RecommendEventsOutputData(String owner, List<EventItem> events, Map<String, String> communities) {
        this.owner = owner;
        this.events = List.copyOf(events);
        this.communities = Collections.unmodifiableMap(new LinkedHashMap<>(communities));
    }

    public String getOwner() {
        return owner;
    }

    public List<EventItem> getEvents() {
        return events;
    }

    public Map<String, String> getCommunities() {
        return communities;
    }

    /** An activity the requesting student can still join. */
    public static final class EventItem extends EventListing {
        private final Event event;
        private final ActivityPreferences.Match match;
        private final boolean historyMatch;

        public EventItem(Event event, String communityName, String creatorDisplayName, int joinedCount,
                ActivityPreferences.Match match, boolean historyMatch) {
            super(event, communityName, creatorDisplayName, joinedCount, false, true);
            this.event = event;
            this.match = match;
            this.historyMatch = historyMatch;
        }

        public ActivityPreferences.Match getMatch() {
            return match;
        }

        public boolean isHistoryMatch() {
            return historyMatch;
        }

        /**
         * Attaches the shared ranker's verified history signal.
         * @param matched whether the actor's history exceeds the neutral baseline
         * @return a presentation-safe recommendation
         */
        public EventItem withHistory(boolean matched) {
            return new EventItem(event, getCommunityName(), getCreatorDisplayName(), getJoinedCount(), match, matched);
        }
    }
}
