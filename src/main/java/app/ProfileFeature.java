package app;

import java.time.Clock;
import java.time.ZoneId;

import javax.swing.SwingUtilities;

import entity.DefaultBuddyScoringStrategy;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.EditProfileController;
import interface_adapter.recommendation.EditProfilePresenter;
import interface_adapter.recommendation.RecommendBuddiesController;
import interface_adapter.recommendation.RecommendBuddiesPresenter;
import interface_adapter.recommendation.RecommendationViewModel;
import interface_adapter.social.SocialController;
import use_case.edit_profile.EditProfileInteractor;
import use_case.recommend_buddies.RecommendBuddiesInteractor;
import view.MainShellView;
import view.ProfileAndRecommendView;

/** Assembles the Profile screen and its use cases. */
final class ProfileFeature {
    private final RecommendationViewModel recommendationViewModel;
    private final ProfileAndRecommendView profileAndRecommendView;

    ProfileFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        recommendationViewModel = new RecommendationViewModel();
        profileAndRecommendView =
                new ProfileAndRecommendView(recommendationViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                profileAndRecommendView.getViewName(),
                "Profile",
                profileAndRecommendView,
                profileAndRecommendView::refreshData);
    }

    void enableMatchingProfile(SocialController controller) {
        profileAndRecommendView.enableMatchingProfile(controller);
    }

    void wire(DataAccessBundle dataAccessBundle, SessionViewModel sessionViewModel, Clock clock, ZoneId zoneId) {
        final var editProfilePresenter =
                new EditProfilePresenter(recommendationViewModel, sessionViewModel, ProfileFeature::onEventThread);
        final var editProfileInteractor = new EditProfileInteractor(
                dataAccessBundle.editProfileDataAccess(), editProfilePresenter,
                dataAccessBundle.profileEnrichmentGateway());
        profileAndRecommendView.setEditProfileController(
                new EditProfileController(editProfileInteractor));
        final var recommendPresenter = new RecommendBuddiesPresenter(recommendationViewModel, zoneId);
        final var recommendInteractor = new RecommendBuddiesInteractor(
                dataAccessBundle.recommendBuddiesDataAccess(),
                new DefaultBuddyScoringStrategy(),
                dataAccessBundle.primaryLlmGateway(),
                dataAccessBundle.fallbackLlmGateway(),
                recommendPresenter,
                clock);
        profileAndRecommendView.setRecommendBuddiesController(
                new RecommendBuddiesController(recommendInteractor));
    }

    private static void onEventThread(Runnable command) {
        if (SwingUtilities.isEventDispatchThread()) {
            command.run();
        }
        else {
            SwingUtilities.invokeLater(command);
        }
    }
}
