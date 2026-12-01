package interface_adapter.agenda;

import java.util.List;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Display data read for one account and one dashboard refresh. */
public final class AgendaSnapshot {
    private final List<EventRow> plans;
    private final List<EventRow> suggestions;
    private final String freeTime;
    private final long feedbackCount;
    private final boolean startsInWindow;

    public AgendaSnapshot(List<EventRow> plans, List<EventRow> suggestions, String freeTime, long feedbackCount,
            boolean startsInWindow) {
        this.plans = List.copyOf(plans);
        this.suggestions = List.copyOf(suggestions);
        this.freeTime = freeTime;
        this.startsInWindow = startsInWindow;
        this.feedbackCount = feedbackCount;
    }

    /**
     * Reads the dashboard result.
     * @return booked activities
     */
    public List<EventRow> plans() {
        return plans;
    }

    /**
     * Reads the dashboard result.
     * @return ordered suggestions
     */
    public List<EventRow> suggestions() {
        return suggestions;
    }

    /**
     * Reads the dashboard result.
     * @return weekly availability
     */
    public String freeTime() {
        return freeTime;
    }

    /**
     * Reads the dashboard result.
     * @return whether the first suggestion fits today
     */
    public boolean startsInWindow() {
        return startsInWindow;
    }

    /**
     * Reads the dashboard result.
     * @return number of unanswered meetups
     */
    public long feedbackCount() {
        return feedbackCount;
    }
}
