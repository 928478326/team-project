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

        private final RateableBuddyItem item;
        private final String eventTimeDisplay;

        public RateableBuddyRow(RateableBuddyItem item, String eventTimeDisplay) {
            this.item = item;
            this.eventTimeDisplay = eventTimeDisplay;
        }

        public String getEventTimeDisplay() {
            return eventTimeDisplay;
        }

        public String getEventId() {
            return item.getEventId();
        }

        public String getEventTitle() {
            return item.getEventTitle();
        }

        public String getBuddyUserId() {
            return item.getBuddyUserId();
        }

        public String getBuddyDisplayName() {
            return item.getBuddyDisplayName();
        }

        public boolean isAnswered() {
            return item.isAnswered();
        }

        /**
         * Indicates whether the form should display a saved rating.
         * @return true when the two students met
         */
        public boolean hasMet() {
            return item.hasMet();
        }

        public boolean isAlreadyRated() {
            return item.isAlreadyRated();
        }

        public int getExistingScore() {
            return item.getExistingScore();
        }

        public boolean isExistingWouldMeetAgain() {
            return item.isExistingWouldMeetAgain();
        }

        public String getMeetAgain() {
            return item.getMeetAgain();
        }

        public String getFocus() {
            return item.getFocus();
        }

        public String getOtherFocus() {
            return item.getOtherFocus();
        }

        public String getExistingComment() {
            return item.getExistingComment();
        }
    }
}
