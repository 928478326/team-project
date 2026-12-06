package use_case.rate_buddy;

import java.time.Clock;
import java.util.Objects;

import entity.BuddyRating;

/**
 * Interactor implementing the Rate Buddy use case.
 *
 * <p><b>Owner: Track C (Course Matching &amp; Buddy Rating Lead)</b>
 */
public final class RateBuddyInteractor implements RateBuddyInputBoundary {

    private final RateBuddyDataAccessInterface dataAccess;
    private final RateBuddyOutputBoundary outputBoundary;
    private final Clock clock;

    public RateBuddyInteractor(
            RateBuddyDataAccessInterface dataAccess,
            RateBuddyOutputBoundary outputBoundary,
            Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(RateBuddyInputData inputData) {
        RateBuddyOutputData result = null;
        try {
            result = save(inputData);
        }
        catch (IllegalArgumentException invalidRating) {
            outputBoundary.prepareFailView(invalidRating.getMessage());
        }
        catch (IllegalStateException unavailable) {
            outputBoundary.prepareFailView("Could not save your rating. Please try again.");
        }
        if (result != null) {
            outputBoundary.prepareSuccessView(result);
        }
    }

    private RateBuddyOutputData save(RateBuddyInputData input) {
        final BuddyRating rating = new BuddyRating(input.getRaterId(), input.getRateeId(), input.getEventId(),
                input.feedback(), clock.instant());
        if (!dataAccess.saveIfEligible(rating)) {
            throw new IllegalArgumentException("You can only rate someone from a shared event that has started.");
        }
        String message = "Rating saved.";
        if (!rating.getFeedback().hasMet()) {
            message = "Recorded that you did not meet.";
        }
        return new RateBuddyOutputData(rating.getRateeId(), rating.getEventId(), rating.getFeedback(), message);
    }
}
