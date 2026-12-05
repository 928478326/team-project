package use_case.leave_event;

/**
 * Immutable output data for leaving an event.
 */
public final class LeaveEventOutputData {

    private final String eventId;
    private final String title;
    private final String message;

    public LeaveEventOutputData(String eventId, String title, String message) {
        this.eventId = eventId;
        this.title = title;
        this.message = message;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }
}
