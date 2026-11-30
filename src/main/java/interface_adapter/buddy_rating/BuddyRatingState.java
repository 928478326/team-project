package interface_adapter.buddy_rating;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;

/**
 * UI state for the Buddy Rating view.
 *
 * <p><b>Owner: Track C (Course Matching &amp; Buddy Rating Lead)</b>
 */
public final class BuddyRatingState {

    private List<RateableBuddyRow> items = Collections.emptyList();
    private String statusMessage = "";
    private String errorMessage = "";

    public List<RateableBuddyRow> getItems() {
        return items;
    }

    public void setItems(List<RateableBuddyRow> items) {
        this.items = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(items, Collections.emptyList())));
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = Objects.toString(statusMessage, "");
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = Objects.toString(errorMessage, "");
    }

    /**
     * Formatted row describing one co-participant eligible for rating.
     */
    public static final class RateableBuddyRow {

        private final String eventId;
        private final String eventTitle;
        private final String eventTimeDisplay;
        private final String buddyUserId;
        private final String buddyDisplayName;
        private final boolean alreadyRated;
        private final int existingScore;
        private final boolean existingWouldMeetAgain;
        private final String existingComment;

        public RateableBuddyRow(RateableBuddyItem item, String eventTimeDisplay) {
            this.eventId = item.getEventId();
            this.eventTitle = item.getEventTitle();
            this.eventTimeDisplay = eventTimeDisplay;
            this.buddyUserId = item.getBuddyUserId();
            this.buddyDisplayName = item.getBuddyDisplayName();
            this.alreadyRated = item.isAlreadyRated();
            this.existingScore = item.getExistingScore();
            this.existingWouldMeetAgain = item.isExistingWouldMeetAgain();
            this.existingComment = item.getExistingComment();
        }

        public String getEventId() {
            return eventId;
        }

        public String getEventTitle() {
            return eventTitle;
        }

        public String getEventTimeDisplay() {
            return eventTimeDisplay;
        }

        public String getBuddyUserId() {
            return buddyUserId;
        }

        public String getBuddyDisplayName() {
            return buddyDisplayName;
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
