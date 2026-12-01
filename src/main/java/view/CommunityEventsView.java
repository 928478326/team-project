package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.CommunityEventsState;
import interface_adapter.community.CommunityEventsState.CommunityOption;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.JoinEventController;
import interface_adapter.social.SocialController;

/**
 * Community Events Swing tab: browse events by community, publish new event invitations
 * with capacity limits, and join open events.
 *
 * <p>Layout: a community filter on top, the event table with the selected event's details and
 * Join button in the middle, the "Publish an event" form on the right, and a message line at the
 * bottom. After publishing or joining, the list is reloaded so seat counts are always current.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CommunityEventsView extends JPanel implements PropertyChangeListener {

    private static final String ALL_COMMUNITIES_ID = "ALL";
    /** A single space keeps an empty label at its normal height. */
    private static final String BLANK_LABEL = " ";
    private static final String JOIN_TEXT = "Join event";
    private static final int GAP = 8;
    private static final int OUTER_MARGIN = 12;

    private static final int TEXT_COLUMNS = 16;

    private static final int DETAILS_ROWS = 6;

    private static final Color SUCCESS_COLOR = new Color(0, 120, 0);
    private static final Color ERROR_COLOR = new Color(180, 0, 0);

    private final CommunityEventsViewModel viewModel;
    private final SessionViewModel sessionViewModel;

    private final DefaultComboBoxModel<CommunityOption> filterModel = new DefaultComboBoxModel<>();
    private final JComboBox<CommunityOption> filterCombo = new JComboBox<>(filterModel);
    private final JButton refreshButton = new JButton("Refresh");
    private final JLabel listHintLabel = new JLabel(BLANK_LABEL);

    private final ActivityEventTable eventTable = new ActivityEventTable();
    private final JScrollPane eventScroll = new JScrollPane(eventTable);
    private ActivityTableTracking activityTracking;
    private final JTextArea detailsArea = new JTextArea(DETAILS_ROWS, TEXT_COLUMNS);
    private final JButton organizer = new JButton("Organizer profile");
    private final JButton joinButton = new JButton(JOIN_TEXT);

    private final CommunityEventForm createForm = new CommunityEventForm();
    private final JLabel feedbackLabel = new JLabel(BLANK_LABEL);

    private List<EventRow> rows = List.of();
    private List<CommunityOption> knownCommunities = List.of();
    private boolean updatingFilter;

    private BrowseEventsController browseEventsController;
    private CreateEventController createEventController;
    private JoinEventController joinEventController;

    public CommunityEventsView(
            CommunityEventsViewModel viewModel, SessionViewModel sessionViewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel, "sessionViewModel must not be null");
        this.viewModel.addPropertyChangeListener(this);
        this.sessionViewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(GAP, GAP));
        setBorder(BorderFactory.createEmptyBorder(OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN));
        add(buildFilterBar(), BorderLayout.NORTH);
        add(buildListPanel(), BorderLayout.CENTER);
        add(createForm.build(this::publishEvent), BorderLayout.EAST);
        feedbackLabel.setFont(feedbackLabel.getFont().deriveFont(Font.BOLD));
        add(feedbackLabel, BorderLayout.SOUTH);

        filterModel.addElement(allCommunitiesOption());
        filterModel.addElement(new CommunityOption(BrowseEventsController.RECOMMENDED, "Recommended for you"));
        createForm.reset();
        showSelectedEvent();
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    /**
     * Enables opening the selected organizer's public card.
     * @param social authenticated social controller
     */
    public void enablePublicCards(SocialController social) {
        organizer.addActionListener(event -> {
            final EventRow row = selectedRow();
            if (row != null) {
                PublicCardDialog.show(this, social, row.getCreatorId());
            }
        });
    }

    /**
     * Tracks displayed recommendation rows and deliberate event-detail selections.
     * @param tracking activity display and dwell bindings
     */
    public void enableActivityTracking(ActivityTableTracking tracking) {
        activityTracking = tracking;
        tracking.attach(eventTable, eventScroll, detailsArea, sessionViewModel, () -> rows,
                () -> firePropertyChange("eventOpened", false, true));
    }

    public void setBrowseEventsController(BrowseEventsController browseEventsController) {
        this.browseEventsController = browseEventsController;
    }

    public void setCreateEventController(CreateEventController createEventController) {
        this.createEventController = createEventController;
    }

    public void setJoinEventController(JoinEventController joinEventController) {
        this.joinEventController = joinEventController;
    }

    /**
     * Reloads the event list for the selected community.
     * Triggered by {@link MainShellView} when this tab becomes visible, and after publish/join.
     */
    public void refreshData() {
        final var session = sessionViewModel.getState();
        if (session.isLoggedIn() && browseEventsController != null) {
            browseEventsController.execute(session.getUserId(), selectedFilterId());
        }
    }

    private JPanel buildFilterBar() {
        final JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 0));
        bar.add(new JLabel("Community:"));
        bar.add(filterCombo);
        bar.add(refreshButton);
        bar.add(listHintLabel);
        filterCombo.addActionListener(event -> {
            if (!updatingFilter) {
                showFeedback("", false);
                refreshData();
            }
        });
        refreshButton.addActionListener(event -> refreshData());
        return bar;
    }

    private JPanel buildListPanel() {
        eventTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedEvent();
            }
        });

        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setBackground(getBackground());
        joinButton.addActionListener(event -> joinSelectedEvent());

        final JPanel detailsPanel = new JPanel(new BorderLayout(GAP, GAP));
        detailsPanel.setBorder(BorderFactory.createTitledBorder("Selected event"));
        detailsPanel.add(new JScrollPane(detailsArea), BorderLayout.CENTER);
        final JPanel joinRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        joinRow.add(organizer);
        joinRow.add(joinButton);
        detailsPanel.add(joinRow, BorderLayout.SOUTH);

        final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
        panel.add(eventScroll, BorderLayout.CENTER);
        panel.add(detailsPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void publishEvent() {
        final var session = sessionViewModel.getState();
        if (createEventController != null && session.isLoggedIn()) {
            createForm.publish(createEventController, session.getUserId());
            refreshData();
        }
    }

    private void joinSelectedEvent() {
        final var session = sessionViewModel.getState();
        final EventRow row = selectedRow();
        if (joinEventController != null && session.isLoggedIn() && row != null) {
            joinEventController.execute(session.getUserId(), row.getEventId());
            refreshData();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (SwingUtilities.isEventDispatchThread()) {
            handleChange(evt);
        }
        else {
            SwingUtilities.invokeLater(() -> handleChange(evt));
        }
    }

    private void handleChange(PropertyChangeEvent evt) {
        if (evt.getSource() == sessionViewModel) {
            final var session = sessionViewModel.getState();
            final String owner = viewModel.getState().getRecommendationOwner();
            if (!session.isLoggedIn() || !owner.isEmpty() && !owner.equals(session.getUserId())) {
                clearForLogout();
            }
        }
        else if (CommunityEventsViewModel.FEEDBACK_PROPERTY.equals(evt.getPropertyName())) {
            renderFeedback((CommunityEventsState) evt.getNewValue());
        }
        else {
            final var state = (CommunityEventsState) evt.getNewValue();
            if (!state.getListError().isEmpty()) {
                clearEventRows();
                listHintLabel.setText(state.getListError());
            }
            else if (state.getRecommendationOwner().isEmpty()
                    || state.getRecommendationOwner().equals(sessionViewModel.getState().getUserId())) {
                renderList(state);
            }
            else {
                clearForLogout();
            }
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

    private void renderList(CommunityEventsState state) {
        clearActivityTracking();
        updateCommunityOptions(state.getCommunities(), state.getSelectedCommunityId());

        final EventRow selectedBefore = selectedRow();
        String previouslySelected = null;
        if (selectedBefore != null) {
            previouslySelected = selectedBefore.getEventId();
        }
        rows = state.getEvents();
        eventTable.showRows(rows, previouslySelected);
        showListHint(state);
        if (activityTracking != null) {
            activityTracking.delivered(state.getRecommendationOwner());
        }
        showSelectedEvent();
    }

    private void showListHint(CommunityEventsState state) {
        if (!rows.isEmpty()) {
            listHintLabel.setText(rows.size() + " event(s)");
        }
        else if (state.getRecommendationOwner().isEmpty()) {
            listHintLabel.setText("No events in this community yet. Publish one!");
        }
        else {
            listHintLabel.setText("No joinable activities right now.");
        }
    }

    /**
     * Refills both community drop-downs when the list of communities changes.
     *
     * @param communities communities to offer
     * @param selectedId community to select in the filter drop-down
     */
    private void updateCommunityOptions(List<CommunityOption> communities, String selectedId) {
        updatingFilter = true;
        if (!sameCommunities(communities)) {
            knownCommunities = List.copyOf(communities);
            createForm.setCommunities(communities);
            filterModel.removeAllElements();
            filterModel.addElement(allCommunitiesOption());
            filterModel.addElement(new CommunityOption(BrowseEventsController.RECOMMENDED, "Recommended for you"));
            for (CommunityOption option : communities) {
                filterModel.addElement(option);
            }
        }
        selectById(filterCombo, filterModel, selectedId);
        updatingFilter = false;
    }

    private boolean sameCommunities(List<CommunityOption> communities) {
        boolean same = communities.size() == knownCommunities.size();
        for (int i = 0; same && i < communities.size(); i++) {
            same = communities.get(i).getCommunityId().equals(knownCommunities.get(i).getCommunityId());
        }
        return same;
    }

    private static void selectById(
            JComboBox<CommunityOption> combo, DefaultComboBoxModel<CommunityOption> model, String communityId) {
        for (int i = 0; i < model.getSize(); i++) {
            if (model.getElementAt(i).getCommunityId().equalsIgnoreCase(communityId)) {
                combo.setSelectedIndex(i);
            }
        }
    }

    private void showSelectedEvent() {
        final EventRow row = selectedRow();
        if (row == null) {
            detailsArea.setText("Select an event to see its details.");
            joinButton.setText(JOIN_TEXT);
            joinButton.setEnabled(false);
        }
        else {
            String description = row.getDescription();
            if (description.isBlank()) {
                description = "(no description)";
            }
            detailsArea.setText(row.getTitle() + "  -  " + row.getCommunityName() + "\n"
                    + row.getStartsAtDisplay() + " (Toronto time), organized by " + row.getCreatorDisplayName()
                    + "\n" + row.getJoinedCount() + " of " + row.getCapacity() + " spots taken\n\n"
                    + description + explanation(row));
            detailsArea.setCaretPosition(0);
            joinButton.setText(joinButtonText(row));
            joinButton.setEnabled(canJoin(row));
        }
    }

    private static String explanation(EventRow row) {
        String text = "";
        if (!row.getExplanation().isEmpty()) {
            text = "\n\nWhy this event? " + row.getExplanation();
        }
        return text;
    }

    private static boolean canJoin(EventRow row) {
        return row.isOpenForJoin() && !row.isJoinedByCurrentUser() && !row.isFull();
    }

    private static String joinButtonText(EventRow row) {
        final String text;
        if (row.isJoinedByCurrentUser()) {
            text = "You're going";
        }
        else if (!row.isOpenForJoin()) {
            text = "Already started";
        }
        else if (row.isFull()) {
            text = "Event is full";
        }
        else {
            text = JOIN_TEXT;
        }
        return text;
    }

    private EventRow selectedRow() {
        final int index = eventTable.getSelectedRow();
        EventRow row = null;
        if (index >= 0 && index < rows.size()) {
            row = rows.get(index);
        }
        return row;
    }

    private String selectedFilterId() {
        final CommunityOption selected = (CommunityOption) filterCombo.getSelectedItem();
        String communityId = ALL_COMMUNITIES_ID;
        if (selected != null) {
            communityId = selected.getCommunityId();
        }
        return communityId;
    }

    private void showFeedback(String message, boolean error) {
        if (error) {
            feedbackLabel.setForeground(ERROR_COLOR);
        }
        else {
            feedbackLabel.setForeground(SUCCESS_COLOR);
        }
        if (message == null || message.isBlank()) {
            feedbackLabel.setText(BLANK_LABEL);
        }
        else {
            feedbackLabel.setText(message);
        }
    }

    private void clearActivityTracking() {
        if (activityTracking != null) {
            activityTracking.clear();
        }
    }

    private void clearEventRows() {
        clearActivityTracking();
        rows = List.of();
        eventTable.showRows(rows, null);
        showSelectedEvent();
    }

    private void clearForLogout() {
        clearEventRows();
        updatingFilter = true;
        filterCombo.setSelectedIndex(0);
        updatingFilter = false;
        listHintLabel.setText(BLANK_LABEL);
        showFeedback("", false);
        createForm.reset();
    }

    private static CommunityOption allCommunitiesOption() {
        return new CommunityOption(ALL_COMMUNITIES_ID, "All communities");
    }
}
