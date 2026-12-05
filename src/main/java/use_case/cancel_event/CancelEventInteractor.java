package use_case.cancel_event;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface.CancelAttemptResult;
import use_case.cancel_event.CancelEventDataAccessInterface.Outcome;

/**
 * Interactor implementing the Cancel Event use case.
 *
 * <p>Only the organizer can cancel, and only before the event starts. The event is kept and marked
 * as cancelled, so it disappears from browsing, joining and calendars, and every participant is
 * told about it.
 *
 * <p>The cancellation itself is one atomic storage step
 * ({@link CancelEventDataAccessInterface#cancelAtomically}). The checks here give quick feedback,
 * but the storage step decides: the cancelled event and the participant list come from that step,
 * and only the request that actually cancelled the event sends the notice.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class CancelEventInteractor implements CancelEventInputBoundary {

    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String ALREADY_CANCELLED = "This event is already cancelled.";
    private static final String ALREADY_STARTED =
            "This event has already started, so it can no longer be cancelled.";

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
                apply(eventId);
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
     * Checks who is asking and whether the event, as read, can still be cancelled.
     *
     * @param event event to cancel
     * @param userId student asking to cancel
     * @return user-facing problem, or an empty string when cancelling is allowed
     */
    private String check(Event event, String userId) {
        final String problem;
        if (event.isOrganizer(userId)) {
            problem = problemFor(stateOf(event, clock.instant()));
        }
        else {
            problem = "Only the organizer can cancel this event.";
        }
        return problem;
    }

    /**
     * Cancels the event in storage and reports what that step decided. The notice and the
     * confirmation describe the event as it was cancelled, even if it was edited after it was read.
     *
     * @param eventId event to cancel
     */
    private void apply(String eventId) {
        final CancelAttemptResult result = dataAccess.cancelAtomically(eventId, clock.instant());
        final String problem = problemFor(result.getOutcome());
        if (problem.isEmpty()) {
            final Event cancelled = result.getEvent().orElseThrow();
            final List<String> participants = result.getParticipantIds().stream()
                    .filter(id -> !cancelled.isOrganizer(id))
                    .collect(Collectors.toList());
            announce(cancelled, participants);
        }
        else {
            outputBoundary.prepareFailView(problem);
        }
    }

    private void announce(Event cancelled, List<String> participants) {
        final boolean delivered = notifyParticipants(cancelled, participants);
        int notifiedCount = 0;
        if (delivered) {
            notifiedCount = participants.size();
        }
        outputBoundary.prepareSuccessView(new CancelEventOutputData(
                cancelled.getEventId(),
                cancelled.getTitle(),
                notifiedCount,
                "You cancelled " + cancelled.getTitle() + "."
                        + noticeSummary(participants.size(), delivered)));
    }

    /**
     * Sends the cancellation notice.
     *
     * @param cancelled the cancelled event
     * @param participants students to tell, without the organizer
     * @return false only when there was someone to tell and the notice could not be sent
     */
    private boolean notifyParticipants(Event cancelled, List<String> participants) {
        boolean delivered = true;
        if (!participants.isEmpty()) {
            try {
                notifier.eventCancelled(cancelled, participants);
            }
            catch (IllegalStateException ex) {
                // The event is already cancelled, so a missed notice is reported but does not undo it.
                delivered = false;
            }
        }
        return delivered;
    }

    /**
     * Gives the outcome that cancelling would have now, judged from the event as read.
     *
     * @param event event as read
     * @param now current instant
     * @return {@code CANCELLED} when cancelling looks allowed, otherwise the reason it is not
     */
    private static Outcome stateOf(Event event, Instant now) {
        final Outcome state;
        if (event.isCancelled()) {
            state = Outcome.ALREADY_CANCELLED;
        }
        else if (event.hasStartedAt(now)) {
            state = Outcome.ALREADY_STARTED;
        }
        else {
            state = Outcome.CANCELLED;
        }
        return state;
    }

    private static String problemFor(Outcome outcome) {
        final String problem;
        if (outcome == Outcome.ALREADY_CANCELLED) {
            problem = ALREADY_CANCELLED;
        }
        else if (outcome == Outcome.ALREADY_STARTED) {
            problem = ALREADY_STARTED;
        }
        else if (outcome == Outcome.EVENT_NOT_FOUND) {
            problem = NOT_FOUND;
        }
        else {
            problem = "";
        }
        return problem;
    }

    /**
     * Describes the notice in the organizer's confirmation.
     *
     * @param participantCount students to tell, without the organizer
     * @param delivered whether the notice was sent
     * @return the sentence to append, starting with a space
     */
    private static String noticeSummary(int participantCount, boolean delivered) {
        final String summary;
        if (participantCount == 0) {
            summary = " No other participants to notify.";
        }
        else if (delivered) {
            summary = " " + participantCount + " participant(s) will be notified.";
        }
        else {
            summary = " Could not notify the " + participantCount
                    + " participant(s), so please let them know directly.";
        }
        return summary;
    }
}
