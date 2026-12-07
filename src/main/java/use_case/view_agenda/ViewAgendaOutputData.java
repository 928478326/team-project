package use_case.view_agenda;

import java.util.List;

/** Display data read for one account and one dashboard refresh. */
public final class ViewAgendaOutputData {
    private final List<AgendaEvent> plans;
    private final List<AgendaEvent> suggestions;
    private final List<AgendaEvent> discoveries;
    private final String freeTime;
    private final boolean startsInWindow;

    public ViewAgendaOutputData(List<AgendaEvent> plans, List<AgendaEvent> suggestions,
            List<AgendaEvent> discoveries, String freeTime,
            boolean startsInWindow) {
        this.plans = List.copyOf(plans);
        this.suggestions = List.copyOf(suggestions);
        this.discoveries = List.copyOf(discoveries);
        this.freeTime = freeTime;
        this.startsInWindow = startsInWindow;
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
     * Lists open campus activities after today.
     * @return nearby dates in chronological order
     */
    public List<AgendaEvent> discoveries() {
        return discoveries;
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

}
