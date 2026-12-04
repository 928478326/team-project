package use_case.recommendation_history;

import java.util.Map;

/** Ranks the surface's eligible candidates using one snapshot of the requesting student's activity. */
public interface RankCandidatesInputBoundary {
    /**
     * Delivers the scores and stable order to the output boundary.
     * @param actor signed-in student
     * @param eligible candidates keyed by unique stable ID
     */
    void execute(String actor, Map<String, CandidateInput> eligible);
}
