package use_case.cancel_event;

import java.util.Objects;

/**
 * Immutable input data for cancelling an event the student organized.
 */
public final class CancelEventInputData {

    private final String userId;
    private final String eventId;

    public CancelEventInputData(String userId, String eventId) {
        this.userId = Objects.toString(userId, "").trim();
        this.eventId = Objects.toString(eventId, "").trim();
    }

    public String getUserId() {
        return userId;
    }

    public String getEventId() {
        return eventId;
    }
}
