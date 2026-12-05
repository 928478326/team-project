package use_case.cancel_event;

/**
 * Input boundary for cancelling an event the student organized.
 */
public interface CancelEventInputBoundary {

    /**
     * Cancels the event if the student organized it and it has not started.
     *
     * @param inputData organizer ID and target event ID
     */
    void execute(CancelEventInputData inputData);
}
