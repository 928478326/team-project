package use_case.leave_event;

import java.time.Clock;
import java.util.Objects;

import entity.Event;
import use_case.leave_event.LeaveEventDataAccessInterface.LeaveAttemptResult;
import use_case.leave_event.LeaveEventDataAccessInterface.Outcome;

/**
 * Interactor implementing the Leave Event use case.
 *
 * <p>A student can leave an event they joined until it starts. Leaving frees the spot at once and
 * tells the organizer. A cancelled event cannot be left because it no longer takes place.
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
                notifyOrganizer(event, userId);
                outputBoundary.prepareSuccessView(new LeaveEventOutputData(
                        event.getEventId(),
                        event.getTitle(),
                        "You left " + event.getTitle() + ". Your spot is open for someone else."));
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
        else if (outcome == Outcome.EVENT_NOT_FOUND) {
            problem = "This event no longer exists.";
        }
        else {
            problem = "";
        }
        return problem;
    }

    private void notifyOrganizer(Event event, String userId) {
        if (!event.isOrganizer(userId)) {
            try {
                notifier.participantLeft(event, userId);
            }
            catch (IllegalStateException ex) {
                // The spot is already free, so a missed notice must not report the leave as failed.
            }
        }
    }
}
