package use_case.leave_event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for leaving an event (ISP).
 *
 * <p>Implementations (both SQLite and InMemory) MUST make
 * {@link #leaveAtomically(String, String, Instant)} one atomic step, like joining (LSP). Otherwise
 * a cancellation saved between the check and the removal would still lose the student's place on
 * the cancelled event and tell the organizer that the student left.
 */
public interface LeaveEventDataAccessInterface {

    /**
     * Removes a student's participation in one atomic step.
     *
     * <p>Inside that step the stored event is read. A missing event gives {@code EVENT_NOT_FOUND},
     * a cancelled one gives {@code CANCELLED} and one that has started at {@code now} gives
     * {@code ALREADY_STARTED}; in those cases the participation is kept. A student who had not
     * joined gives {@code NOT_JOINED}, and the organizer gives {@code ORGANIZER} because they host
     * the event and can only cancel it. Otherwise the participation is removed, so the spot can be
     * taken right away, and the result is {@code LEFT}.
     *
     * @param userId student leaving the event
     * @param eventId target event ID
     * @param now current instant from the injected clock
     * @return the outcome, the event as stored in that step and, after {@code LEFT}, everyone still going
     */
    LeaveAttemptResult leaveAtomically(String userId, String eventId, Instant now);

    /**
     * Enumerates all outcomes of {@link #leaveAtomically(String, String, Instant)}.
     */
    enum Outcome {
        LEFT,
        NOT_JOINED,
        CANCELLED,
        ALREADY_STARTED,
        ORGANIZER,
        EVENT_NOT_FOUND
    }

    /**
     * Immutable result returned by {@link #leaveAtomically(String, String, Instant)}.
     */
    final class LeaveAttemptResult {

        private final Outcome outcome;
        private final Event event;
        private final List<String> participantIds;

        /**
         * Creates a result.
         *
         * @param outcome what the atomic step decided
         * @param event the event as stored in that step, or null for {@code EVENT_NOT_FOUND}
         * @param participantIds everyone still going after {@code LEFT}, earliest first; otherwise empty
         */
        public LeaveAttemptResult(Outcome outcome, Event event, List<String> participantIds) {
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
