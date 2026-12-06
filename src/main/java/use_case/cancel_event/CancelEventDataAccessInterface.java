package use_case.cancel_event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for cancelling an event (ISP).
 *
 * <p>Implementations (both SQLite and InMemory) MUST make
 * {@link #cancelAtomically(String, Instant)} one atomic step, like joining (LSP). Otherwise a
 * student could join between the check and the change and miss the notice, or two cancellations
 * could both succeed and notify the same students twice.
 */
public interface CancelEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Cancels an event in one atomic step.
     *
     * <p>Inside that step the stored event is read again. A missing event gives
     * {@code EVENT_NOT_FOUND}, a cancelled one gives {@code ALREADY_CANCELLED} and one that has
     * started at {@code now} gives {@code ALREADY_STARTED}. Otherwise the event is marked cancelled,
     * which also closes joining, and the result is {@code CANCELLED} with the cancelled event as
     * saved and everyone who had joined at that moment. Participations are kept so the record of who
     * joined stays. Only the call that returns {@code CANCELLED} changed the event.
     *
     * @param eventId target event ID
     * @param now current instant from the injected clock
     * @return the outcome, the event as stored in that step and, for {@code CANCELLED}, the IDs of
     *     the students who had joined
     */
    CancelAttemptResult cancelAtomically(String eventId, Instant now);

    /**
     * Enumerates all outcomes of {@link #cancelAtomically(String, Instant)}.
     */
    enum Outcome {
        CANCELLED,
        ALREADY_CANCELLED,
        ALREADY_STARTED,
        EVENT_NOT_FOUND
    }

    /**
     * Immutable result returned by {@link #cancelAtomically(String, Instant)}.
     */
    final class CancelAttemptResult {

        private final Outcome outcome;
        private final Event event;
        private final List<String> participantIds;

        /**
         * Creates a result.
         *
         * @param outcome what the atomic step decided
         * @param event the event as stored in that step (cancelled for {@code CANCELLED}), or null
         *     for {@code EVENT_NOT_FOUND}
         * @param participantIds students who had joined, for {@code CANCELLED}
         */
        public CancelAttemptResult(Outcome outcome, Event event, List<String> participantIds) {
            this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
            this.event = event;
            this.participantIds = List.copyOf(participantIds);
        }

        public Outcome getOutcome() {
            return outcome;
        }

        public Optional<Event> getEvent() {
            return Optional.ofNullable(event);
        }

        public List<String> getParticipantIds() {
            return participantIds;
        }
    }
}
