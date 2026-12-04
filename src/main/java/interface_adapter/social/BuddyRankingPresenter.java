package interface_adapter.social;

import java.util.List;
import java.util.stream.Collectors;

import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Keeps the shared ranker's ordering for a single atomic introduction round. */
public final class BuddyRankingPresenter implements RankCandidatesOutputBoundary {
    private List<String> ids = List.of();

    @Override
    public void present(List<RankedCandidate> candidates) {
        ids = candidates.stream().map(RankedCandidate::getId).collect(Collectors.toUnmodifiableList());
    }

    public List<String> getIds() {
        return ids;
    }
}
