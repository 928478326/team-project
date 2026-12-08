package view;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import interface_adapter.community.CommunityEventsState.EventRow;

/** The text an organizer typed into the edit dialog. The edit use case checks every field. */
final class EventEditFields {
    /** Same format the publish form uses; the edit use case reads it in Toronto time. */
    static final DateTimeFormatter START_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("America/Toronto"));

    private final String title;
    private final String description;
    private final String capacity;
    private final String startsAt;
    private final String endsAt;

    EventEditFields(String title, String description, String capacity, String startsAt, String endsAt) {
        this.title = title;
        this.description = description;
        this.capacity = capacity;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    /**
     * Fills the dialog with the activity's current details.
     *
     * @param row activity being edited
     * @return the current details as text
     */
    static EventEditFields of(EventRow row) {
        return new EventEditFields(row.getTitle(), row.getDescription(), String.valueOf(row.getCapacity()),
                START_FORMAT.format(row.getStartsAt()), START_FORMAT.format(row.getEndsAt()));
    }

    String getTitle() {
        return title;
    }

    String getDescription() {
        return description;
    }

    String getCapacity() {
        return capacity;
    }

    String getStartsAt() {
        return startsAt;
    }

    String getEndsAt() {
        return endsAt;
    }
}
