package interface_adapter.community;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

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
            rows.add(new CommunityEventsState.EventRow(item, starts));
        }
        final List<CommunityEventsState.CommunityOption> options = new ArrayList<>();
        data.getCommunities().forEach((id, name) -> options.add(new CommunityEventsState.CommunityOption(id, name)));
        final CommunityEventsState state = model.getState();
        state.setSelectedCommunityId("recommended");
        state.setErrorMessage("");
        state.setEvents(rows);
        state.setCommunities(options);
        state.setClearCreateForm(false);
        model.firePropertyChanged();
    }

    @Override
    public void fail(String message) {
        final CommunityEventsState state = model.getState();
        state.setEvents(List.of());
        state.setSelectedCommunityId("recommended");
        state.setErrorMessage(message);
        state.setStatusMessage("");
        state.setClearCreateForm(false);
        model.firePropertyChanged();
        model.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }
}
