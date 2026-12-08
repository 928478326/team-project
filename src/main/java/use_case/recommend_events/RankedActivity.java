package use_case.recommend_events;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** One ordered event and the evidence that its presenter can explain to the student. */
public final class RankedActivity {
    private final EventItem event;
    private final Match match;
    private final boolean historyMatch;
    private final double points;
    private final String reason;

    public RankedActivity(EventItem event, Match match, boolean historyMatch, double points) {
        this(event, match, historyMatch, points, "");
    }

    private RankedActivity(EventItem event, Match match, boolean historyMatch, double points, String reason) {
        this.reason = reason;
        this.points = points;
        this.event = event;
        this.match = match;
        this.historyMatch = historyMatch;
    }

    /**
     * Attaches the supported intent match to this activity.
     * @param explanation text for display
     * @return activity with both rule and semantic evidence
     */
    public RankedActivity withReason(String explanation) {
        return new RankedActivity(event, match, historyMatch, points, explanation);
    }

    public String getReason() {
        return reason;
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
