package interface_adapter.buddy_rating;

import java.util.Objects;

import use_case.rate_buddy.RateBuddyInputBoundary;
import use_case.rate_buddy.RateBuddyInputData;

/**
 * Controller for submitting or updating a buddy rating.
 *
 * <p><b>Owner: Track C (Course Matching &amp; Buddy Rating Lead)</b>
 */
public final class RateBuddyController {

    private final RateBuddyInputBoundary interactor;

    public RateBuddyController(RateBuddyInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Submits or updates a buddy rating for a shared event.
     *
     * @param raterId logged-in user ID
     * @param rateeId rated buddy user ID
     * @param eventId shared event ID
     * @param score 1..5 satisfaction score
     * @param wouldMeetAgain whether the rater wants to hang out again
     * @param comment optional short comment
     */
    public void execute(
            String raterId,
            String rateeId,
            String eventId,
            int score,
            boolean wouldMeetAgain,
            String comment) {
        interactor.execute(
                new RateBuddyInputData(raterId, rateeId, eventId, score, wouldMeetAgain, comment));
    }

    /**
     * Submits attendance and feedback for a single shared meetup.
     * @param raterId signed-in student
     * @param rateeId buddy from the event
     * @param eventId shared event
     * @param answers the student's form choices
     */
    public void execute(String raterId, String rateeId, String eventId, Answers answers) {
        interactor.execute(new RateBuddyInputData(raterId, rateeId, eventId, answers.input));
    }

    /** Plain Swing-facing input to the survey controller. */
    public static final class Answers {
        private final RateBuddyInputData.Answers input;

        public Answers(boolean met, int score, String meetAgain, String focus, String otherFocus, String comment) {
            input = new RateBuddyInputData.Answers(met, score, meetAgain, focus, otherFocus, comment);
        }
    }
}
