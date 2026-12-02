package use_case.leave_event;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import entity.Event;

/**
 * Interactor implementing the Leave Event use case.
 *
 * <p>A student can leave an event they joined until it starts. Leaving frees the spot at once and
 * tells the organizer. A cancelled event cannot be left because it no longer takes place.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class LeaveEventInteractor implements LeaveEventInputBoundary {

    private static final String NOT_FOUND = "This event no longer exists.";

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
            final Optional<Event> event = dataAccess.findEventById(eventId);
            final String problem = event.map(this::check).orElse(NOT_FOUND);
            if (problem.isEmpty()) {
                removeSpot(userId, event.get());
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
     * Checks the rules that depend only on the event itself.
     *
     * @param event event the student wants to leave
     * @return user-facing problem, or an empty string when leaving is allowed
     */
    private String check(Event event) {
        final String problem;
        if (event.isCancelled()) {
            problem = "This event was cancelled.";
        }
        else if (event.hasStartedAt(clock.instant())) {
            problem = "This event has already started, so you can no longer leave it.";
        }
        else {
            problem = "";
        }
        return problem;
    }

    private void removeSpot(String userId, Event event) {
        if (dataAccess.removeParticipation(userId, event.getEventId())) {
            notifyOrganizer(event, userId);
            outputBoundary.prepareSuccessView(new LeaveEventOutputData(
                    event.getEventId(),
                    event.getTitle(),
                    "You left " + event.getTitle() + ". Your spot is open for someone else."));
        }
        else {
            outputBoundary.prepareFailView("You have not joined this event.");
        }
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
