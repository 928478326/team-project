package use_case.recommend_events;

/** Delivers a complete ranked feed or an error for this request. */
public interface RecommendEventsOutputBoundary {
    /**
     * Displays the ordered feed.
     * @param data recommendation result
     */
    void present(RecommendEventsOutputData data);

    /**
     * Displays a failed request.
     * @param message failure reason
     */
    void fail(String message);
}
