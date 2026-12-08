package use_case.leave_event;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import entity.Event;
import use_case.leave_event.LeaveEventDataAccessInterface.LeaveAttemptResult;
import use_case.leave_event.LeaveEventDataAccessInterface.Outcome;

/**
 * Interactor implementing the Leave Event use case.
 *
 * <p>A student can leave an event they joined until it starts. The organizer cannot leave their own
 * event; they cancel it instead. Leaving frees the spot at once and tells the organizer and everyone
 * still going. If that notice cannot be sent, the student still leaves and is asked to tell them
 * directly. A cancelled event cannot be left because it no longer takes place.
 *
 * <p>Whether the student may leave is decided by one atomic storage step
 * ({@link LeaveEventDataAccessInterface#leaveAtomically}). A cancellation saved at the same moment
 * either keeps the student on the roster or comes after they left.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class LeaveEventInteractor implements LeaveEventInputBoundary {

    private final LeaveEventDataAccessInterface dataAccess;
    private final LeaveEventOutputBoundary outputBoundary;
    private final LeaveEventNotifier notifier;
    private final Clock clock;

    public LeaveEventInteractor(
            LeaveEventDataAccessInterface dataAccess,
            LeaveEventOutputBoundary outputBoundary,
            LeaveEventNotifier notifier,
            Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.notifier = Objects.requireNonNull(notifier, "notifier must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(LeaveEventInputData inputData) {
        if (inputData.getUserId().isEmpty()) {
            outputBoundary.prepareFailView("Sign in before leaving an event.");
        }
        else if (inputData.getEventId().isEmpty()) {
            outputBoundary.prepareFailView("Choose an event to leave.");
        }
        else {
            leave(inputData.getUserId(), inputData.getEventId());
        }
    }

    private void leave(String userId, String eventId) {
        try {
            final LeaveAttemptResult result = dataAccess.leaveAtomically(userId, eventId, clock.instant());
            final String problem = problemFor(result.getOutcome());
            if (problem.isEmpty()) {
                final Event event = result.getEvent().orElseThrow();
                final boolean delivered = tellOthers(event, userId, result.getParticipantIds());
                outputBoundary.prepareSuccessView(new LeaveEventOutputData(
                        event.getEventId(),
                        event.getTitle(),
                        "You left " + event.getTitle() + ". Your spot is open for someone else."
                                + noticeSummary(delivered)));
            }
            else {
                outputBoundary.prepareFailView(problem);
            }
        }
        catch (IllegalStateException ex) {
            outputBoundary.prepareFailView("Could not leave the event. Please try again.");
        }
    }

    /**
     * Turns the outcome of the atomic storage step into a message for the student.
     *
     * @param outcome what the storage step decided
     * @return user-facing problem, or an empty string when the student left
     */
    private static String problemFor(Outcome outcome) {
        final String problem;
        if (outcome == Outcome.CANCELLED) {
            problem = "This event was cancelled.";
        }
        else if (outcome == Outcome.ALREADY_STARTED) {
            problem = "This event has already started, so you can no longer leave it.";
        }
        else if (outcome == Outcome.NOT_JOINED) {
            problem = "You have not joined this event.";
        }
        else if (outcome == Outcome.ORGANIZER) {
            problem = "You are organizing this event, so you cannot leave it. Cancel the event instead.";
        }
        else if (outcome == Outcome.EVENT_NOT_FOUND) {
            problem = "This event no longer exists.";
        }
        else {
            problem = "";
        }
        return problem;
    }

    /**
     * Tells the organizer and everyone still going that the student left.
     *
     * @param event the event as stored when the student left
     * @param userId student who left
     * @param remaining everyone still going
     * @return false when the notice could not be sent
     */
    private boolean tellOthers(Event event, String userId, List<String> remaining) {
        boolean delivered = true;
        try {
            notifier.participantLeft(event, userId, event.noticeRecipients(remaining, userId));
        }
        catch (IllegalStateException ex) {
            // The spot is already free, so a missed notice is reported but does not undo the leave.
            delivered = false;
        }
        return delivered;
    }

    /**
     * Describes a missed notice in the student's confirmation.
     *
     * @param delivered whether the others were told
     * @return the sentence to append, starting with a space, or an empty string
     */
    private static String noticeSummary(boolean delivered) {
        final String summary;
        if (delivered) {
            summary = "";
        }
        else {
            summary = " Could not notify the others going, so please let them know directly.";
        }
        return summary;
    }
}
