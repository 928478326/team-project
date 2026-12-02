package use_case.leave_event;

import java.util.Objects;

/**
 * Immutable input data for leaving a community event.
 */
public final class LeaveEventInputData {

    private final String userId;
    private final String eventId;

    public LeaveEventInputData(String userId, String eventId) {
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
