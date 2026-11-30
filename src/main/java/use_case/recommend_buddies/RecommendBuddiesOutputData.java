package use_case.recommend_buddies;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import entity.BuddyScoreBreakdown;
import entity.User;

/**
 * Immutable output data for 3+4 buddy recommendations and suggested upcoming events.
 */
public final class RecommendBuddiesOutputData {

    private final List<BuddyRecommendationItem> recommendations;
    private final List<SuggestedEventItem> suggestedEvents;
    private final boolean aiGenerated;
    private final String statusMessage;

    public RecommendBuddiesOutputData(
            List<BuddyRecommendationItem> recommendations,
            List<SuggestedEventItem> suggestedEvents,
            boolean aiGenerated,
            String statusMessage) {
        this.recommendations = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(recommendations, Collections.emptyList())));
        this.suggestedEvents = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(suggestedEvents, Collections.emptyList())));
        this.aiGenerated = aiGenerated;
        this.statusMessage = Objects.toString(statusMessage, "");
    }

    public List<BuddyRecommendationItem> getRecommendations() {
        return recommendations;
    }

    public List<SuggestedEventItem> getSuggestedEvents() {
        return suggestedEvents;
    }

    public boolean isAiGenerated() {
        return aiGenerated;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    /**
     * Immutable DTO describing one recommended buddy card.
     */
    public static final class BuddyRecommendationItem {

        private final String userId;
        private final String displayName;
        private final String contactInfo;
        private final String weekendStyleLabel;
        private final double totalScore;
        private final double styleScore;
        private final double interestAndHistoryScore;
        private final double ratingScore;
        private final List<String> sharedCommunities;
        private final int sharedEventCount;
        private final String averageRatingDisplay;
        private final boolean penalized;
        private final String explanation;
        private final String icebreaker;

        /**
         * Projects the scored candidate into the public recommendation card.
         * @param score calculated score and the candidate it describes
         * @param sharedCommunities display names of common communities
         * @param averageRatingDisplay formatted rating, or null for an unrated candidate
         * @param explanation reason for the recommendation
         * @param icebreaker suggested conversation starter
         */
        public BuddyRecommendationItem(BuddyScoreBreakdown score, List<String> sharedCommunities,
                String averageRatingDisplay, String explanation, String icebreaker) {
            final User candidate = score.getCandidate();
            this.userId = candidate.getUserId();
            this.displayName = candidate.getDisplayName();
            this.contactInfo = candidate.getPublicContactInfo();
            this.weekendStyleLabel = candidate.getWeekendStyle().getDisplayName();
            this.totalScore = score.getTotalScore();
            this.styleScore = score.getStyleScore();
            this.interestAndHistoryScore = score.getInterestAndHistoryScore();
            this.ratingScore = score.getRatingScore();
            this.sharedCommunities = Collections.unmodifiableList(new ArrayList<>(
                    Objects.requireNonNullElse(sharedCommunities, Collections.emptyList())));
            this.sharedEventCount = score.getSharedEventCount();
            this.averageRatingDisplay = Objects.toString(averageRatingDisplay, "No ratings yet");
            this.penalized = score.isPenalizedByPriorRating();
            this.explanation = Objects.toString(explanation, "");
            this.icebreaker = Objects.toString(icebreaker, "");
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

        public double getTotalScore() {
            return totalScore;
        }

        public double getStyleScore() {
            return styleScore;
        }

        public double getInterestAndHistoryScore() {
            return interestAndHistoryScore;
        }

        public double getRatingScore() {
            return ratingScore;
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
     * Immutable DTO describing a suggested upcoming event matching the user's interests.
     */
    public static final class SuggestedEventItem {

        private final String eventId;
        private final String communityId;
        private final String title;
        private final Instant startsAt;

        public SuggestedEventItem(
                String eventId, String communityId, String title, Instant startsAt) {
            this.eventId = eventId;
            this.communityId = communityId;
            this.title = title;
            this.startsAt = startsAt;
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

        public Instant getStartsAt() {
            return startsAt;
        }
    }
}
