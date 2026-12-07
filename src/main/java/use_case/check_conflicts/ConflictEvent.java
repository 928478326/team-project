package use_case.check_conflicts;

import java.util.Objects;

import entity.TimeWindow;

/** Event times needed by conflict checking, independent of the community use case. */
public final class ConflictEvent {
    private final String eventId;
    private final String title;
    private final TimeWindow window;

    public ConflictEvent(String eventId, String title, TimeWindow window) {
        this.eventId = Objects.requireNonNull(eventId);
        this.title = Objects.requireNonNull(title);
        this.window = Objects.requireNonNull(window);
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public TimeWindow getWindow() {
        return window;
    }
}
