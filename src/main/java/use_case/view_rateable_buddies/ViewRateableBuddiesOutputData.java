package use_case.view_rateable_buddies;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable output data for viewing buddies eligible for rating.
 */
public final class ViewRateableBuddiesOutputData {

    private final List<RateableBuddyItem> items;

    public ViewRateableBuddiesOutputData(List<RateableBuddyItem> items) {
        this.items = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(items, Collections.emptyList())));
    }

    public List<RateableBuddyItem> getItems() {
        return items;
    }

    /** Identifies the shared meetup associated with a buddy rating. */
    public static final class SharedMeetup {
        private final String eventId;
        private final String title;
        private final Instant startsAt;

        public SharedMeetup(String eventId, String title, Instant startsAt) {
            this.eventId = eventId;
            this.title = title;
            this.startsAt = startsAt;
        }
    }

    /**
     * Immutable DTO describing one (buddy, shared event) pair and any prior rating submitted by me.
     */
    public static final class RateableBuddyItem {

        private final String eventId;
        private final String eventTitle;
        private final Instant eventStartsAt;
        private final String buddyUserId;
        private final String buddyDisplayName;
        private final boolean alreadyRated;
        private final int existingScore;
        private final boolean existingWouldMeetAgain;
        private final String existingComment;

        public RateableBuddyItem(SharedMeetup meetup, String buddyUserId, String buddyDisplayName,
                boolean alreadyRated, int existingScore, boolean existingWouldMeetAgain, String existingComment) {
            this.eventId = meetup.eventId;
            this.eventTitle = meetup.title;
            this.eventStartsAt = meetup.startsAt;
            this.buddyUserId = buddyUserId;
            this.buddyDisplayName = buddyDisplayName;
            this.alreadyRated = alreadyRated;
            this.existingScore = existingScore;
            this.existingWouldMeetAgain = existingWouldMeetAgain;
            this.existingComment = Objects.toString(existingComment, "");
        }

        public String getEventId() {
            return eventId;
        }

        public String getEventTitle() {
            return eventTitle;
        }

        public Instant getEventStartsAt() {
            return eventStartsAt;
        }

        public String getBuddyUserId() {
            return buddyUserId;
        }

        public String getBuddyDisplayName() {
            return buddyDisplayName;
        }

        /**
         * Checks whether this meetup already has a response.
         * @return whether the student has submitted feedback
         */
        public boolean isAnswered() {
            return alreadyRated;
        }

        public boolean isAlreadyRated() {
            return alreadyRated;
        }

        public int getExistingScore() {
            return existingScore;
        }

        public boolean isExistingWouldMeetAgain() {
            return existingWouldMeetAgain;
        }

        public String getExistingComment() {
            return existingComment;
        }
    }
}
