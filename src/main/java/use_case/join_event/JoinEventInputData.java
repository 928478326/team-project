package use_case.join_event;

import java.util.Objects;

/**
 * Immutable input data for joining a community event.
 */
public final class JoinEventInputData {

    private final String userId;
    private final String eventId;

    public JoinEventInputData(String userId, String eventId) {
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
