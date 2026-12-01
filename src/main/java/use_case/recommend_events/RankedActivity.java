package use_case.recommend_events;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** One ordered event and the evidence that its presenter can explain to the student. */
public final class RankedActivity {
    private final EventItem event;
    private final Match match;
    private final boolean historyMatch;
    private final double points;

    public RankedActivity(EventItem event, Match match, boolean historyMatch, double points) {
        this.points = points;
        this.event = event;
        this.match = match;
        this.historyMatch = historyMatch;
    }

    public EventItem getEvent() {
        return event;
    }

    public double getPoints() {
        return points;
    }

    public Match getMatch() {
        return match;
    }

    public boolean isHistoryMatch() {
        return historyMatch;
    }
}
