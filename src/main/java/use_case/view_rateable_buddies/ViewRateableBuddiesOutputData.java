package use_case.view_rateable_buddies;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import entity.MeetupFeedback;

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
        private final MeetupFeedback feedback;
        private final boolean answered;

        public RateableBuddyItem(SharedMeetup meetup, String buddyUserId, String buddyDisplayName,
                boolean alreadyRated, int existingScore, boolean existingWouldMeetAgain, String existingComment) {
            this(meetup, buddyUserId, buddyDisplayName,
                    previousRating(alreadyRated, existingScore, existingWouldMeetAgain, existingComment));
        }

        public RateableBuddyItem(SharedMeetup meetup, String buddyUserId, String buddyDisplayName,
                MeetupFeedback feedback) {
            this.eventId = meetup.eventId;
            this.eventTitle = meetup.title;
            this.eventStartsAt = meetup.startsAt;
            this.buddyUserId = buddyUserId;
            this.buddyDisplayName = buddyDisplayName;
            answered = feedback != null;
            this.feedback = Objects.requireNonNullElseGet(feedback, MeetupFeedback::notMet);
        }

        private static MeetupFeedback previousRating(boolean rated, int score, boolean wouldMeetAgain, String comment) {
            MeetupFeedback previous = null;
            if (rated) {
                previous = MeetupFeedback.legacy(score, wouldMeetAgain, comment);
            }
            return previous;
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

        public boolean isAnswered() {
            return answered;
        }

        /**
         * Checks whether the student rated a buddy they met.
         * @return true for a completed rating, including one from the previous form
         */
        public boolean hasMet() {
            return feedback.hasMet();
        }

        public boolean isAlreadyRated() {
            return hasMet();
        }

        public int getExistingScore() {
            return feedback.getScore();
        }

        public boolean isExistingWouldMeetAgain() {
            return feedback.getMeetAgain() == MeetupFeedback.MeetAgain.YES;
        }

        public String getMeetAgain() {
            return feedback.getMeetAgain().name();
        }

        public String getFocus() {
            return Objects.toString(feedback.getFocus(), "");
        }

        public String getOtherFocus() {
            return feedback.getOtherFocus();
        }

        public String getExistingComment() {
            return feedback.getComment();
        }
    }
}
