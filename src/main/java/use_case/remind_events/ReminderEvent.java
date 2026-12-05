package use_case.remind_events;

import java.time.Instant;
import java.util.Objects;

/** Event metadata needed by the reminder use case. */
public final class ReminderEvent {
    private final String eventId;
    private final String title;
    private final Instant startsAt;

    public ReminderEvent(String eventId, String title, Instant startsAt) {
        this.eventId = Objects.requireNonNull(eventId);
        this.title = Objects.requireNonNull(title);
        this.startsAt = Objects.requireNonNull(startsAt);
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public Instant getStartsAt() {
        return startsAt;
    }
}
