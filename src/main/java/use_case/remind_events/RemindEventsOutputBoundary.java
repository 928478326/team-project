package use_case.remind_events;

/** Reports reminder synchronization results. */
public interface RemindEventsOutputBoundary {
    /**
     * Reports completed synchronization.
     * @param userId recipient
     */
    void prepareSuccessView(String userId);

    /**
     * Reports a failed synchronization.
     * @param userId recipient
     * @param errorMessage failure message
     */
    void prepareFailView(String userId, String errorMessage);
}
