package use_case.edit_event;

import java.time.Instant;

/**
 * Immutable output data for editing an event.
 */
public final class EditEventOutputData {

    private final String eventId;
    private final String title;
    private final int capacity;
    private final Instant startsAt;
    private final int notifiedCount;
    private final String message;

    public EditEventOutputData(
            String eventId,
            String title,
            int capacity,
            Instant startsAt,
            int notifiedCount,
            String message) {
        this.eventId = eventId;
        this.title = title;
        this.capacity = capacity;
        this.startsAt = startsAt;
        this.notifiedCount = notifiedCount;
        this.message = message;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public int getCapacity() {
        return capacity;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public int getNotifiedCount() {
        return notifiedCount;
    }

    public String getMessage() {
        return message;
    }
}
