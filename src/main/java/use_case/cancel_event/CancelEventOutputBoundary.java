package use_case.cancel_event;

/**
 * Output boundary for cancelling an event.
 */
public interface CancelEventOutputBoundary {

    /**
     * Presents a successful cancellation.
     *
     * @param outputData the cancelled event and how many participants are notified
     */
    void prepareSuccessView(CancelEventOutputData outputData);

    /**
     * Presents a failure such as a student who is not the organizer or an event that started.
     *
     * @param errorMessage user-facing error message
     */
    void prepareFailView(String errorMessage);
}
