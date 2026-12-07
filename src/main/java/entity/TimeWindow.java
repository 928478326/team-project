package entity;

import java.time.Instant;
import java.util.Objects;

/** A known half-open interval or a start-only event when its end is unknown. */
public final class TimeWindow {
    private final Instant start;
    private final Instant end;

    /**
     * Creates a time window without inventing an end time.
     * @param start known start instant
     * @param end exclusive end, or null if unknown
     * @throws IllegalArgumentException if a supplied end is not after the start
     */
    public TimeWindow(Instant start, Instant end) {
        this.start = Objects.requireNonNull(start);
        if (end != null && !end.isAfter(start)) {
            throw new IllegalArgumentException("End must be after start.");
        }
        this.end = end;
    }

    public Instant getStart() {
        return start;
    }

    public Instant getEnd() {
        return end;
    }

    /**
     * Checks for a collision supported by the known times, not an estimated duration.
     * @param other another known interval or start-only event
     * @return true if the known portions intersect
     */
    public boolean overlaps(TimeWindow other) {
        final boolean collision;
        if (end == null && other.end == null) {
            collision = start.equals(other.start);
        }
        else if (end == null) {
            collision = other.contains(start);
        }
        else if (other.end == null) {
            collision = contains(other.start);
        }
        else {
            collision = start.isBefore(other.end) && other.start.isBefore(end);
        }
        return collision;
    }

    private boolean contains(Instant instant) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }
}
