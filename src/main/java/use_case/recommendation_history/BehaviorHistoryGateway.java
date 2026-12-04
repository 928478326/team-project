package use_case.recommendation_history;

import java.time.Instant;
import java.util.List;

import entity.ActivityEvidence;

/** Account-scoped activity observations used by the recommendation use cases. */
public interface BehaviorHistoryGateway {
    /**
     * Loads current evidence that was known no later than the supplied instant.
     * @param actor signed-in account
     * @param asOf upper bound for both observed and effective times
     * @return views, registrations and confirmed meetings belonging to this account
     */
    List<ActivityEvidence> history(String actor, Instant asOf);
}
