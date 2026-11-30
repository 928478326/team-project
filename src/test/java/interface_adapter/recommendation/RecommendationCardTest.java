package interface_adapter.recommendation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.BuddyRecommendationContext;
import entity.BuddyScoreBreakdown;
import entity.CommonUserFactory;
import entity.PrivateProfile;
import entity.User;
import entity.WeekendStyle;
import use_case.recommend_buddies.RecommendBuddiesOutputData;

class RecommendationCardTest {
    @Test
    void presentsTheScoreAndHonorsTheCandidatesSharingPreference() {
        final CommonUserFactory users = new CommonUserFactory();
        final User viewer = users.create("viewer", "viewer", "test-hash");
        final User candidate = users.create("buddy", "buddy", "test-hash")
                .withProfile("Buddy", "", "private handle", WeekendStyle.STUDY_FOCUS, Set.of("study"))
                .withPrivateProfile(new PrivateProfile("", false));
        final BuddyRecommendationContext context = new BuddyRecommendationContext(
                viewer, candidate, Set.of(), Set.of(), 2, null, new BuddyRecommendationContext.RatingSummary(4.5, 2));
        final BuddyScoreBreakdown score = new BuddyScoreBreakdown(context, 80, 30, 25, 25, Set.of("study"), true);
        final RecommendBuddiesOutputData.BuddyRecommendationItem item =
                new RecommendBuddiesOutputData.BuddyRecommendationItem(score, List.of("Study"), "4.5", "reason", "hi");
        final RecommendationViewModel model = new RecommendationViewModel();
        new RecommendBuddiesPresenter(model, ZoneId.of("America/Toronto")).prepareSuccessView(
                new RecommendBuddiesOutputData(List.of(item), List.of(), false, ""));
        final RecommendationState.RecommendationCard card = model.getState().getRecommendations().get(0);
        assertEquals(PrivateProfile.HIDDEN_CONTACT_PLACEHOLDER, card.getContactInfo());
        assertEquals("80/100", card.getTotalScoreLabel());
        assertEquals("Style 30/35 | Interests & History 25/35 | Rating 25/30", card.getBreakdownLabel());
        assertEquals(List.of("Study"), card.getSharedCommunities());
        assertEquals(2, card.getSharedEventCount());
        assertTrue(card.isPenalized());
    }
}
