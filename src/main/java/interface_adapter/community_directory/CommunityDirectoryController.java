package interface_adapter.community_directory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import use_case.recommend_communities.CommunitySuggestion;
import use_case.recommend_communities.CommunitySuggestionsInputBoundary;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.RankCandidatesInputBoundary;
import use_case.recommendation_history.RankCandidatesOutputBoundary;

/** Coordinates the accessible catalogue and the shared ranker for a single directory delivery. */
public final class CommunityDirectoryController {
    private final CommunitySuggestionsInputBoundary directory;
    private final Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker;
    private final CommunityDirectoryPresenter presenter;

    public CommunityDirectoryController(CommunitySuggestionsInputBoundary directory,
            Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker,
            CommunityDirectoryPresenter presenter) {
        this.directory = directory;
        this.ranker = ranker;
        this.presenter = presenter;
    }

    /**
     * Loads and ranks the communities this account can browse.
     * @param actor signed-in student ID
     */
    public void refresh(String actor) {
        try {
            final Map<String, CommunitySuggestion> candidates = new HashMap<>();
            final Map<String, CandidateInput> inputs = new HashMap<>();
            for (CommunitySuggestion candidate : directory.load(actor)) {
                final String id = candidate.getId();
                candidates.put(id, candidate);
                int interest = 0;
                if (candidate.isInterest()) {
                    interest = 1;
                }
                inputs.put(id, new CandidateInput(Set.of(id), interest, 0, 0, 0, candidate.matchesFocus()));
            }
            ranker.apply(presenter.forRequest(actor, candidates)).execute(actor, inputs);
        }
        catch (IllegalStateException | IllegalArgumentException ex) {
            presenter.unavailable(actor);
        }
    }
}
