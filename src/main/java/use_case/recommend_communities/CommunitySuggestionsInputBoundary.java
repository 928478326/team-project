package use_case.recommend_communities;

import java.util.List;

/** Supplies eligible communities and the observable profile matches for each. */
public interface CommunitySuggestionsInputBoundary {
    /**
     * Collects the available community suggestions for one signed-in account.
     * @param actor signed-in student
     * @return eligible candidates with verified topic and priority matches
     */
    List<CommunitySuggestion> load(String actor);
}
