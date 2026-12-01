package use_case.browse_events.recommended;

import java.util.List;
import java.util.Map;

import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.browse_events.recommended.ActivityPreferences.Match;

/** Orders the eligible events according to their match facts and the student's history. */
@FunctionalInterface
public interface ActivityRanking {
    /**
     * Ranks a single request's eligible events.
     * @param actor student whose history applies
     * @param eligible joinable event rows with verified matches
     * @return events in recommendation order
     */
    List<RankedActivity> rank(String actor, Map<EventItem, Match> eligible);
}
