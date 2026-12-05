package use_case.cancel_event;

/**
 * Immutable output data for cancelling an event.
 */
public final class CancelEventOutputData {

    private final String eventId;
    private final String title;
    private final int notifiedCount;
    private final String message;

    public CancelEventOutputData(String eventId, String title, int notifiedCount, String message) {
        this.eventId = eventId;
        this.title = title;
        this.notifiedCount = notifiedCount;
        this.message = message;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public int getNotifiedCount() {
        return notifiedCount;
    }

    public String getMessage() {
        return message;
    }
}
