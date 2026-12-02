package use_case.remind_events;

/** Input boundary for reminder synchronization. */
public interface RemindEventsInputBoundary {
    /**
     * Synchronizes the signed-in recipient's reminders.
     * @param inputData recipient request
     */
    void execute(RemindEventsInputData inputData);
}
