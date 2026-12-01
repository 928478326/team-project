package interface_adapter.community;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import use_case.browse_events.BrowseEventsOutputData;
import use_case.browse_events.BrowseEventsOutputData.CommunityOption;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.browse_events.recommended.ActivityPreferences.Match;
import use_case.browse_events.recommended.RankedActivity;
import use_case.browse_events.recommended.RecommendActivitiesOutputBoundary;

/** Formats the evidence for each ranked event and displays the list in the Community view. */
public final class ActivityRecommendationsPresenter implements RecommendActivitiesOutputBoundary {
    private final BrowseEventsPresenter feed;

    public ActivityRecommendationsPresenter(BrowseEventsPresenter feed) {
        this.feed = feed;
    }

    @Override
    public void present(String actor, List<RankedActivity> activities, List<CommunityOption> communities) {
        final List<EventItem> events = new ArrayList<>();
        final Map<String, String> reasons = new HashMap<>();
        for (RankedActivity activity : activities) {
            final EventItem item = activity.getEvent();
            events.add(item);
            reasons.put(item.getEventId(), explain(activity.getMatch(), item.getCommunityName(),
                    activity.isHistoryMatch()));
        }
        feed.presentList(new BrowseEventsOutputData(BrowseEventsController.RECOMMENDED, events, communities),
                actor, reasons);
    }

    private static String explain(Match match, String community, boolean historyMatch) {
        final StringBuilder reason = new StringBuilder();
        reason.append("Open event in ").append(community).append(" with seats available.");
        if (match.matchesInterest()) {
            reason.append(" You selected ").append(community).append(" as an interest.");
        }
        if (match.matchesAvailability()) {
            reason.append(" The start fits your weekly free time.");
        }
        if (historyMatch && !match.matchesInterest() && !match.matchesAvailability()) {
            reason.append(" This activity fits topics you have explored.");
        }
        if (match.matchesPriority()) {
            reason.append(" This also matches your survey priority.");
        }
        return reason.toString();
    }

    @Override
    public void prepareFailView(String message) {
        feed.prepareFailView(message);
    }
}
