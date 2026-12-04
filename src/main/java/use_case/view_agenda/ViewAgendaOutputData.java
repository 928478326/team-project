package use_case.view_agenda;

import java.util.List;

/** Display data read for one account and one dashboard refresh. */
public final class ViewAgendaOutputData {
    private final List<AgendaEvent> plans;
    private final List<AgendaEvent> suggestions;
    private final String freeTime;
    private final long feedbackCount;
    private final boolean startsInWindow;

    public ViewAgendaOutputData(List<AgendaEvent> plans, List<AgendaEvent> suggestions, String freeTime,
            long feedbackCount, boolean startsInWindow) {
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
    public List<AgendaEvent> plans() {
        return plans;
    }

    /**
     * Reads the dashboard result.
     * @return ordered suggestions
     */
    public List<AgendaEvent> suggestions() {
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
