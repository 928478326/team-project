package interface_adapter.community;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import use_case.browse_events.ActivityPreferences.Match;
import use_case.browse_events.BrowseEventsOutputBoundary;
import use_case.browse_events.BrowseEventsOutputData;

/**
 * Presenter for browsing community events.
 * Formats UTC timestamps into the configured local display zone and updates
 * {@link CommunityEventsViewModel}.
 *
 * <p>A successful load only replaces the list (fires {@link CommunityEventsViewModel#STATE_PROPERTY}),
 * so a "You joined..." message shown just before the refresh stays on screen.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class BrowseEventsPresenter implements BrowseEventsOutputBoundary {

    /** Example: {@code Thu Dec 3, 14:00}. English names regardless of the computer's language. */
    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("EEE MMM d, HH:mm", Locale.ENGLISH);

    private final CommunityEventsViewModel viewModel;
    private final ZoneId displayZone;

    public BrowseEventsPresenter(CommunityEventsViewModel viewModel, ZoneId displayZone) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.displayZone = Objects.requireNonNull(displayZone, "displayZone must not be null");
    }

    @Override
    public void prepareSuccessView(BrowseEventsOutputData outputData) {
        presentList(outputData, outputData.getEvents(), Set.of());
    }

    void presentList(BrowseEventsOutputData outputData, List<BrowseEventsOutputData.EventItem> events,
            Set<String> historyMatches) {
        final List<CommunityEventsState.EventRow> rows = new ArrayList<>();
        for (BrowseEventsOutputData.EventItem item : events) {
            final String formattedTime =
                    item.getStartsAt().atZone(displayZone).format(DISPLAY_FORMATTER);
            rows.add(
                    new CommunityEventsState.EventRow(item, formattedTime,
                            explain(outputData.getMatch(item.getEventId()), item.getCommunityName(),
                                    historyMatches.contains(item.getEventId()))));
        }
        final List<CommunityEventsState.CommunityOption> options = new ArrayList<>();
        for (BrowseEventsOutputData.CommunityOption option : outputData.getCommunities()) {
            options.add(new CommunityEventsState.CommunityOption(option.getCommunityId(), option.getName()));
        }
        final CommunityEventsState state = viewModel.getState();
        state.setRecommendationOwner(outputData.getRecommendationOwner());
        state.setSelectedCommunityId(outputData.getSelectedCommunityId());
        state.setEvents(rows);
        state.setCommunities(options);
        state.setClearCreateForm(false);
        viewModel.firePropertyChanged();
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
    public void prepareFailView(String errorMessage) {
        final CommunityEventsState state = viewModel.getState();
        state.setStatusMessage("");
        state.setErrorMessage(errorMessage);
        state.setClearCreateForm(false);
        viewModel.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }
}
