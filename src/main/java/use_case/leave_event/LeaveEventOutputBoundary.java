package use_case.leave_event;

/**
 * Output boundary for leaving a community event.
 */
public interface LeaveEventOutputBoundary {

    /**
     * Presents a successful leave.
     *
     * @param outputData the event the student left and a confirmation message
     */
    void prepareSuccessView(LeaveEventOutputData outputData);

    /**
     * Presents a failure such as an unknown, started or cancelled event.
     *
     * @param errorMessage user-facing error message
     */
    void prepareFailView(String errorMessage);
}
