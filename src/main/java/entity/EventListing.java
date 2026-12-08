package entity;

import java.time.Instant;

/** Immutable event details and participation visible to one student at a point in time. */
public class EventListing {

    private final String eventId;
    private final String communityId;
    private final String communityName;
    private final String creatorId;
    private final String creatorDisplayName;
    private final String title;
    private final String description;
    private final int capacity;
    private final int joinedCount;
    private final Instant startsAt;
    private final Instant endsAt;
    private final boolean joinedByCurrentUser;
    private final boolean openForJoin;
    private final boolean cancelled;

    protected EventListing(Event event, String communityName, String creatorDisplayName, int joinedCount,
            boolean joinedByCurrentUser, boolean openForJoin) {
        this.eventId = event.getEventId();
        this.communityId = event.getCommunityId();
        this.communityName = communityName;
        this.creatorId = event.getCreatorId();
        this.creatorDisplayName = creatorDisplayName;
        this.title = event.getTitle();
        this.description = event.getDescription();
        this.capacity = event.getCapacity();
        this.joinedCount = joinedCount;
        this.startsAt = event.getStartsAt();
        this.endsAt = event.getEndsAt();
        this.joinedByCurrentUser = joinedByCurrentUser;
        this.openForJoin = openForJoin;
        this.cancelled = event.isCancelled();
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

    public int getCapacity() {
        return capacity;
    }

    public int getJoinedCount() {
        return joinedCount;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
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
}
