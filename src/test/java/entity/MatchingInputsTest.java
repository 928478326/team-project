package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Exercises invalid inputs and absent feedback used by public recommendation and course cards. */
class MatchingInputsTest {
    @Test
    void missingIdentifiersAndMalformedEnrollmentsAreRejected() {
        final Instant now = Instant.EPOCH;
        assertThrows(IllegalArgumentException.class, () -> new Community("", "Name"));
        assertThrows(IllegalArgumentException.class, () -> new Community("id", " "));
        assertThrows(IllegalArgumentException.class, () -> new Participation("", "event", now));
        assertThrows(IllegalArgumentException.class, () -> new Participation("id", "", now));
        assertThrows(IllegalArgumentException.class, () -> new Event("", "study", "id", "Title", "", 2, now));
        assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment("", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> CourseEnrollment.normalizeCourseCode(""));
        assertThrows(IllegalArgumentException.class, () -> CourseEnrollment.normalizeLecSection(""));
        assertThrows(IllegalArgumentException.class, () -> CourseEnrollment.normalizeLecSection("TUT0101"));
        assertThrows(IllegalArgumentException.class, () -> CourseEnrollment.normalizeTutSection("LEC0101"));
    }

    @Test
    void priorRatingsAndSharedEventCountsHaveSafeColdStartValues() {
        final var user = new CommonUserFactory().create("student", "student", "hash");
        final var ratings = new BuddyRecommendationContext.RatingSummary(null, 0);
        final var context = new BuddyRecommendationContext(user, user, Set.of("study"), Set.of(), 0, null, ratings);
        assertEquals(user, context.getCurrentUser());
        assertEquals(Set.of("study"), context.getCurrentUserEventCommunities());
        assertTrue(context.getCandidateEventCommunities().isEmpty());
        assertNull(context.getLatestRatingByCurrentUser());
        assertEquals(0, context.getCandidateRatingCount());
        final var score = new DefaultBuddyScoringStrategy().score(context);
        assertNull(score.getCandidateAverageRating());
        assertTrue(score.getSharedInterestCommunityIds().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new BuddyRecommendationContext.RatingSummary(null, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new BuddyRecommendationContext(user, user, Set.of(), Set.of(), -1, null, ratings));
        assertThrows(IllegalArgumentException.class, () -> new CourseMatchScore(user, -1, List.of()));
    }
}
