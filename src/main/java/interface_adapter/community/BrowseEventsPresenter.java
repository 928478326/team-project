package interface_adapter.community;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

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
    private static final DateTimeFormatter END_SAME_DAY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final CommunityEventsViewModel viewModel;
    private final ZoneId displayZone;

    public BrowseEventsPresenter(CommunityEventsViewModel viewModel, ZoneId displayZone) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.displayZone = Objects.requireNonNull(displayZone, "displayZone must not be null");
    }

    @Override
    public void prepareSuccessView(BrowseEventsOutputData outputData) {
        final List<CommunityEventsState.EventRow> rows = new ArrayList<>();
        for (BrowseEventsOutputData.EventItem item : outputData.getEvents()) {
            final String formattedTime =
                    formatTimeRange(item.getStartsAt(), item.getEndsAt(), displayZone);
            rows.add(
                    new CommunityEventsState.EventRow(item, formattedTime));
        }
        final List<CommunityEventsState.CommunityOption> options = new ArrayList<>();
        for (BrowseEventsOutputData.CommunityOption option : outputData.getCommunities()) {
            options.add(new CommunityEventsState.CommunityOption(option.getCommunityId(), option.getName()));
        }
        final CommunityEventsState state = viewModel.getState();
        if (state.hasRecommendationLoadError()) {
            state.setErrorMessage("");
        }
        state.setSelectedCommunityId(outputData.getSelectedCommunityId());
        state.setEvents(rows);
        state.setCommunities(options);
        state.setClearCreateForm(false);
        viewModel.firePropertyChanged();
    }

    /**
     * Formats when an activity runs in the display time zone, for example {@code Thu Dec 3, 14:00 - 16:00}.
     * An activity that ends on a later day shows both dates: {@code Thu Dec 3, 22:00 - Fri Dec 4, 01:00}.
     *
     * @param start event start
     * @param end event end
     * @param zone display time zone
     * @return local display text
     */
    public static String formatTimeRange(Instant start, Instant end, ZoneId zone) {
        final ZonedDateTime from = start.atZone(zone);
        final ZonedDateTime to = end.atZone(zone);
        DateTimeFormatter endFormatter = DISPLAY_FORMATTER;
        if (from.toLocalDate().equals(to.toLocalDate())) {
            endFormatter = END_SAME_DAY_FORMATTER;
        }
        return from.format(DISPLAY_FORMATTER) + " - " + to.format(endFormatter);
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
