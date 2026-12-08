package interface_adapter.community;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.recommend_events.RecommendEventsOutputData;
import use_case.view_agenda.AgendaEvent;

/**
 * UI state for the Community Events view.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CommunityEventsState {

    private String selectedCommunityId = "ALL";
    private List<EventRow> events = Collections.emptyList();
    private List<CommunityOption> communities = Collections.emptyList();
    private String statusMessage = "";
    private String errorMessage = "";
    private boolean recommendationLoadError;
    private boolean clearCreateForm;

    public String getSelectedCommunityId() {
        return selectedCommunityId;
    }

    public void setSelectedCommunityId(String selectedCommunityId) {
        this.selectedCommunityId = Objects.requireNonNullElse(selectedCommunityId, "ALL");
    }

    public List<EventRow> getEvents() {
        return events;
    }

    public void setEvents(List<EventRow> events) {
        this.events = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(events, Collections.emptyList())));
    }

    public List<CommunityOption> getCommunities() {
        return communities;
    }

    public void setCommunities(List<CommunityOption> communities) {
        this.communities = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(communities, Collections.emptyList())));
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = Objects.requireNonNullElse(statusMessage, "");
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Replaces the active feedback when a community action reports its result.
     * @param errorMessage action error, or empty for success
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = Objects.requireNonNullElse(errorMessage, "");
        recommendationLoadError = false;
    }

    void setRecommendationLoadError(String message) {
        setErrorMessage(message);
        recommendationLoadError = true;
    }

    /**
     * Identifies feedback that a successful recommendation reload can dismiss.
     * @return whether the active error came from loading recommendations
     */
    public boolean hasRecommendationLoadError() {
        return recommendationLoadError;
    }

    public boolean isClearCreateForm() {
        return clearCreateForm;
    }

    public void setClearCreateForm(boolean clearCreateForm) {
        this.clearCreateForm = clearCreateForm;
    }

    /**
     * One community choice for the filter and create-event drop-downs.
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

        /** Shown by Swing combo boxes. */
        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * Formatted view-model row representing one community event card/row.
     */
    public static final class EventRow {

        private final String eventId;
        private final String communityId;
        private final String communityName;
        private final String creatorId;
        private final String creatorDisplayName;
        private final String title;
        private final String description;
        private final Instant startsAt;
        private final Instant endsAt;
        private final String startsAtDisplay;
        private final String recommendationOwner;
        private final String explanation;
        private final int joinedCount;
        private final int capacity;
        private final boolean joinedByCurrentUser;
        private final boolean openForJoin;
        private final boolean cancelled;

        public EventRow(EventItem item, String startsAtDisplay) {
            this.eventId = item.getEventId();
            this.communityId = item.getCommunityId();
            this.communityName = item.getCommunityName();
            this.creatorId = item.getCreatorId();
            this.creatorDisplayName = item.getCreatorDisplayName();
            this.title = item.getTitle();
            this.description = item.getDescription();
            this.startsAt = item.getStartsAt();
            this.endsAt = item.getEndsAt();
            this.startsAtDisplay = startsAtDisplay;
            this.joinedCount = item.getJoinedCount();
            this.capacity = item.getCapacity();
            this.recommendationOwner = "";
            this.explanation = "";
            this.joinedByCurrentUser = item.isJoinedByCurrentUser();
            this.openForJoin = item.isOpenForJoin();
            this.cancelled = item.isCancelled();
        }

        public EventRow(AgendaEvent item, String startsAtDisplay) {
            this.recommendationOwner = "";
            this.explanation = "";
            this.eventId = item.getEventId();
            this.communityId = item.getCommunityId();
            this.communityName = item.getCommunityName();
            this.creatorId = item.getCreatorId();
            this.creatorDisplayName = item.getCreatorDisplayName();
            this.title = item.getTitle();
            this.description = item.getDescription();
            this.startsAt = item.getStartsAt();
            this.endsAt = item.getEndsAt();
            this.startsAtDisplay = startsAtDisplay;
            this.joinedCount = item.getJoinedCount();
            this.capacity = item.getCapacity();
            this.joinedByCurrentUser = item.isJoinedByCurrentUser();
            this.openForJoin = item.isOpenForJoin();
            this.cancelled = item.isCancelled();
        }

        EventRow(RecommendEventsOutputData.EventItem item, String startsAtDisplay, String owner, String explanation) {
            this.recommendationOwner = owner;
            this.explanation = explanation;
            this.eventId = item.getEventId();
            this.communityId = item.getCommunityId();
            this.communityName = item.getCommunityName();
            this.creatorId = item.getCreatorId();
            this.creatorDisplayName = item.getCreatorDisplayName();
            this.title = item.getTitle();
            this.description = item.getDescription();
            this.startsAt = item.getStartsAt();
            this.endsAt = item.getEndsAt();
            this.startsAtDisplay = startsAtDisplay;
            this.joinedCount = item.getJoinedCount();
            this.capacity = item.getCapacity();
            this.joinedByCurrentUser = false;
            this.openForJoin = true;
            this.cancelled = item.isCancelled();
        }

        public String getEventId() {
            return eventId;
        }

        public String getCommunityId() {
            return communityId;
        }

        public String getCommunityName() {
            return communityName;
        }

        public String getCreatorId() {
            return creatorId;
        }

        public String getCreatorDisplayName() {
            return creatorDisplayName;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public String getExplanation() {
            return explanation;
        }

        public String getRecommendationOwner() {
            return recommendationOwner;
        }

        public Instant getStartsAt() {
            return startsAt;
        }

        public Instant getEndsAt() {
            return endsAt;
        }

        public String getStartsAtDisplay() {
            return startsAtDisplay;
        }

        public int getJoinedCount() {
            return joinedCount;
        }

        public int getCapacity() {
            return capacity;
        }

        public boolean isJoinedByCurrentUser() {
            return joinedByCurrentUser;
        }

        public boolean isOpenForJoin() {
            return openForJoin;
        }

        /**
         * Tells whether the organizer cancelled this event. A cancelled event is never open for joining.
         *
         * @return {@code true} if the event was cancelled
         */
        public boolean isCancelled() {
            return cancelled;
        }

        public boolean isFull() {
            return joinedCount >= capacity;
        }
    }
}
