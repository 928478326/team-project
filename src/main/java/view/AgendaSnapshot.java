package view;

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

    List<EventRow> plans() {
        return plans;
    }

    List<EventRow> suggestions() {
        return suggestions;
    }

    String freeTime() {
        return freeTime;
    }

    boolean startsInWindow() {
        return startsInWindow;
    }

    long feedbackCount() {
        return feedbackCount;
    }
}
