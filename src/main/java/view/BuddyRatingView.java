package view;

import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.buddy_rating.BuddyRatingState;
import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.RateBuddyController;
import interface_adapter.buddy_rating.ViewRateableBuddiesController;

/**
 * Post-meetup ratings for buddies who shared an ended event with the signed-in user.
 */
public final class BuddyRatingView extends JPanel implements PropertyChangeListener {

    private static final int CARD_TITLE = CampusStyle.TITLE - 1;
    private final BuddyRatingViewModel viewModel;
    private final SessionViewModel sessionViewModel;
    private final MeetupBuddyPicker buddies = new MeetupBuddyPicker();
    private final JLabel title = CampusStyle.label("", CampusStyle.LARGE, true);
    private String eventId = "";
    private final JLabel status = new JLabel();
    private final JButton save = new JButton("Save feedback");
    private final BuddyRatingForm form = new BuddyRatingForm(this::draftChanged);

    private ViewRateableBuddiesController listController;
    private RateBuddyController rateController;
    private String userId = "";
    private String confirmation = "";
    private boolean busy;
    private boolean draftEdited;

    public BuddyRatingView(BuddyRatingViewModel viewModel, SessionViewModel sessionViewModel) {
        super(new BorderLayout(0, CampusStyle.SECTION));
        this.viewModel = Objects.requireNonNull(viewModel);
        this.sessionViewModel = Objects.requireNonNull(sessionViewModel);
        setOpaque(false);
        add(buildHeading(), BorderLayout.NORTH);
        add(buildEditor());
        buddies.addActionListener(event -> {
            if (!busy) {
                confirmation = "";
                status.setText("");
                showSelection();
            }
        });
        save.addActionListener(event -> saveRating());
        viewModel.addPropertyChangeListener(this);
        sessionViewModel.addPropertyChangeListener(this);
        showSelection();
        status.setText("Signed out.");
        updateControls();
    }

    private JPanel buildHeading() {
        final JPanel heading = new JPanel(new Stack(CampusStyle.TIGHT));
        heading.setOpaque(false);
        final JLabel kicker = CampusStyle.caption("Meetup feedback");
        kicker.setFont(CampusStyle.medium(CampusStyle.SMALL));
        kicker.setForeground(CampusStyle.FOREST);
        kicker.setIcon(new CampusIcon(CampusIcon.Shape.STAR, CampusStyle.BODY));
        kicker.setIconTextGap(CampusStyle.ICON_GAP);
        heading.add(kicker);
        heading.add(title);
        return heading;
    }

    private JScrollPane buildEditor() {
        final JPanel editor = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        editor.setLayout(new Stack(CampusStyle.SECTION));
        final JPanel selection = new JPanel(new Stack(CampusStyle.GAP));
        selection.setOpaque(false);
        final JLabel who = CampusStyle.label("Buddy", CARD_TITLE, true);
        who.setLabelFor(buddies);
        selection.add(who);
        selection.add(buddies);
        editor.add(selection);
        editor.add(form);
        editor.add(buildActions());
        final JPanel content = CampusStyle.panel(CampusStyle.PAPER, 0);
        content.add(editor, BorderLayout.NORTH);
        return CampusStyle.scroll(content, CampusStyle.PAPER);
    }

    private JPanel buildActions() {
        final JPanel actions = new JPanel(new BorderLayout(CampusStyle.SPACE, 0));
        actions.setOpaque(false);
        CampusStyle.select(save, true);
        status.putClientProperty("html.disable", true);
        status.setFont(CampusStyle.medium(CampusStyle.SMALL));
        status.setForeground(CampusStyle.MUTED);
        actions.add(save, BorderLayout.WEST);
        actions.add(status, BorderLayout.CENTER);
        return actions;
    }

    /**
     * Opens feedback for one event from its activity detail or reminder.
     * @param shell navigation owner
     * @param id selected event
     * @param name event title when already loaded
     * @param back return action label
     */
    public void openEvent(MainShellView shell, String id, String name, String back) {
        synchronizeSession();
        if (!eventId.equals(id)) {
            clearContext();
            eventId = id;
        }
        title.setText(name);
        shell.showDetail(this, back);
        refreshData();
    }

    private void clearContext() {
        viewModel.clearSession();
        eventId = "";
        confirmation = "";
        busy = true;
        buddies.replaceRows(Collections.emptyList());
        busy = false;
        showSelection();
        status.setText("");
    }

    /**
     * Connects the list use case.
     * @param controller controller that loads shared-event buddies
     */
    public void setViewRateableBuddiesController(ViewRateableBuddiesController controller) {
        listController = controller;
    }

    /**
     * Connects the rating use case.
     * @param controller controller that saves or updates a rating
     */
    public void setRateBuddyController(RateBuddyController controller) {
        rateController = controller;
    }

    /**
     * Reloads buddies when the shell activates this tab.
     */
    public void refreshData() {
        synchronizeSession();
        if (!userId.isEmpty() && !eventId.isEmpty() && !busy && listController != null) {
            loadRows("");
        }
    }

    private void loadRows(String savedMessage) {
        confirmation = savedMessage;
        final String rater = userId;
        if (savedMessage.isEmpty()) {
            status.setText("Loading buddies...");
        }
        else {
            status.setText(savedMessage);
        }
        startRequest(() -> listController.execute(rater), false);
    }

    private void saveRating() {
        synchronizeSession();
        final RateableBuddyRow selected = buddies.selectedBuddy();
        if (save.isEnabled() && selected != null) {
            confirmation = "";
            status.setText("Saving feedback...");
            startRequest(form.submission(rateController, userId, selected), true);
        }
    }

    private void startRequest(Runnable request, boolean reloadOnSuccess) {
        final BuddyRatingState owner = viewModel.getState();
        busy = true;
        updateControls();
        CompletableFuture.runAsync(viewModel.forCurrentSession(request)).whenComplete((unused, failure) -> {
            SwingUtilities.invokeLater(() -> finishRequest(owner, reloadOnSuccess, failure));
        });
    }

    private void finishRequest(BuddyRatingState owner, boolean reloadOnSuccess, Throwable failure) {
        synchronizeSession();
        if (viewModel.getState() == owner) {
            busy = false;
            if (failure != null) {
                showError("Could not complete the request. Please try again.");
            }
            else if (reloadOnSuccess && owner.getErrorMessage().isEmpty() && listController != null) {
                loadRows(owner.getStatusMessage());
            }
            updateControls();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        final Runnable update = () -> {
            synchronizeSession();
            if (event.getSource() == viewModel && event.getNewValue() == viewModel.getState()) {
                showResult(event.getPropertyName());
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        }
        else {
            SwingUtilities.invokeLater(update);
        }
    }

    private void synchronizeSession() {
        final SessionState session = sessionViewModel.getState();
        String current = "";
        if (session != null && session.isLoggedIn()) {
            current = session.getUserId();
        }
        if (!current.equals(userId)) {
            userId = current;
            clearContext();
            if (userId.isEmpty()) {
                status.setText("Signed out.");
            }
            updateControls();
        }
    }

    private void showResult(String property) {
        final BuddyRatingState state = viewModel.getState();
        if (BuddyRatingViewModel.ROWS_LOADED.equals(property)) {
            final List<RateableBuddyRow> rows = state.getItems().stream()
                    .filter(row -> eventId.equals(row.getEventId()))
                    .collect(Collectors.toList());
            final boolean sameBuddyAndEvent = buddies.replaceRows(rows);
            if (!rows.isEmpty()) {
                title.setText(rows.get(0).getEventTitle());
            }
            if (!sameBuddyAndEvent || !draftEdited || !confirmation.isEmpty()) {
                showSelection();
            }
        }
        if (!state.getErrorMessage().isBlank()) {
            showError(state.getErrorMessage());
        }
        else if (BuddyRatingViewModel.ROWS_LOADED.equals(property) && buddies.getItemCount() == 0) {
            status.setText("No shared participants to review for this activity.");
        }
        else if (!state.getStatusMessage().isBlank()) {
            status.setText(state.getStatusMessage());
        }
        else {
            status.setText(confirmation);
        }
        updateControls();
    }

    private void showError(String message) {
        status.setText((confirmation + " " + message).trim());
        confirmation = "";
    }

    private void showSelection() {
        form.showRating(buddies.selectedBuddy());
        draftEdited = false;
        updateControls();
    }

    private void draftChanged() {
        if (!busy) {
            draftEdited = true;
            confirmation = "";
            status.setText("");
        }
        updateControls();
    }

    private void updateControls() {
        final boolean editable = !busy && !userId.isEmpty() && buddies.selectedBuddy() != null;
        buddies.setEnabled(!busy && buddies.getItemCount() > 0);
        form.enableInputs(editable);
        save.setVisible(form.isOpen());
        save.setEnabled(editable && draftEdited && form.isComplete() && rateController != null);
    }
}
