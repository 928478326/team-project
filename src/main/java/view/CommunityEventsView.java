package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionState;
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
 * <p>Activity cards and the publishing destination share the same validated actions.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CommunityEventsView extends JPanel implements PropertyChangeListener {

    private static final String RECOMMENDED = "recommended";
    private static final String ALL_COMMUNITIES_ID = "ALL";
    /** A single space keeps an empty label at its normal height. */
    private static final String BLANK_LABEL = " ";
    private static final String JOIN_TEXT = "Join event";
    private static final int GAP = 8;
    private static final int OUTER_MARGIN = 12;

    private final CommunityEventsViewModel viewModel;
    private final SessionViewModel sessionViewModel;

    private final DefaultComboBoxModel<CommunityOption> filterModel = new DefaultComboBoxModel<>();
    private final JComboBox<CommunityOption> filterCombo = new JComboBox<>(filterModel);
    private final JButton refreshButton = new JButton("Refresh");
    private final JLabel listHintLabel = new JLabel(BLANK_LABEL);

    private final DefaultListModel<EventRow> eventModel = new DefaultListModel<>();
    private final JList<EventRow> events = new JList<>(eventModel);
    private final JComboBox<String> dates = new JComboBox<>(new String[]{"Upcoming", "Any date", "Past"});
    private final JLabel createFeedback = new JLabel(BLANK_LABEL);
    private final JButton organizer = new JButton("Organizer profile");
    private final JButton joinButton = new JButton(JOIN_TEXT);

    private final ActivityDetails details = new ActivityDetails(organizer, joinButton);
    private final CommunityEventForm createForm = new CommunityEventForm();
    private final JLabel feedbackLabel = new JLabel(BLANK_LABEL);

    private List<EventRow> rows = Collections.emptyList();
    private List<CommunityOption> knownCommunities = Collections.emptyList();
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
        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(CampusStyle.label("Community activities", CampusStyle.LARGE, true), BorderLayout.NORTH);
        heading.add(buildFilterBar(), BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);
        add(buildListPanel(), BorderLayout.CENTER);
        feedbackLabel.setFont(feedbackLabel.getFont().deriveFont(Font.BOLD));
        add(feedbackLabel, BorderLayout.SOUTH);

        filterModel.addElement(allCommunitiesOption());
        filterModel.addElement(new CommunityOption(RECOMMENDED, "Recommended for you"));
        createForm.reset();
        showSelectedEvent();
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
        dates.setSelectedIndex(1);
        selectById(filterCombo, filterModel, ALL_COMMUNITIES_ID);
        for (int index = 0; index < eventModel.size(); index++) {
            if (eventModel.get(index).getEventId().equals(id)) {
                events.setSelectedIndex(index);
                events.ensureIndexIsVisible(index);
            }
        }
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
        final SessionState session = sessionViewModel.getState();
        if (session.isLoggedIn() && browseEventsController != null) {
            browseEventsController.execute(session.getUserId(), selectedFilterId());
        }
    }

    private JPanel buildFilterBar() {
        final JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 0));
        bar.add(CampusStyle.button("For you", () -> selectById(filterCombo, filterModel, RECOMMENDED), false));
        bar.add(new JLabel("Community"));
        bar.add(filterCombo);
        bar.add(dates);
        dates.addActionListener(event -> showRows());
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
        events.setCellRenderer(new ActivityRowRenderer());
        events.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        events.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedEvent();
            }
        });

        joinButton.addActionListener(event -> joinSelectedEvent());
        final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
        panel.add(ActivityRowRenderer.directory(events, details), BorderLayout.CENTER);
        return panel;
    }

    private void publishEvent() {
        final SessionState session = sessionViewModel.getState();
        if (createEventController != null && session.isLoggedIn()) {
            createForm.publish(createEventController, session.getUserId());
            createFeedback.setText(feedbackLabel.getText());
            createFeedback.setForeground(feedbackLabel.getForeground());
            refreshData();
        }
    }

    private void joinSelectedEvent() {
        final SessionState session = sessionViewModel.getState();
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
            final SessionState session = (SessionState) evt.getNewValue();
            if (session != null && !session.isLoggedIn()) {
                clearForLogout();
            }
        }
        else if (CommunityEventsViewModel.FEEDBACK_PROPERTY.equals(evt.getPropertyName())) {
            renderFeedback((CommunityEventsState) evt.getNewValue());
        }
        else {
            renderList((CommunityEventsState) evt.getNewValue());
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
        updateCommunityOptions(state.getCommunities(), state.getSelectedCommunityId());

        rows = new ArrayList<>(state.getEvents());
        showRows();
    }

    private void showRows() {
        final EventRow previous = selectedRow();
        eventModel.clear();
        for (EventRow row : rows) {
            if (dates.getSelectedIndex() == 1 || row.isOpenForJoin() == (dates.getSelectedIndex() == 0)) {
                eventModel.addElement(row);
                if (previous != null && previous.getEventId().equals(row.getEventId())) {
                    events.setSelectedIndex(eventModel.size() - 1);
                }
            }
        }
        if (events.isSelectionEmpty() && !eventModel.isEmpty()) {
            events.setSelectedIndex(0);
        }
        if (eventModel.isEmpty()) {
            listHintLabel.setText("No activities match these filters.");
        }
        else {
            listHintLabel.setText(eventModel.size() + " activities");
        }
        showSelectedEvent();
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
            knownCommunities = new ArrayList<>(communities);
            createForm.setCommunities(communities);
            filterModel.removeAllElements();
            filterModel.addElement(allCommunitiesOption());
            filterModel.addElement(new CommunityOption(RECOMMENDED, "Recommended for you"));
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
        details.showRow(row);
        organizer.setEnabled(row != null);
        if (row == null) {
            joinButton.setText(JOIN_TEXT);
            joinButton.setEnabled(false);
        }
        else {
            joinButton.setText(joinButtonText(row));
            joinButton.setEnabled(canJoin(row));
        }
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
        return events.getSelectedValue();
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

    private void clearForLogout() {
        rows = Collections.emptyList();
        createFeedback.setText(BLANK_LABEL);
        eventModel.clear();
        dates.setSelectedIndex(0);
        updatingFilter = true;
        filterCombo.setSelectedIndex(0);
        updatingFilter = false;
        listHintLabel.setText(BLANK_LABEL);
        showFeedback("", false);
        createForm.reset();
        showSelectedEvent();
    }

    private static CommunityOption allCommunitiesOption() {
        return new CommunityOption(ALL_COMMUNITIES_ID, "All communities");
    }
}
