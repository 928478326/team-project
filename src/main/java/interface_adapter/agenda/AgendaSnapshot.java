package interface_adapter.agenda;

import java.util.List;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Display data read for one account and one dashboard refresh. */
public final class AgendaSnapshot {
    private final List<EventRow> plans;
    private final List<EventRow> suggestions;
    private final List<EventRow> discoveries;
    private final String freeTime;
    private final boolean startsInWindow;

    public AgendaSnapshot(List<EventRow> plans, List<EventRow> suggestions,
            List<EventRow> discoveries, String freeTime, boolean startsInWindow) {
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
     * Lists open campus activities after today.
     * @return nearby dates in chronological order
     */
    public List<EventRow> discoveries() {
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
