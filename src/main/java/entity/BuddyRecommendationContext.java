package entity;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Pure domain snapshot passed into {@link BuddyScoringStrategy} for scoring one candidate buddy.
 */
public final class BuddyRecommendationContext {

    private final User currentUser;
    private final User candidateUser;
    private final Set<String> currentUserEventCommunities;
    private final Set<String> candidateEventCommunities;
    private final int sharedEventCount;
    private final BuddyRating latestRatingByCurrentUser;
    private final RatingSummary ratings;

    /**
     * Constructs an immutable scoring context.
     *
     * @param currentUser logged-in student (non-null)
     * @param candidateUser candidate buddy being scored (non-null)
     * @param currentUserEventCommunities community IDs of events joined by {@code currentUser}
     * @param candidateEventCommunities community IDs of events joined by {@code candidateUser}
     * @param sharedEventCount number of events both users participated in (>= 0)
     * @param latestRatingByCurrentUser latest rating from currentUser to candidate (nullable)
     * @param ratings aggregate ratings received by the candidate
     * @throws IllegalArgumentException if the shared event count is negative
     */
    public BuddyRecommendationContext(
            User currentUser,
            User candidateUser,
            Set<String> currentUserEventCommunities,
            Set<String> candidateEventCommunities,
            int sharedEventCount,
            BuddyRating latestRatingByCurrentUser,
            RatingSummary ratings) {
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser must not be null");
        this.candidateUser = Objects.requireNonNull(candidateUser, "candidateUser must not be null");
        this.currentUserEventCommunities = immutableCopy(currentUserEventCommunities);
        this.candidateEventCommunities = immutableCopy(candidateEventCommunities);
        if (sharedEventCount < 0) {
            throw new IllegalArgumentException("sharedEventCount must be non-negative.");
        }
        this.sharedEventCount = sharedEventCount;
        this.latestRatingByCurrentUser = latestRatingByCurrentUser;
        this.ratings = Objects.requireNonNull(ratings, "ratings must not be null");
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public User getCandidateUser() {
        return candidateUser;
    }

    public Set<String> getCurrentUserEventCommunities() {
        return currentUserEventCommunities;
    }

    public Set<String> getCandidateEventCommunities() {
        return candidateEventCommunities;
    }

    public int getSharedEventCount() {
        return sharedEventCount;
    }

    public BuddyRating getLatestRatingByCurrentUser() {
        return latestRatingByCurrentUser;
    }

    public Double getCandidateAverageRating() {
        return ratings.average;
    }

    public int getCandidateRatingCount() {
        return ratings.count;
    }

    private static Set<String> immutableCopy(Set<String> source) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(
                Objects.requireNonNullElse(source, Collections.emptySet())));
    }

    /** Average and sample size of the ratings received by a candidate. */
    public static final class RatingSummary {
        private final Double average;
        private final int count;

        public RatingSummary(Double average, int count) {
            if (count < 0) {
                throw new IllegalArgumentException("candidateRatingCount must be non-negative.");
            }
            this.average = average;
            this.count = count;
        }
    }
}
