package interface_adapter.social;

import java.util.List;

import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Keeps the shared ranker's ordering for a single atomic introduction round. */
public final class BuddyRankingPresenter implements RankCandidatesOutputBoundary {
    private List<RankedCandidate> ordered = List.of();

    @Override
    public void present(List<RankedCandidate> candidates) {
        ordered = List.copyOf(candidates);
    }

    public List<RankedCandidate> getCandidates() {
        return ordered;
    }
}
