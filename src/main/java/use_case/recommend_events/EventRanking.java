package use_case.recommend_events;

import java.time.Instant;
import java.util.List;

import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Orders the eligible candidates using the active student's preferences. */
@FunctionalInterface
public interface EventRanking {
    /**
     * Ranks the eligible activities.
     * @param actor signed-in account
     * @param now request time
     * @param candidates eligible activities
     * @return ranked activities
     */
    List<RankedActivity> rank(String actor, Instant now, List<EventItem> candidates);
}
