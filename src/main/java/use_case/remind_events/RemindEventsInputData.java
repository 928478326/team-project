package use_case.remind_events;

import java.util.Objects;

/** Request to synchronize reminders for one account. */
public final class RemindEventsInputData {
    private final String userId;

    public RemindEventsInputData(String userId) {
        this.userId = Objects.toString(userId, "").trim();
    }

    public String getUserId() {
        return userId;
    }
}
