package app;

import java.time.Clock;
import java.time.ZoneId;

import interface_adapter.SessionViewModel;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.RateBuddyController;
import interface_adapter.buddy_rating.RateBuddyPresenter;
import interface_adapter.buddy_rating.ViewRateableBuddiesController;
import interface_adapter.buddy_rating.ViewRateableBuddiesPresenter;
import use_case.rate_buddy.RateBuddyInteractor;
import use_case.view_rateable_buddies.ViewRateableBuddiesInteractor;
import view.BuddyRatingView;
import view.MainShellView;

/** Assembles the Ratings screen and its use cases. */
final class RatingsFeature {
    private final MainShellView shell;
    private final BuddyRatingViewModel buddyRatingViewModel;
    private final BuddyRatingView buddyRatingView;

    RatingsFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        shell = mainShellView;
        buddyRatingViewModel = new BuddyRatingViewModel();
        buddyRatingView = new BuddyRatingView(buddyRatingViewModel, sessionViewModel);
    }

    void openEvent(String id, String title) {
        buddyRatingView.openEvent(shell, id, title, "Back to activity");
    }

    void openReminder(String id) {
        shell.showTab("calendar");
        buddyRatingView.openEvent(shell, id, "", "Back to calendar");
    }

    void wire(DataAccessBundle dataAccessBundle, ZoneId zoneId, Clock clock) {
        final var rateablePresenter = new ViewRateableBuddiesPresenter(buddyRatingViewModel, zoneId);
        final var rateableInteractor = new ViewRateableBuddiesInteractor(
                dataAccessBundle.viewRateableBuddiesDataAccess(), rateablePresenter, clock);
        buddyRatingView.setViewRateableBuddiesController(
                new ViewRateableBuddiesController(rateableInteractor));
        final var ratePresenter = new RateBuddyPresenter(buddyRatingViewModel);
        final var rateInteractor = new RateBuddyInteractor(
                dataAccessBundle.rateBuddyDataAccess(), ratePresenter, clock);
        buddyRatingView.setRateBuddyController(new RateBuddyController(rateInteractor));
    }
}
