package use_case.recommend_events;

import java.util.List;
import java.util.Map;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Scores eligible events using their match facts and the student's history. */
@FunctionalInterface
public interface ActivityRanking {
    /**
     * Scores a single request's eligible events.
     * @param actor student whose history applies
     * @param eligible joinable event rows with verified matches
     * @return scored events with evidence
     */
    List<RankedActivity> rank(String actor, Map<EventItem, Match> eligible);
}
