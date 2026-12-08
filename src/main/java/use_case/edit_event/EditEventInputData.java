package use_case.edit_event;

import java.util.Objects;

/**
 * Immutable input data for editing an event, using the same raw fields as the publish form.
 */
public final class EditEventInputData {

    private final String userId;
    private final String eventId;
    private final String title;
    private final String description;
    private final String capacityText;
    private final String startsAtLocalText;
    private final String endsAtLocalText;

    public EditEventInputData(
            String userId,
            String eventId,
            String title,
            String description,
            String capacityText,
            String startsAtLocalText,
            String endsAtLocalText) {
        this.userId = Objects.toString(userId, "").trim();
        this.eventId = Objects.toString(eventId, "").trim();
        this.title = Objects.toString(title, "");
        this.description = Objects.toString(description, "");
        this.capacityText = Objects.toString(capacityText, "");
        this.startsAtLocalText = Objects.toString(startsAtLocalText, "");
        this.endsAtLocalText = Objects.toString(endsAtLocalText, "");
    }

    public String getUserId() {
        return userId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCapacityText() {
        return capacityText;
    }

    public String getStartsAtLocalText() {
        return startsAtLocalText;
    }

    public String getEndsAtLocalText() {
        return endsAtLocalText;
    }
}
