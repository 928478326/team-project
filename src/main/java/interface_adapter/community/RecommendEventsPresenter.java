package interface_adapter.community;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RankedActivity;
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
        presentFeed(data, data.getEvents(), List.of(), false);
    }

    /**
     * Shows personal picks first and appends the rest of the catalog exactly once.
     * @param data account and community labels for this request
     * @param picks eligible featured activities
     * @param catalog complete chronological listing
     * @param online whether Gemini supplied these picks
     */
    public void presentFeed(RecommendEventsOutputData data, List<RankedActivity> picks,
            List<CommunityEventsState.EventRow> catalog, boolean online) {
        final Map<String, CommunityEventsState.EventRow> rows = new LinkedHashMap<>();
        for (RankedActivity activity : picks) {
            final RecommendEventsOutputData.EventItem item = activity.getEvent();
            final String starts = BrowseEventsPresenter.formatTimeRange(item.getStartsAt(), item.getEndsAt(), zone);
            String reason = explain(activity.getMatch(), item.getCommunityName(), activity.isHistoryMatch());
            if (!activity.getReason().isEmpty()) {
                reason += " " + activity.getReason();
            }
            rows.put(item.getEventId(), new CommunityEventsState.EventRow(item, starts, data.getActor(), reason));
        }
        catalog.forEach(row -> rows.putIfAbsent(row.getEventId(), row));
        final List<CommunityEventsState.CommunityOption> options = new ArrayList<>();
        data.getCommunities().forEach((id, name) -> options.add(new CommunityEventsState.CommunityOption(id, name)));
        final CommunityEventsState state = model.getState();
        final boolean recovered = state.hasRecommendationLoadError();
        if (recovered) {
            state.setErrorMessage("");
        }
        state.setSelectedCommunityId(CommunityFeedController.RECOMMENDED);
        state.setEvents(List.copyOf(rows.values()));
        state.setCommunities(options);
        state.setClearCreateForm(false);
        if (online) {
            model.firePropertyChanged(CommunityEventsViewModel.REFINED_PICKS);
        }
        else {
            model.firePropertyChanged();
        }
        if (recovered) {
            model.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
        }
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
    public void fail(String message) {
        showCatalogAfterFailure(message, List.of(), model.getState().getCommunities());
    }

    /**
     * Keeps ordinary browsing available when personalization cannot be loaded.
     * @param message load error
     * @param catalog available activities
     * @param communities available topic filters
     */
    public void showCatalogAfterFailure(String message, List<CommunityEventsState.EventRow> catalog,
            List<CommunityEventsState.CommunityOption> communities) {
        final CommunityEventsState state = model.getState();
        state.setEvents(catalog);
        state.setCommunities(communities);
        state.setStatusMessage("");
        state.setRecommendationLoadError(message);
        state.setSelectedCommunityId(CommunityFeedController.RECOMMENDED);
        state.setClearCreateForm(false);
        model.firePropertyChanged();
        model.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }
}
