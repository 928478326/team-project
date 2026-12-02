package use_case.cancel_event;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import entity.Event;

/**
 * Interactor implementing the Cancel Event use case.
 *
 * <p>Only the organizer can cancel, and only before the event starts. The event is kept and marked
 * as cancelled, so it disappears from browsing, joining and calendars, and every participant is
 * told about it.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class CancelEventInteractor implements CancelEventInputBoundary {

    private static final String NOT_FOUND = "This event no longer exists.";

    private final CancelEventDataAccessInterface dataAccess;
    private final CancelEventOutputBoundary outputBoundary;
    private final CancelEventNotifier notifier;
    private final Clock clock;

    public CancelEventInteractor(
            CancelEventDataAccessInterface dataAccess,
            CancelEventOutputBoundary outputBoundary,
            CancelEventNotifier notifier,
            Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.notifier = Objects.requireNonNull(notifier, "notifier must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(CancelEventInputData inputData) {
        if (inputData.getUserId().isEmpty()) {
            outputBoundary.prepareFailView("Sign in before cancelling an event.");
        }
        else if (inputData.getEventId().isEmpty()) {
            outputBoundary.prepareFailView("Choose an event to cancel.");
        }
        else {
            cancel(inputData.getUserId(), inputData.getEventId());
        }
    }

    private void cancel(String userId, String eventId) {
        try {
            final Optional<Event> event = dataAccess.findEventById(eventId);
            final String problem = event.map(found -> check(found, userId)).orElse(NOT_FOUND);
            if (problem.isEmpty()) {
                apply(event.get());
            }
            else {
                outputBoundary.prepareFailView(problem);
            }
        }
        catch (IllegalStateException ex) {
            outputBoundary.prepareFailView("Could not cancel the event. Please try again.");
        }
    }

    /**
     * Checks who is asking and whether the event can still be cancelled.
     *
     * @param event event to cancel
     * @param userId student asking to cancel
     * @return user-facing problem, or an empty string when cancelling is allowed
     */
    private String check(Event event, String userId) {
        final String problem;
        if (!event.isOrganizer(userId)) {
            problem = "Only the organizer can cancel this event.";
        }
        else if (event.isCancelled()) {
            problem = "This event is already cancelled.";
        }
        else if (event.hasStartedAt(clock.instant())) {
            problem = "This event has already started, so it can no longer be cancelled.";
        }
        else {
            problem = "";
        }
        return problem;
    }

    private void apply(Event event) {
        final List<String> participants = dataAccess.findParticipantIds(event.getEventId()).stream()
                .filter(id -> !event.isOrganizer(id))
                .collect(Collectors.toList());
        dataAccess.markCancelled(event.getEventId());
        final Event cancelled = event.cancel();
        notifyParticipants(cancelled, participants);
        outputBoundary.prepareSuccessView(new CancelEventOutputData(
                cancelled.getEventId(),
                cancelled.getTitle(),
                participants.size(),
                "You cancelled " + cancelled.getTitle() + "." + noticeSummary(participants.size())));
    }

    private void notifyParticipants(Event cancelled, List<String> participants) {
        if (!participants.isEmpty()) {
            try {
                notifier.eventCancelled(cancelled, participants);
            }
            catch (IllegalStateException ex) {
                // The event is already cancelled, so a missed notice must not report the change as failed.
            }
        }
    }

    private static String noticeSummary(int participantCount) {
        final String summary;
        if (participantCount == 0) {
            summary = " Nobody had joined yet.";
        }
        else {
            summary = " " + participantCount + " participant(s) will be notified.";
        }
        return summary;
    }
}
