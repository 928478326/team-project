package entity;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Domain entity representing a community event invitation with a participant capacity limit.
 *
 * <p>An event is immutable. Cancelling or editing it returns a new {@code Event} with the same ID,
 * community and organizer, so every feature that reads events sees one consistent rule set.
 */
public final class Event {

    /** Minimum allowed participant capacity for any event. */
    public static final int MIN_CAPACITY = 1;
    /**
     * Minimum capacity when an event is published or edited. The organizer takes one spot, so an
     * event needs room for at least one more student. Older events may still hold capacity 1.
     */
    public static final int MIN_NEW_CAPACITY = 2;
    /** Maximum allowed participant capacity for MVP events. */
    public static final int MAX_CAPACITY = 100;
    /** Longest an event can last. */
    public static final Duration MAX_DURATION = Duration.ofHours(24);
    /** How long an event lasts when no end was chosen, as for events published before ends existed. */
    public static final Duration DEFAULT_DURATION = Duration.ofHours(1);
    private static final String NOW_REQUIRED = "now must not be null";

    private final String eventId;
    private final String communityId;
    private final String creatorId;
    private final String title;
    private final String description;
    private final int capacity;
    private final Instant startsAt;
    private final Instant endsAt;
    private final boolean cancelled;

    /**
     * Constructs an immutable {@code Event} and enforces core invariants. The event ends
     * {@link #DEFAULT_DURATION} after it starts; {@link #endingAt(Instant)} sets another end.
     *
     * @param eventId unique event ID (non-blank)
     * @param communityId community ID this event belongs to (non-blank)
     * @param creatorId user ID of the creator (non-blank)
     * @param title event title (non-blank)
     * @param description optional event description
     * @param capacity maximum number of participants ({@value #MIN_CAPACITY}..{@value #MAX_CAPACITY})
     * @param startsAt UTC instant when the event begins (non-null)
     * @throws IllegalArgumentException if a required field or capacity is invalid
     */
    public Event(
            String eventId,
            String communityId,
            String creatorId,
            String title,
            String description,
            int capacity,
            Instant startsAt) {
        this.eventId = requireNonBlank(eventId, "eventId");
        this.communityId = requireNonBlank(communityId, "communityId").toLowerCase(Locale.ROOT);
        this.creatorId = requireNonBlank(creatorId, "creatorId");
        this.title = requireNonBlank(title, "title");
        this.description = Objects.toString(description, "").trim();
        if (capacity < MIN_CAPACITY || capacity > MAX_CAPACITY) {
            throw new IllegalArgumentException(
                    "Event capacity must be between " + MIN_CAPACITY + " and " + MAX_CAPACITY + ".");
        }
        this.capacity = capacity;
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt must not be null");
        this.endsAt = startsAt.plus(DEFAULT_DURATION);
        this.cancelled = false;
    }

    /**
     * Copies {@code source} with the given cancellation state and end.
     *
     * @param source event whose fields are copied
     * @param cancelled whether the copy is cancelled
     * @param endsAt end of the copy, already checked against the start
     */
    private Event(Event source, boolean cancelled, Instant endsAt) {
        this.eventId = source.eventId;
        this.communityId = source.communityId;
        this.creatorId = source.creatorId;
        this.title = source.title;
        this.description = source.description;
        this.capacity = source.capacity;
        this.startsAt = source.startsAt;
        this.endsAt = endsAt;
        this.cancelled = cancelled;
    }

    /**
     * Returns a cancelled copy of this event. Every other field stays the same.
     *
     * @return this event marked as cancelled
     */
    public Event cancel() {
        return new Event(this, true, endsAt);
    }

    /**
     * Returns a copy that ends at {@code newEndsAt}. Every other field stays the same.
     *
     * @param newEndsAt end instant: after the start and at most {@link #MAX_DURATION} later
     * @return this event with the new end
     * @throws IllegalArgumentException if the end is not after the start or is too late
     */
    public Event endingAt(Instant newEndsAt) {
        Objects.requireNonNull(newEndsAt, "endsAt must not be null");
        if (!newEndsAt.isAfter(startsAt) || newEndsAt.isAfter(startsAt.plus(MAX_DURATION))) {
            throw new IllegalArgumentException("An event must end after it starts and last at most "
                    + MAX_DURATION.toHours() + " hours.");
        }
        return new Event(this, cancelled, newEndsAt);
    }

    /**
     * Returns a copy with new organizer-editable details. The ID, community, organizer and
     * cancellation state stay the same, and the usual title, capacity and end rules apply.
     *
     * @param newTitle new title (non-blank)
     * @param newDescription new optional description
     * @param newCapacity new capacity ({@value #MIN_CAPACITY}..{@value #MAX_CAPACITY})
     * @param newStartsAt new start instant (non-null)
     * @param newEndsAt new end instant, as {@link #endingAt(Instant)} requires
     * @return the edited event
     * @throws IllegalArgumentException if the title, capacity or end is invalid
     */
    public Event withDetails(String newTitle, String newDescription, int newCapacity, Instant newStartsAt,
                             Instant newEndsAt) {
        final Event edited = new Event(eventId, communityId, creatorId, newTitle, newDescription, newCapacity,
                newStartsAt).endingAt(newEndsAt);
        return new Event(edited, cancelled, edited.endsAt);
    }

    /**
     * Checks whether {@code other} has the same organizer-editable details: title, description,
     * capacity, start and end. The ID, community, organizer and cancellation state are not compared.
     *
     * @param other event to compare with (non-null)
     * @return {@code true} if saving {@code other} over this event would change nothing a student sees
     */
    public boolean hasSameDetailsAs(Event other) {
        return title.equals(other.title)
                && description.equals(other.description)
                && capacity == other.capacity
                && startsAt.equals(other.startsAt)
                && endsAt.equals(other.endsAt);
    }

    /**
     * Checks whether the event is still open for joining at {@code now}.
     * Joining closes strictly at the event start instant, and a cancelled event is never open.
     *
     * @param now current instant (non-null)
     * @return {@code true} if the event is not cancelled and {@code now} is strictly before {@code startsAt}
     */
    public boolean isOpenAt(Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        return !cancelled && now.isBefore(startsAt);
    }

    /**
     * Checks whether the event has started at {@code now}. Leaving, editing and cancelling all
     * close at the start instant.
     *
     * @param now current instant (non-null)
     * @return {@code true} if {@code now} is at or after {@code startsAt}
     */
    public boolean hasStartedAt(Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        return !now.isBefore(startsAt);
    }

    /**
     * Checks whether the event is over at {@code now}. Ratings and feedback open at the end instant.
     *
     * @param now current instant (non-null)
     * @return {@code true} if {@code now} is at or after {@code endsAt}
     */
    public boolean hasEndedAt(Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        return !now.isBefore(endsAt);
    }

    /**
     * Checks whether {@code userId} is the student who organized this event.
     *
     * @param userId user ID to check
     * @return {@code true} if {@code userId} created the event
     */
    public boolean isOrganizer(String userId) {
        return creatorId.equals(userId);
    }

    /**
     * Lists who hears that a student joined or left: the organizer and everyone going, each once,
     * without the student who joined or left.
     *
     * @param participantIds students going after the change, in the order to notify them
     * @param actorId student who joined or left
     * @return the organizer first, then the others in the given order
     */
    public List<String> noticeRecipients(Collection<String> participantIds, String actorId) {
        final Set<String> recipients = new LinkedHashSet<>();
        recipients.add(creatorId);
        recipients.addAll(participantIds);
        recipients.remove(actorId);
        return List.copyOf(recipients);
    }

    /**
     * Checks whether another participant can still join given {@code currentJoinedCount}.
     *
     * @param currentJoinedCount number of participants currently enrolled
     * @return {@code true} if {@code currentJoinedCount < capacity}
     */
    public boolean hasRemainingSeat(int currentJoinedCount) {
        return currentJoinedCount < capacity;
    }

    public String getEventId() {
        return eventId;
    }

    public String getCommunityId() {
        return communityId;
    }

    public String getCreatorId() {
        return creatorId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getCapacity() {
        return capacity;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
