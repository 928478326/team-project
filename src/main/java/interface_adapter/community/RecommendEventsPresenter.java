package interface_adapter.community;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RecommendEventsOutputBoundary;
import use_case.recommend_events.RecommendEventsOutputData;

/** Displays the ranked result in the same Community feed as ordinary browsing. */
public final class RecommendEventsPresenter implements RecommendEventsOutputBoundary {
    private final CommunityEventsViewModel model;
    private final ZoneId zone;

    public RecommendEventsPresenter(CommunityEventsViewModel model, ZoneId zone) {
        this.model = model;
        this.zone = zone;
    }

    @Override
    public void present(RecommendEventsOutputData data) {
        final List<CommunityEventsState.EventRow> rows = new ArrayList<>();
        for (RecommendEventsOutputData.EventItem item : data.getEvents()) {
            final String starts = BrowseEventsPresenter.formatTime(item.getStartsAt(), zone);
            rows.add(new CommunityEventsState.EventRow(item, starts,
                    explain(item.getMatch(), item.getCommunityName(), item.isHistoryMatch())));
        }
        final List<CommunityEventsState.CommunityOption> options = new ArrayList<>();
        data.getCommunities().forEach((id, name) -> options.add(new CommunityEventsState.CommunityOption(id, name)));
        final CommunityEventsState state = model.getState();
        state.setSelectedCommunityId("recommended");
        state.setRecommendationOwner(data.getOwner());
        state.setErrorMessage("");
        state.setEvents(rows);
        state.setCommunities(options);
        state.setClearCreateForm(false);
        model.firePropertyChanged();
    }

    private static String explain(Match match, String community, boolean historyMatch) {
        final StringBuilder reason = new StringBuilder();
        if (match != null) {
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
        }
        return reason.toString();
    }

    @Override
    public void fail(String message) {
        final CommunityEventsState state = model.getState();
        state.setEvents(List.of());
        state.setSelectedCommunityId("recommended");
        state.setRecommendationOwner("");
        state.setErrorMessage(message);
        state.setStatusMessage("");
        state.setClearCreateForm(false);
        model.firePropertyChanged();
        model.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }
}
