package use_case.browse_events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import entity.Event;
import entity.EventListing;

/**
 * Immutable output data for browsing community events.
 * Contains pure DTOs with no {@code entity} types exposed across the outer boundary.
 */
public final class BrowseEventsOutputData {

    private final String selectedCommunityId;
    private final List<EventItem> events;
    private final List<CommunityOption> communities;

    public BrowseEventsOutputData(String selectedCommunityId, List<EventItem> events) {
        this(selectedCommunityId, events, Collections.emptyList());
    }

    /**
     * Creates the output with the communities the user can filter by or post to.
     *
     * @param selectedCommunityId the filter that was applied ({@code ALL} or a community ID)
     * @param events ordered event rows
     * @param communities every community, in display order
     */
    public BrowseEventsOutputData(
            String selectedCommunityId, List<EventItem> events, List<CommunityOption> communities) {
        this.selectedCommunityId = selectedCommunityId;
        this.events = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(events, Collections.emptyList())));
        this.communities = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(communities, Collections.emptyList())));
    }

    public String getSelectedCommunityId() {
        return selectedCommunityId;
    }

    public List<EventItem> getEvents() {
        return events;
    }

    public List<CommunityOption> getCommunities() {
        return communities;
    }

    /**
     * Immutable DTO naming one community, so outer layers never need the {@code Community} entity.
     */
    public static final class CommunityOption {

        private final String communityId;
        private final String name;

        public CommunityOption(String communityId, String name) {
            this.communityId = communityId;
            this.name = name;
        }

        public String getCommunityId() {
            return communityId;
        }

        public String getName() {
            return name;
        }
    }

    /**
     * Immutable DTO describing one event row in the community feed.
     */
    public static final class EventItem extends EventListing {
        public EventItem(Event event, String communityName, String creatorDisplayName, int joinedCount,
                boolean joinedByCurrentUser, boolean openForJoin) {
            super(event, communityName, creatorDisplayName, joinedCount, joinedByCurrentUser, openForJoin);
        }
    }
}
