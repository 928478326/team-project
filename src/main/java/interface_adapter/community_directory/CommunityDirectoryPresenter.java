package interface_adapter.community_directory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import interface_adapter.ViewModel;
import use_case.recommend_communities.CommunitySuggestion;
import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Joins ranked IDs to the original eligible snapshot and publishes plain-text rows. */
public final class CommunityDirectoryPresenter {
    private final ViewModel<CommunityDirectoryState> model;

    public CommunityDirectoryPresenter(ViewModel<CommunityDirectoryState> model) {
        this.model = model;
    }

    RankCandidatesOutputBoundary forRequest(String actor, Map<String, CommunitySuggestion> candidates) {
        return ordered -> present(actor, candidates, ordered);
    }

    private void present(String actor, Map<String, CommunitySuggestion> candidates, List<RankedCandidate> ordered) {
        final List<CommunityDirectoryState.Row> rows = new ArrayList<>();
        for (RankedCandidate ranked : ordered) {
            final CommunitySuggestion candidate = candidates.get(ranked.getId());
            String reason = "Open campus community.";
            if (candidate.isInterest()) {
                reason = "Matches one of your selected interests.";
            }
            else if (ranked.matchesActivityHistory()) {
                reason = "Fits topics you have explored.";
            }
            rows.add(new CommunityDirectoryState.Row(candidate.getId(), candidate.getName(), reason));
        }
        String message = "";
        if (rows.isEmpty()) {
            message = "No communities are available.";
        }
        publish(new CommunityDirectoryState(actor, rows, message));
    }

    void unavailable(String actor) {
        publish(new CommunityDirectoryState(actor, List.of(), "Could not load communities. Please refresh."));
    }

    private void publish(CommunityDirectoryState state) {
        model.setState(state);
        model.firePropertyChanged();
    }
}
