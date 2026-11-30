package use_case.recommend_buddies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import app.InMemoryDataAccessBundle;
import entity.DefaultBuddyScoringStrategy;
import use_case.create_event.CreateEventOutputData;
import use_case.edit_schedule.EditScheduleOutputData;
import use_case.match_course_buddies.MatchCourseBuddiesInputData;
import use_case.match_course_buddies.MatchCourseBuddiesOutputData;

/** Public recommendation data contracts used by the existing event and course views. */
class RecommendationProjectionTest {
    @Test
    void recommendationAndCourseCardsPreserveTheDisplayedFields() {
        final var input = new RecommendBuddiesInputData(" owner ", true, 3);
        assertEquals("owner", input.getUserId());
        assertTrue(input.isHideDoNotMeetAgain());
        assertEquals(3, input.getMaxResults());
        assertEquals(RecommendBuddiesInputData.DEFAULT_MAX_RESULTS,
                new RecommendBuddiesInputData("", false, 0).getMaxResults());
        final var reason = new LlmRecommendationGateway.BuddyExplanation("Both study", "Hello", false);
        assertEquals("Both study", reason.getReason());
        assertEquals("Hello", reason.getIcebreaker());
        assertFalse(reason.isAiGenerated());
        final var event = new RecommendBuddiesOutputData.SuggestedEventItem("id", "study", "Meet up", Instant.EPOCH);
        assertEquals("id", event.getEventId());
        assertEquals("study", event.getCommunityId());
        assertEquals("Meet up", event.getTitle());
        assertEquals(Instant.EPOCH, event.getStartsAt());
        assertEquals("study", new CreateEventOutputData("id", "study", "Meet up", 2, Instant.EPOCH).getCommunityId());
        final var peer = new MatchCourseBuddiesOutputData.MatchItem("id", "Sam", "Outdoors", "", 10, List.of());
        assertEquals("Sam", peer.getDisplayName());
        assertEquals("Outdoors", peer.getWeekendStyleLabel());
        final String filter = new MatchCourseBuddiesInputData("owner", null).getFilterMode();
        assertEquals("ALL", new MatchCourseBuddiesOutputData(filter, List.of(peer), "").getFilterMode());
        assertEquals("Saved", new EditScheduleOutputData(List.of(), "Saved").getStatusMessage());
    }

    @Test
    void legacyProfileLookupCannotBypassTheDiscoveryRound() {
        final var bundle = new InMemoryDataAccessBundle();
        final List<String> outcomes = new ArrayList<>();
        final var output = new RecommendBuddiesOutputBoundary() {
            @Override
            public void prepareSuccessView(RecommendBuddiesOutputData data) {
                throw new AssertionError("The legacy lookup must never disclose an unrestricted candidate list.");
            }

            @Override
            public void prepareFailView(String message) {
                outcomes.add(message);
            }
        };
        final var legacy = new RecommendBuddiesInteractor(bundle.recommendBuddiesDataAccess(),
                new DefaultBuddyScoringStrategy(), bundle.primaryLlmGateway(), bundle.fallbackLlmGateway(), output,
                Clock.systemUTC());
        legacy.execute(new RecommendBuddiesInputData("u-henry", false, 3));
        assertTrue(outcomes.get(0).contains("People & Messages"));
    }
}
