package use_case.check_conflicts;

import java.util.Objects;

/** Immutable pre-join request. */
public final class CheckConflictsInputData {
    private final String userId;
    private final String eventId;

    public CheckConflictsInputData(String userId, String eventId) {
        this.userId = Objects.toString(userId, "").strip();
        this.eventId = Objects.toString(eventId, "").strip();
    }

    public String getUserId() {
        return userId;
    }

    public String getEventId() {
        return eventId;
    }
}
