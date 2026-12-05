package use_case.leave_event;

/**
 * Input boundary for leaving a community event.
 */
public interface LeaveEventInputBoundary {

    /**
     * Gives up the student's spot in an event they joined, as long as it has not started.
     *
     * @param inputData student ID and target event ID
     */
    void execute(LeaveEventInputData inputData);
}
