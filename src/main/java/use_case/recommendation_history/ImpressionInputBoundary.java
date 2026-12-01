package use_case.recommendation_history;

/** Receives a recommendation impression when its card is actually visible to the signed-in student. */
public interface ImpressionInputBoundary {
    /** The kind of recommendation the student saw. */
    enum Surface {
        EVENT, BUDDY, COMMUNITY
    }

    /**
     * Counts one visible candidate per delivery. Redraws and retries reuse the same IDs.
     * @param actor signed-in account
     * @param surface recommendation surface showing the card
     * @param deliveryId stable ID for this delivery of recommendations
     * @param candidateId stable ID of the visible candidate
     */
    default void recordShown(String actor, Surface surface, String deliveryId, String candidateId) {
        prepareShown(actor, surface, deliveryId, candidateId).run();
    }

    /**
     * Captures the display time immediately so a failed write can be retried with its original timestamp.
     * @param actor signed-in account
     * @param surface recommendation surface showing the card
     * @param deliveryId stable ID for this delivery of recommendations
     * @param candidateId stable ID of the visible candidate
     * @return idempotent command for persisting this display
     */
    Runnable prepareShown(String actor, Surface surface, String deliveryId, String candidateId);
}
