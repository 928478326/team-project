package app;

import java.awt.BorderLayout;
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
import view.MeetupFeedbackReminder;

/** Assembles the Ratings screen and its use cases. */
final class RatingsFeature {
    private final BuddyRatingViewModel buddyRatingViewModel;
    private final BuddyRatingView buddyRatingView;

    RatingsFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        buddyRatingViewModel = new BuddyRatingViewModel();
        buddyRatingView = new BuddyRatingView(buddyRatingViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                buddyRatingView.getViewName(),
                "Ratings",
                buddyRatingView,
                buddyRatingView::refreshData);
        mainShellView.add(new MeetupFeedbackReminder(mainShellView, buddyRatingView, buddyRatingViewModel),
                BorderLayout.SOUTH);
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
