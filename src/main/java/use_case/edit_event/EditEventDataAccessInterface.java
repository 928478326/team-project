package use_case.edit_event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for editing an event (ISP).
 *
 * <p>Implementations (both SQLite and InMemory) MUST make {@link #updateAtomically(Event, Instant)}
 * one atomic step, like joining (LSP). Otherwise a student could join after the capacity check and
 * the event would end up with more participants than its new capacity, or two identical saves could
 * both count as a change and notify the participants twice.
 */
public interface EditEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Saves an edit in one atomic step.
     *
     * <p>Inside that step the stored event with {@code edited}'s ID is read again. A missing event
     * gives {@code EVENT_NOT_FOUND}, a cancelled one gives {@code CANCELLED} and one that has started
     * at {@code now} gives {@code ALREADY_STARTED}. If the stored event already has {@code edited}'s
     * details ({@link Event#hasSameDetailsAs(Event)}), nothing is written and the result is
     * {@code UNCHANGED}. If {@code edited}'s capacity is lower than the number of students who joined
     * at that moment, the result is {@code BELOW_JOINED}. Otherwise the stored details are replaced
     * and the result is {@code UPDATED} with everyone who had joined. Only the call that returns
     * {@code UPDATED} changed the event. Every result carries the participant count at that moment.
     *
     * @param edited edited event with the same ID, community and organizer
     * @param now current instant from the injected clock
     * @return the outcome, the participant count and, for {@code UPDATED}, the participant IDs
     */
    EditAttemptResult updateAtomically(Event edited, Instant now);

    /**
     * Enumerates all outcomes of {@link #updateAtomically(Event, Instant)}.
     */
    enum Outcome {
        UPDATED,
        UNCHANGED,
        BELOW_JOINED,
        CANCELLED,
        ALREADY_STARTED,
        EVENT_NOT_FOUND
    }

    /**
     * Immutable result returned by {@link #updateAtomically(Event, Instant)}.
     */
    final class EditAttemptResult {

        private final Outcome outcome;
        private final int joinedCount;
        private final List<String> participantIds;

        public EditAttemptResult(Outcome outcome, int joinedCount, List<String> participantIds) {
            this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
            this.joinedCount = joinedCount;
            this.participantIds = List.copyOf(participantIds);
        }

        public Outcome getOutcome() {
            return outcome;
        }

        public int getJoinedCount() {
            return joinedCount;
        }

        public List<String> getParticipantIds() {
            return participantIds;
        }
    }
}
