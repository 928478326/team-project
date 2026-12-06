package use_case.recommendation_history;

import entity.ActivityEvidence;

/** Persists qualified visits for one account. */
@FunctionalInterface
public interface QualifiedViewGateway {
    /**
     * Records a qualified event or community visit once per subject and Toronto day.
     * @param actor signed-in account
     * @param view qualified observation
     */
    void recordView(String actor, ActivityEvidence view);
}
