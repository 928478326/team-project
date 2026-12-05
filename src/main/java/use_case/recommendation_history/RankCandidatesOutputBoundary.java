package use_case.recommendation_history;

import java.util.List;

/** Receives presentation-ready IDs and scores, ordered from highest to lowest. */
@FunctionalInterface
public interface RankCandidatesOutputBoundary {
    /**
     * Presents one snapshot of eligible recommendations.
     * @param candidates scores for this request in display order
     */
    void present(List<RankedCandidate> candidates);
}
