package interface_adapter.community;

import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** An account's recommended event, formatted for the Community screen's existing detail panel. */
public final class RecommendedActivityRow extends CommunityEventsState.EventRow {
    private final String owner;
    private final String detail;

    RecommendedActivityRow(EventItem item, String startsAtDisplay, String owner, String explanation) {
        super(item, startsAtDisplay);
        this.owner = owner;
        String description = item.getDescription();
        if (description.isBlank()) {
            description = "(no description)";
        }
        detail = description + "\n\nWhy this event? " + explanation;
    }

    public String getOwner() {
        return owner;
    }

    @Override
    public String getDescription() {
        return detail;
    }
}
