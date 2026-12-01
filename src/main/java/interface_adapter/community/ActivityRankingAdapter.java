package interface_adapter.community;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

import use_case.recommend_events.EventRanking;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.RankCandidatesInputBoundary;
import use_case.recommendation_history.RankCandidatesOutputBoundary;

/** Maps verified event facts into the shared ranking boundary and preserves its exact ordering. */
public final class ActivityRankingAdapter implements EventRanking {
    private final BiFunction<Instant, RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker;

    public ActivityRankingAdapter(
            BiFunction<Instant, RankCandidatesOutputBoundary, RankCandidatesInputBoundary> ranker) {
        this.ranker = ranker;
    }

    @Override
    public List<EventItem> rank(String actor, Instant now, List<EventItem> candidates) {
        final Map<String, EventItem> events = new HashMap<>();
        final Map<String, CandidateInput> input = new HashMap<>();
        for (EventItem event : candidates) {
            final var match = event.getMatch();
            events.put(event.getEventId(), event);
            input.put(event.getEventId(), new CandidateInput(Set.of(event.getCommunityId()),
                    Boolean.compare(match.matchesInterest(), false), 0,
                    Boolean.compare(match.matchesAvailability(), false), 0, match.matchesPriority()));
        }
        final List<EventItem> ordered = new ArrayList<>();
        ranker.apply(now, order -> {
            for (var candidate : order) {
                ordered.add(events.get(candidate.getId()).withHistory(candidate.matchesActivityHistory()));
            }
        }).execute(actor, input);
        return ordered;
    }
}
