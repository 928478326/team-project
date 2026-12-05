package use_case.check_conflicts;

import java.util.List;
import java.util.Optional;

/** Read-only event port owned by the conflict use case. */
public interface ConflictEventSource {
    /**
     * Reads the target activity.
     * @param eventId selected activity ID
     * @return target, if it still exists
     */
    Optional<ConflictEvent> findTarget(String eventId);

    /**
     * Supplies only activities joined by this account that could collide with the target.
     * Implementations with full intervals must include activities starting before the target.
     * @param userId active account ID
     * @param target proposed activity
     * @return candidate activities
     */
    List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target);
}
