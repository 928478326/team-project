package use_case.browse_events.recommended;

import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.browse_events.recommended.ActivityPreferences.Match;

/** One ordered event and the evidence that its presenter can explain to the student. */
public final class RankedActivity {
    private final EventItem event;
    private final Match match;
    private final boolean historyMatch;

    public RankedActivity(EventItem event, Match match, boolean historyMatch) {
        this.event = event;
        this.match = match;
        this.historyMatch = historyMatch;
    }

    public EventItem getEvent() {
        return event;
    }

    public Match getMatch() {
        return match;
    }

    public boolean isHistoryMatch() {
        return historyMatch;
    }
}
