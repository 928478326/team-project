package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.JoinEventController;
import interface_adapter.community.LeaveEventController;
import interface_adapter.social.SocialController;

/**
 * Community Events Swing tab: browse events by community, publish new event invitations
 * with capacity limits, and join open events.
 *
 * <p>Activity cards and the publishing destination share the same validated actions.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CommunityEventsView extends JPanel implements PropertyChangeListener {

    public static final String FIND_COMMUNITIES = "findCommunities";
    public static final String FILTER_SELECTED = "filterSelected";
    public static final String COMMUNITY_SHOWN = "communityShown";
    public static final String EVENT_OPENED = "eventOpened";
    private static final String FEED = "feed";
    private static final String DETAIL = "detail";
    /** A single space keeps an empty label at its normal height. */
    private static final String BLANK_LABEL = " ";
    private static final String EMPTY_HINT = "Try a different community or include past activities.";
    private static final String NOTHING_JOINABLE = "No joinable activities right now.";
    private static final int GAP = 8;
    private static final int OUTER_MARGIN = 12;

    private final JButton findCommunities = new JButton("Find communities");
    private final CommunityEventsViewModel viewModel;
    private final SessionViewModel sessionViewModel;

    private final CardLayout pages = new CardLayout();
    private final JPanel contents = new JPanel(pages);
    private final ActivityFeed feed = new ActivityFeed(this::openCard);
    private final JScrollPane scroll = new JScrollPane(feed);
    private final ActivityFilters filters = new ActivityFilters(this::changeFilter, this::showRows, this::refreshData);
    private final JPanel empty = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.PAD);
    private final JLabel emptyHint = CampusStyle.label(EMPTY_HINT, CampusStyle.BODY, false);
    private final JLabel count = CampusStyle.label("", CampusStyle.SMALL, false);
    /** Recommendations loaded without an error and found nothing the student can join. */
    private boolean noSuggestions;
    private EventRow selectedRow;
    private String detailId = "";
    private String owner;
    private final JLabel createFeedback = new JLabel(BLANK_LABEL);
    private final JButton joinButton = CampusStyle.button("Join event", this::joinSelectedEvent, true);

    private final ActivityDetails details = new ActivityDetails(CampusStyle.button("Back to activities", () -> {
        final String previous = detailId;
        openDirectory();
        feed.focusActivity(previous);
    }, false), joinButton);
    private final CommunityEventForm createForm = new CommunityEventForm();
    private final JLabel feedbackLabel = CampusStyle.label(BLANK_LABEL, CampusStyle.BODY, false);

    private List<EventRow> rows = List.of();
    private List<String> knownCommunityIds = List.of();

    private ActivityCardTracking tracking;
    private CommunityFeedController feedController;
    private CreateEventController createEventController;
    private JoinEventController joinEventController;
    private ConflictJoinPrompt conflictJoinPrompt;
    private EventRow pendingJoin;

    public CommunityEventsView(
            CommunityEventsViewModel viewModel, SessionViewModel sessionViewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel, "sessionViewModel must not be null");
        owner = sessionViewModel.getState().getUserId();
        this.viewModel.addPropertyChangeListener(this);
        this.sessionViewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(GAP, GAP));
        setBorder(BorderFactory.createEmptyBorder(OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN));
        contents.add(buildFeed(), FEED);
        contents.add(details, DETAIL);
        add(contents, BorderLayout.CENTER);
        createForm.reset();
        details.showRow(selectedRow, pendingJoin);
    }

    /**
     * Builds the publishing destination with the existing validated form.
     * @return the activity composer
     */
    public JPanel createPage() {
        final JPanel page = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.PAD);
        page.add(CampusStyle.label("Publish an activity", CampusStyle.LARGE, true), BorderLayout.NORTH);
        final JPanel form = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        form.add(createForm.build(this::publishEvent), BorderLayout.NORTH);
        page.add(new JScrollPane(form), BorderLayout.CENTER);
        page.add(createFeedback, BorderLayout.SOUTH);
        return page;
    }

    /**
     * Opens an event from a dashboard card, including one outside the previous browse filters.
     * @param id selected event ID
     */
    public void selectEvent(String id) {
        clearCommunityVisit();
        detailId = id;
        selectedRow = null;
        pendingJoin = null;
        details.resetScroll();
        showFeedback("", false);
        details.showRow(selectedRow, pendingJoin);
        pages.show(contents, DETAIL);
        refreshData();
    }

    /** Opens the directory using the student's last selected filters. */
    public void openDirectory() {
        prepareDirectory(false);
        refreshData();
    }

    /**
     * Restores the list before the shell refreshes it for the signed-in account.
     * @param forYou whether to select upcoming personal picks and scroll to the first card
     */
    public void prepareDirectory(boolean forYou) {
        if (forYou) {
            filters.reset(CommunityFeedController.RECOMMENDED, 0);
            scroll.getVerticalScrollBar().setValue(0);
        }
        clearCommunityVisit();
        if (tracking != null) {
            tracking.closeDetail();
        }
        viewModel.getState().setStatusMessage("");
        viewModel.getState().setErrorMessage("");
        detailId = "";
        selectedRow = null;
        pendingJoin = null;
        pages.show(contents, FEED);
        showFeedback("", false);
    }

    private void openCard(EventRow row) {
        clearCommunityVisit();
        firePropertyChange(EVENT_OPENED, null, row);
        detailId = row.getEventId();
        selectedRow = row;
        pendingJoin = null;
        details.resetScroll();
        details.showRow(selectedRow, pendingJoin);
        showFeedback("", false);
        pages.show(contents, DETAIL);
        if (tracking != null) {
            tracking.opened(row.getEventId(), row.getCommunityId());
        }
        details.focusAction();
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    /**
     * Opens a confirmed activity's month in the student's calendar.
     * @param open calendar navigation action
     */
    public void enablePlans(Consumer<EventRow> open) {
        details.enablePlans(open);
    }

    /**
     * Adds buttons to the activity details and reports every activity shown from now on.
     * Each call adds to the buttons and listeners from earlier calls.
     * @param onShown called with the displayed activity, or {@code null} when none is shown
     * @param actions buttons placed after the attendance actions
     */
    public void setEventActions(Consumer<EventRow> onShown, JButton... actions) {
        details.setEventActions(onShown, actions);
    }

    /**
     * Enables opening the selected organizer's public card.
     * @param social authenticated social controller
     */
    public void enablePublicCards(SocialController social) {
        details.enablePublicCards(social);
    }

    /**
     * Tracks visible activity cards and deliberately opened details.
     * @param binding account-scoped activity tracking
     */
    public void enableTracking(ActivityCardTracking binding) {
        tracking = binding;
        tracking.bind(feed, scroll, details, sessionViewModel);
    }

    public void setFeedController(CommunityFeedController controller) {
        feedController = controller;
    }

    /**
     * Checks that an online response still belongs to the displayed feed.
     * @param actor recipient of a pending ranking
     * @return whether the same student is still browsing the personalized feed
     */
    public boolean isPersonalizedFeed(String actor) {
        return isShowing() && actor.equals(sessionViewModel.getState().getUserId()) && detailId.isEmpty()
                && CommunityFeedController.RECOMMENDED.equals(filters.selected());
    }

    public void setCreateEventController(CreateEventController createEventController) {
        this.createEventController = createEventController;
    }

    public void setJoinEventController(JoinEventController joinEventController) {
        this.joinEventController = joinEventController;
    }

    /**
     * Enables withdrawal from an upcoming activity displayed for the active account.
     * @param controller attendance withdrawal action
     */
    public void setLeaveEventController(LeaveEventController controller) {
        details.enableCancellation(() -> {
            final var session = sessionViewModel.getState();
            if (session.isLoggedIn() && owner.equals(session.getUserId()) && selectedRow != null
                    && selectedRow.isJoinedByCurrentUser() && selectedRow.isOpenForJoin()) {
                controller.execute(owner, selectedRow.getEventId());
                refreshData();
            }
        }, row -> owner.equals(row.getCreatorId()));
    }

    /**
     * Installs the pre-join timetable check.
     * @param conflictJoinPrompt asynchronous conflict confirmation
     */
    public void setConflictJoinPrompt(ConflictJoinPrompt conflictJoinPrompt) {
        this.conflictJoinPrompt = conflictJoinPrompt;
    }

    /**
     * Reloads the event list for the selected community.
     * Triggered by {@link MainShellView} when this tab becomes visible, and after publish/join.
     */
    public void refreshData() {
        final var session = sessionViewModel.getState();
        synchronizeAccount(session.getUserId());
        if (session.isLoggedIn() && feedController != null) {
            String filter = filters.selected();
            if (!detailId.isEmpty()) {
                filter = ActivityFilters.ALL;
            }
            feedController.load(session.getUserId(), filter);
        }
    }

    private JPanel buildFeed() {
        final JPanel directory = CampusStyle.panel(CampusStyle.PAPER, GAP);
        final JPanel header = CampusStyle.panel(CampusStyle.PAPER, 0);
        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(CampusStyle.label("Campus activities", CampusStyle.LARGE, true));
        findCommunities.setVisible(false);
        final JPanel shortcuts = AgendaCards.actions(findCommunities);
        shortcuts.add(count);
        heading.add(shortcuts, BorderLayout.EAST);
        header.add(heading, BorderLayout.NORTH);
        header.add(filters, BorderLayout.SOUTH);
        directory.add(header, BorderLayout.NORTH);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CampusStyle.PAPER);
        directory.add(scroll);
        directory.add(feedbackLabel, BorderLayout.SOUTH);
        final JPanel message = AgendaCards.section("No activities here yet", emptyHint);
        message.add(AgendaCards.actions(CampusStyle.button("Show all activities", () -> {
            filters.reset(ActivityFilters.ALL, 1);
            changeFilter();
        }, false)), BorderLayout.SOUTH);
        empty.add(message, BorderLayout.NORTH);
        return directory;
    }

    /** Enables the entry point to the ranked community directory. */
    public void enableDirectory() {
        findCommunities.setVisible(true);
        findCommunities.addActionListener(event -> {
            clearCommunityVisit();
            firePropertyChange(FIND_COMMUNITIES, false, true);
        });
    }

    /**
     * Opens a deliberately selected community in the chronological feed.
     * @param id community ID selected in the directory
     */
    public void browseCommunity(String id) {
        filters.select(id);
        changeFilter();
    }

    private void clearCommunityVisit() {
        firePropertyChange(FILTER_SELECTED, null, "");
    }

    private void changeFilter() {
        prepareDirectory(false);
        scroll.getHorizontalScrollBar().setValue(scroll.getHorizontalScrollBar().getMinimum());
        scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMinimum());
        firePropertyChange(FILTER_SELECTED, null, filters.selected());
        refreshData();
    }

    private void publishEvent() {
        final var session = sessionViewModel.getState();
        if (createEventController != null && session.isLoggedIn()) {
            createForm.publish(createEventController, session.getUserId());
            createFeedback.setText(feedbackLabel.getText());
            createFeedback.setForeground(feedbackLabel.getForeground());
            refreshData();
        }
    }

    private void joinSelectedEvent() {
        final var session = sessionViewModel.getState();
        final EventRow row = selectedRow;
        if (joinButton.isEnabled() && joinEventController != null && session.isLoggedIn() && row != null) {
            showFeedback("", false);
            if (conflictJoinPrompt == null) {
                finishJoin(session.getUserId(), row, true);
            }
            else {
                pendingJoin = row;
                details.showChecking(true);
                final boolean onScreen = details.isShowing();
                conflictJoinPrompt.confirmAsync(this, session.getUserId(), row.getEventId(),
                        () -> {
                            return pendingJoin == row && isCurrentJoin(session.getUserId(), row.getEventId())
                                    && (!onScreen || details.isShowing());
                        }, approved -> finishJoin(session.getUserId(), row, approved));
            }
        }
    }

    private boolean isCurrentJoin(String userId, String eventId) {
        final var session = sessionViewModel.getState();
        return session.isLoggedIn() && userId.equals(session.getUserId()) && eventId.equals(detailId)
                && selectedRow != null && eventId.equals(selectedRow.getEventId());
    }

    private void finishJoin(String actor, EventRow row, boolean approved) {
        if (pendingJoin == row) {
            pendingJoin = null;
            details.showChecking(false);
        }
        if (approved) {
            joinEventController.execute(actor, row.getEventId());
            refreshData();
        }
        else if (!isCurrentJoin(actor, row.getEventId())) {
            showFeedback("Join canceled because the account or selected activity changed.", true);
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> propertyChange(evt));
        }
        else if (evt.getSource() == sessionViewModel) {
            synchronizeAccount(sessionViewModel.getState().getUserId());
        }
        else if (CommunityEventsViewModel.FEEDBACK_PROPERTY.equals(evt.getPropertyName())) {
            final var state = (CommunityEventsState) evt.getNewValue();
            if (!state.getErrorMessage().isEmpty() && detailId.isEmpty()
                    && !state.getSelectedCommunityId().equals(filters.selected())) {
                rows = List.of();
                showRows();
            }
            renderFeedback(state);
        }
        else {
            renderList((CommunityEventsState) evt.getNewValue(),
                    CommunityEventsViewModel.REFINED_PICKS.equals(evt.getPropertyName()));
        }
    }

    private void renderFeedback(CommunityEventsState state) {
        if (!state.getErrorMessage().isBlank()) {
            showFeedback(state.getErrorMessage(), true);
        }
        else {
            showFeedback(state.getStatusMessage(), false);
        }
        if (state.isClearCreateForm()) {
            createForm.reset();
        }
    }

    private void renderList(CommunityEventsState state, boolean refined) {
        if (tracking != null && !refined) {
            tracking.clearDelivery();
        }
        final List<String> communityIds = state.getCommunities().stream()
                .map(option -> option.getCommunityId()).collect(Collectors.toList());
        if (!communityIds.equals(knownCommunityIds)) {
            knownCommunityIds = communityIds;
            createForm.setCommunities(state.getCommunities());
            filters.setTopics(state.getCommunities());
        }
        if (detailId.isEmpty()) {
            renderFeed(state, refined);
        }
        else {
            selectedRow = state.getEvents().stream().filter(row -> detailId.equals(row.getEventId()))
                    .findFirst().orElse(null);
            details.showRow(selectedRow, pendingJoin);
            if (selectedRow == null) {
                showFeedback("This activity is no longer available.", true);
            }
        }
    }

    private void renderFeed(CommunityEventsState state, boolean refined) {
        rows = state.getEvents();
        final String recipient = rows.stream().findFirst().map(EventRow::getRecommendationOwner).orElse("");
        if (!recipient.isEmpty() && (!recipient.equals(sessionViewModel.getState().getUserId())
                || !CommunityFeedController.RECOMMENDED.equals(filters.selected()))) {
            rows = List.of();
        }
        noSuggestions = recipient.isEmpty() && !state.hasRecommendationLoadError()
                && CommunityFeedController.RECOMMENDED.equals(state.getSelectedCommunityId())
                && CommunityFeedController.RECOMMENDED.equals(filters.selected());
        showRows();
        renderFeedback(state);
        final String id = state.getSelectedCommunityId();
        if (knownCommunityIds.contains(id)) {
            firePropertyChange(COMMUNITY_SHOWN, null, id);
        }
        if (tracking != null && !rows.isEmpty()) {
            tracking.delivered(recipient, refined);
        }
    }

    private void showRows() {
        final List<EventRow> visible = rows.stream().filter(filters::includes).collect(Collectors.toList());
        feed.display(visible);
        if (rows.isEmpty() && noSuggestions) {
            emptyHint.setText(NOTHING_JOINABLE);
        }
        else {
            emptyHint.setText(EMPTY_HINT);
        }
        if (visible.isEmpty()) {
            scroll.setViewportView(empty);
        }
        else if (scroll.getViewport().getView() != feed) {
            scroll.setViewportView(feed);
        }
        String caption = visible.size() + " activities";
        if (visible.size() == 1) {
            caption = "1 activity";
        }
        if (noSuggestions && !visible.isEmpty()) {
            caption = "No new picks to join  /  " + caption;
        }
        count.setText(caption);
    }

    private void showFeedback(String message, boolean error) {
        details.showFeedback(message, error);
        if (error) {
            feedbackLabel.setForeground(CampusStyle.ERROR);
        }
        else {
            feedbackLabel.setForeground(CampusStyle.FOREST);
        }
        if (message == null || message.isBlank()) {
            feedbackLabel.setText(BLANK_LABEL);
        }
        else {
            feedbackLabel.setText(message);
        }
    }

    private void synchronizeAccount(String userId) {
        if (!owner.equals(userId)) {
            owner = userId;
            clearForLogout();
        }
    }

    private void clearForLogout() {
        if (tracking != null) {
            tracking.clearDelivery();
            tracking.closeDetail();
        }
        rows = List.of();
        noSuggestions = false;
        createFeedback.setText(BLANK_LABEL);
        detailId = "";
        selectedRow = null;
        pendingJoin = null;
        filters.reset(CommunityFeedController.RECOMMENDED, 0);
        pages.show(contents, FEED);
        showRows();
        showFeedback("", false);
        createForm.reset();
        details.showRow(selectedRow, pendingJoin);
    }
}
