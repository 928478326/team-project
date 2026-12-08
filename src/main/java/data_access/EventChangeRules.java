package data_access;

import java.time.Instant;

import entity.Event;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface;

/**
 * Decides edit and cancel outcomes from an event as stored.
 *
 * <p>Both event stores call these rules inside their atomic step and only then write, so the
 * InMemory and SQLite stores give the same outcome for the same stored state (LSP).
 */
public final class EventChangeRules {

    private EventChangeRules() {
    }

    /**
     * Decides whether an edit may be saved.
     *
     * @param stored event as stored, or null if it does not exist
     * @param edited event with the new details
     * @param joinedCount number of students who joined
     * @param now current instant
     * @return the outcome; only {@code UPDATED} allows writing the new details
     */
    public static EditEventDataAccessInterface.Outcome edit(Event stored, Event edited, int joinedCount,
            Instant now) {
        final EditEventDataAccessInterface.Outcome outcome;
        if (stored == null) {
            outcome = EditEventDataAccessInterface.Outcome.EVENT_NOT_FOUND;
        }
        else if (stored.isCancelled()) {
            outcome = EditEventDataAccessInterface.Outcome.CANCELLED;
        }
        else if (stored.hasStartedAt(now)) {
            outcome = EditEventDataAccessInterface.Outcome.ALREADY_STARTED;
        }
        else if (!edited.getStartsAt().isAfter(now)) {
            outcome = EditEventDataAccessInterface.Outcome.START_NOT_IN_FUTURE;
        }
        else if (stored.hasSameDetailsAs(edited)) {
            outcome = EditEventDataAccessInterface.Outcome.UNCHANGED;
        }
        else if (edited.getCapacity() < joinedCount) {
            outcome = EditEventDataAccessInterface.Outcome.BELOW_JOINED;
        }
        else {
            outcome = EditEventDataAccessInterface.Outcome.UPDATED;
        }
        return outcome;
    }

    /**
     * Decides whether an event may be cancelled.
     *
     * @param stored event as stored, or null if it does not exist
     * @param now current instant
     * @return the outcome; only {@code CANCELLED} allows marking the event cancelled
     */
    public static CancelEventDataAccessInterface.Outcome cancel(Event stored, Instant now) {
        final CancelEventDataAccessInterface.Outcome outcome;
        if (stored == null) {
            outcome = CancelEventDataAccessInterface.Outcome.EVENT_NOT_FOUND;
        }
        else if (stored.isCancelled()) {
            outcome = CancelEventDataAccessInterface.Outcome.ALREADY_CANCELLED;
        }
        else if (stored.hasStartedAt(now)) {
            outcome = CancelEventDataAccessInterface.Outcome.ALREADY_STARTED;
        }
        else {
            outcome = CancelEventDataAccessInterface.Outcome.CANCELLED;
        }
        return outcome;
    }
}
