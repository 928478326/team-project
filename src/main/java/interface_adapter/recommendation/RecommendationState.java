package interface_adapter.recommendation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import use_case.edit_profile.EditProfileOutputData;
import use_case.recommend_buddies.RecommendBuddiesOutputData.BuddyRecommendationItem;

/**
 * UI state for the Profile &amp; 3+4 Buddy Recommendation view.
 *
 * <p><b>Owner: Track D (Profile, 3+4 Recommendation &amp; LLM Lead)</b>
 */
public final class RecommendationState {

    private EditProfileOutputData loadedProfile;
    private String displayName = "";
    private String bio = "";
    private String contactInfo = "";
    private String utorid = "";
    private boolean recordedUtorid;
    private boolean shareContactInfo = true;
    private boolean uoftVerified;
    private String weekendStyleCode = "INDOOR_CHILL";
    private Set<String> interestedCommunityIds = Collections.emptySet();
    private List<RecommendationCard> recommendations = Collections.emptyList();
    private List<SuggestedEventRow> suggestedEvents = Collections.emptyList();
    private boolean aiGenerated;
    private String statusMessage = "";
    private String errorMessage = "";

    void setLoadedProfile(EditProfileOutputData profile) {
        loadedProfile = profile;
    }

    /**
     * Binds the form inputs to the owner profile displayed by the presenter.
     * @param enteredUtorid self-entered identifier
     * @param shared selected contact visibility
     * @return settings for a conditional save
     */
    public PrivateSettingsInput editedPrivateSettings(String enteredUtorid, boolean shared) {
        return new PrivateSettingsInput(enteredUtorid, shared, loadedProfile);
    }

    /**
     * Reconciles the profile snapshot with the matching editor's successful save.
     * @param savedBio saved public bio
     * @param savedInterests saved community choices
     */
    public void applyMatchingAnswers(String savedBio, Set<String> savedInterests) {
        loadedProfile = loadedProfile.withMatchingAnswers(savedBio, savedInterests);
        setBio(savedBio);
        setInterestedCommunityIds(savedInterests);
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = Objects.toString(displayName, "");
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = Objects.toString(bio, "");
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public void setContactInfo(String contactInfo) {
        this.contactInfo = Objects.toString(contactInfo, "");
    }

    void setPrivateStatus(String ownerUtorid, boolean recorded, boolean shared, boolean verified) {
        utorid = ownerUtorid;
        recordedUtorid = recorded;
        shareContactInfo = shared;
        uoftVerified = verified;
    }

    public String getUtorid() {
        return utorid;
    }

    /**
     * Indicates whether the owner has recorded a UTORid.
     * @return true if a UTORid is present
     */
    public boolean hasUtorid() {
        return recordedUtorid;
    }

    public boolean isShareContactInfo() {
        return shareContactInfo;
    }

    public boolean isUoftVerified() {
        return uoftVerified;
    }

    public String getWeekendStyleCode() {
        return weekendStyleCode;
    }

    /**
     * Selects a preset or free-text weekend preference for the editor.
     * @param weekendStyleCode saved preference, or blank to use the default preset
     */
    public void setWeekendStyleCode(String weekendStyleCode) {
        if (weekendStyleCode == null || weekendStyleCode.isBlank()) {
            this.weekendStyleCode = "INDOOR_CHILL";
        }
        else {
            this.weekendStyleCode = weekendStyleCode;
        }
    }

    public Set<String> getInterestedCommunityIds() {
        return interestedCommunityIds;
    }

    public void setInterestedCommunityIds(Set<String> interestedCommunityIds) {
        this.interestedCommunityIds = Collections.unmodifiableSet(new LinkedHashSet<>(
                Objects.requireNonNullElse(interestedCommunityIds, Collections.emptySet())));
    }

    public List<RecommendationCard> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<RecommendationCard> recommendations) {
        this.recommendations = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(recommendations, Collections.emptyList())));
    }

    public List<SuggestedEventRow> getSuggestedEvents() {
        return suggestedEvents;
    }

    public void setSuggestedEvents(List<SuggestedEventRow> suggestedEvents) {
        this.suggestedEvents = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(suggestedEvents, Collections.emptyList())));
    }

    public boolean isAiGenerated() {
        return aiGenerated;
    }

    public void setAiGenerated(boolean aiGenerated) {
        this.aiGenerated = aiGenerated;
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
     * Formatted view-model card for one recommended buddy.
     */
    public static final class RecommendationCard {

        private final String userId;
        private final String displayName;
        private final String contactInfo;
        private final String weekendStyleLabel;
        private final String totalScoreLabel;
        private final String breakdownLabel;
        private final List<String> sharedCommunities;
        private final int sharedEventCount;
        private final String averageRatingDisplay;
        private final boolean penalized;
        private final String explanation;
        private final String icebreaker;

        public RecommendationCard(BuddyRecommendationItem item, String totalScoreLabel, String breakdownLabel) {
            this.userId = item.getUserId();
            this.displayName = item.getDisplayName();
            this.contactInfo = item.getContactInfo();
            this.weekendStyleLabel = item.getWeekendStyleLabel();
            this.totalScoreLabel = totalScoreLabel;
            this.breakdownLabel = breakdownLabel;
            this.sharedCommunities = item.getSharedCommunities();
            this.sharedEventCount = item.getSharedEventCount();
            this.averageRatingDisplay = item.getAverageRatingDisplay();
            this.penalized = item.isPenalized();
            this.explanation = item.getExplanation();
            this.icebreaker = item.getIcebreaker();
        }

        public String getUserId() {
            return userId;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getContactInfo() {
            return contactInfo;
        }

        public String getWeekendStyleLabel() {
            return weekendStyleLabel;
        }

        public String getTotalScoreLabel() {
            return totalScoreLabel;
        }

        public String getBreakdownLabel() {
            return breakdownLabel;
        }

        public List<String> getSharedCommunities() {
            return sharedCommunities;
        }

        public int getSharedEventCount() {
            return sharedEventCount;
        }

        public String getAverageRatingDisplay() {
            return averageRatingDisplay;
        }

        public boolean isPenalized() {
            return penalized;
        }

        public String getExplanation() {
            return explanation;
        }

        public String getIcebreaker() {
            return icebreaker;
        }
    }

    /**
     * Formatted row describing a suggested upcoming event.
     */
    public static final class SuggestedEventRow {

        private final String eventId;
        private final String communityId;
        private final String title;
        private final String startsAtDisplay;

        public SuggestedEventRow(
                String eventId, String communityId, String title, String startsAtDisplay) {
            this.eventId = eventId;
            this.communityId = communityId;
            this.title = title;
            this.startsAtDisplay = startsAtDisplay;
        }

        public String getEventId() {
            return eventId;
        }

        public String getCommunityId() {
            return communityId;
        }

        public String getTitle() {
            return title;
        }

        public String getStartsAtDisplay() {
            return startsAtDisplay;
        }
    }
}
