package use_case.join_event;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for joining an event atomically (ISP).
 * Implementations (both SQLite and InMemory) MUST honor the exact atomic capacity
 * and idempotency contract defined by {@link #joinAtomically(String, String, Instant)} (LSP).
 */
public interface JoinEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Atomically checks existing participation, open-window, and capacity, and inserts
     * a participation row if allowed.
     *
     * @param userId joining user ID
     * @param eventId target event ID
     * @param now current UTC instant from injected {@link java.time.Clock}
     * @return atomic outcome including latest count and original {@code joinedAt} if already joined;
     *         after {@code JOINED} it also holds the event and everyone now going
     */
    JoinAttemptResult joinAtomically(String userId, String eventId, Instant now);

    /**
     * Enumerates all deterministic outcomes of {@link #joinAtomically(String, String, Instant)}.
     */
    enum Outcome {
        JOINED,
        ALREADY_JOINED,
        FULL,
        EVENT_CLOSED,
        EVENT_NOT_FOUND
    }

    /**
     * Immutable result object returned by {@link #joinAtomically(String, String, Instant)}.
     */
    final class JoinAttemptResult {

        private final Outcome outcome;
        private final int joinedCount;
        private final int capacity;
        private final Instant joinedAt;
        private final Event event;
        private final List<String> participantIds;

        /**
         * Creates a result for an attempt that did not add the student.
         *
         * @param outcome what the atomic step decided
         * @param joinedCount students going
         * @param capacity event capacity
         * @param joinedAt when the student first joined, or null if they had not
         */
        public JoinAttemptResult(Outcome outcome, int joinedCount, int capacity, Instant joinedAt) {
            this(outcome, joinedCount, capacity, joinedAt, null, List.of());
        }

        /**
         * Creates a result for an attempt that added the student.
         *
         * @param outcome what the atomic step decided
         * @param joinedCount students going, including the one who joined
         * @param capacity event capacity
         * @param joinedAt when the student joined
         * @param event the event as stored in that step
         * @param participantIds everyone going after the join, earliest first
         */
        public JoinAttemptResult(Outcome outcome, int joinedCount, int capacity, Instant joinedAt, Event event,
                                 List<String> participantIds) {
            this.outcome = outcome;
            this.joinedCount = joinedCount;
            this.capacity = capacity;
            this.joinedAt = joinedAt;
            this.event = event;
            this.participantIds = List.copyOf(participantIds);
        }

        public Outcome getOutcome() {
            return outcome;
        }

        public int getJoinedCount() {
            return joinedCount;
        }

        public int getCapacity() {
            return capacity;
        }

        public Instant getJoinedAt() {
            return joinedAt;
        }

        public Optional<Event> getEvent() {
            return Optional.ofNullable(event);
        }

        public List<String> getParticipantIds() {
            return participantIds;
        }
    }
}
