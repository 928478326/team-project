package interface_adapter.community;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.ActivityRanking;
import use_case.recommend_events.RankedActivity;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.RankCandidatesInputBoundary;
import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RankedCandidate;

/** Translates event match facts and the shared ranking boundary's ordered IDs. */
public final class ActivityRankingAdapter implements ActivityRanking {
    private final Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker;

    public ActivityRankingAdapter(Function<RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker) {
        this.ranker = ranker;
    }

    @Override
    public List<RankedActivity> rank(String actor, Map<EventItem, Match> eligible) {
        final Map<String, EventItem> byId = new HashMap<>();
        final Map<String, CandidateInput> candidates = new HashMap<>();
        eligible.forEach((item, match) -> {
            byId.put(item.getEventId(), item);
            candidates.put(item.getEventId(), new CandidateInput(Set.of(item.getCommunityId()),
                    strength(match.matchesInterest()), 0, strength(match.matchesAvailability()), 0,
                    match.matchesPriority()));
        });
        final List<RankedActivity> result = new ArrayList<>();
        final RankCandidatesOutputBoundary ordered = order -> {
            for (RankedCandidate ranked : order) {
                final EventItem event = byId.get(ranked.getId());
                result.add(new RankedActivity(event, eligible.get(event), ranked.matchesActivityHistory(),
                        ranked.getPoints()));
            }
        };
        ranker.apply(ordered).execute(actor, candidates);
        return List.copyOf(result);
    }

    private static double strength(boolean verified) {
        double points = 0;
        if (verified) {
            points = 1;
        }
        return points;
    }
}
