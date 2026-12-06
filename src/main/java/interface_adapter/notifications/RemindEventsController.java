package interface_adapter.notifications;

import java.util.Objects;

import use_case.remind_events.RemindEventsInputBoundary;
import use_case.remind_events.RemindEventsInputData;

/** Converts reminder refresh actions into input requests. */
public final class RemindEventsController {
    private final RemindEventsInputBoundary interactor;

    public RemindEventsController(RemindEventsInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /**
     * Synchronizes reminders for the active account supplied by the view.
     * @param userId active account ID
     */
    public void execute(String userId) {
        interactor.execute(new RemindEventsInputData(userId));
    }
}
