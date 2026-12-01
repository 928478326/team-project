package interface_adapter.community;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import use_case.browse_events.BrowseEventsOutputBoundary;
import use_case.browse_events.BrowseEventsOutputData;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.RankCandidatesInputBoundary;
import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Connects an eligible event delivery to the shared ranker, then presents its order in the community feed. */
public final class ActivityRecommendationsPresenter implements BrowseEventsOutputBoundary {
    private final BrowseEventsPresenter browse;
    private final Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker;

    public ActivityRecommendationsPresenter(BrowseEventsPresenter browse,
            Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker) {
        this.browse = browse;
        this.ranker = ranker;
    }

    @Override
    public void prepareSuccessView(BrowseEventsOutputData data) {
        if (data.getRecommendationOwner().isEmpty()) {
            browse.prepareSuccessView(data);
        }
        else {
            final Map<String, EventItem> byId = new HashMap<>();
            final Map<String, CandidateInput> candidates = new HashMap<>();
            for (EventItem item : data.getEvents()) {
                final String id = item.getEventId();
                final var match = data.getMatch(id);
                byId.put(id, item);
                candidates.put(id, new CandidateInput(Set.of(item.getCommunityId()),
                        strength(match.matchesInterest()),
                        0, strength(match.matchesAvailability()), 0, match.matchesPriority()));
            }
            ranker.apply(order -> presentRanked(data, byId, order)).execute(data.getRecommendationOwner(), candidates);
        }
    }

    private void presentRanked(BrowseEventsOutputData data, Map<String, EventItem> items, List<RankedCandidate> order) {
        final List<EventItem> sorted = new ArrayList<>();
        final Set<String> historyMatches = new HashSet<>();
        for (RankedCandidate item : order) {
            sorted.add(items.get(item.getId()));
            if (item.matchesActivityHistory()) {
                historyMatches.add(item.getId());
            }
        }
        browse.presentList(data, sorted, historyMatches);
    }

    private static double strength(boolean verified) {
        double points = 0;
        if (verified) {
            points = 1;
        }
        return points;
    }

    @Override
    public void prepareFailView(String errorMessage) {
        browse.prepareFailView(errorMessage);
    }
}
