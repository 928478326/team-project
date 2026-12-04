package use_case.recommendation_history;

import java.time.Instant;

import use_case.recommendation_history.ImpressionInputBoundary.Surface;

/** Stores measured card displays independently of the evidence used for personal ranking. */
@FunctionalInterface
public interface ImpressionGateway {
    /**
     * Atomically retains the earliest observed display time for this account, surface, delivery and candidate.
     * @param actor existing account
     * @param surface surface where the card appeared
     * @param deliveryId validated delivery identifier
     * @param candidateId validated candidate identifier
     * @param shownAt time of the actual display
     */
    void saveImpression(String actor, Surface surface, String deliveryId, String candidateId, Instant shownAt);
}
