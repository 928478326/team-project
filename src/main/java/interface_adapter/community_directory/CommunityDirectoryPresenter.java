package interface_adapter.community_directory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import interface_adapter.ViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.intent_ranking.IntentOption;
import use_case.intent_ranking.TwoStageRanking.Surface;
import use_case.recommend_communities.CommunitySuggestion;
import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Joins ranked IDs to the original eligible snapshot and publishes plain-text rows. */
public final class CommunityDirectoryPresenter {
    private final ViewModel<CommunityDirectoryState> model;

    private final IntentRefinement refinement;
    private final Supplier<Map<String, String>> activityEvidence;

    public CommunityDirectoryPresenter(ViewModel<CommunityDirectoryState> model, IntentRefinement refinement,
            Supplier<Map<String, String>> activityEvidence) {
        this.refinement = refinement;
        this.activityEvidence = activityEvidence;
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
        final var local = new CommunityDirectoryState(actor, rows, message);
        publish(local);
        if (!rows.isEmpty()) {
            refine(local, ordered);
        }
    }

    private void refine(CommunityDirectoryState local, List<RankedCandidate> ordered) {
        final var rows = local.getRows();
        refinement.submit(local.getActor(), (policy, intent) -> {
            final var evidence = activityEvidence.get();
            return policy.refine(Surface.COMMUNITY, intent, options(rows, ordered, evidence))
                    .filter(result -> evidence.equals(activityEvidence.get()));
        }, result -> {
            if (model.getState() == local) {
                publishRefined(local, result);
            }
        });
    }

    private static List<IntentOption<CommunityDirectoryState.Row>> options(List<CommunityDirectoryState.Row> rows,
            List<RankedCandidate> ordered, Map<String, String> evidence) {
        final List<IntentOption<CommunityDirectoryState.Row>> result = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            final var row = rows.get(index);
            result.add(new IntentOption<>(row, ordered.get(index).getPoints(), evidence.getOrDefault(row.getId(), "")));
        }
        return result;
    }

    private void publishRefined(CommunityDirectoryState local, List<IntentOption<CommunityDirectoryState.Row>> result) {
        final List<CommunityDirectoryState.Row> refined = new ArrayList<>();
        for (var option : result) {
            final var row = option.getItem();
            refined.add(new CommunityDirectoryState.Row(row.getId(), row.getName(),
                    (row.getReason() + " " + option.getReason()).strip()));
        }
        model.setState(new CommunityDirectoryState(local.getActor(), refined, local.getMessage()));
        model.firePropertyChanged(CommunityDirectoryState.REFINED);
    }

    void unavailable(String actor) {
        publish(new CommunityDirectoryState(actor, List.of(), "Could not load communities. Please refresh."));
    }

    private void publish(CommunityDirectoryState state) {
        model.setState(state);
        model.firePropertyChanged();
    }
}
