package view;

import java.awt.Component;
import java.util.Objects;
import java.util.Optional;

import javax.swing.JButton;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CancelEventController;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.EditEventController;

/**
 * The organizer's "Edit details" and "Cancel event" buttons on an activity's details.
 *
 * <p>They show only to the organizer, and only while the activity has not started and is not
 * cancelled. Each action asks first, checks that the same student is still looking at the same
 * activity, and then reloads the list, so seat counts and details always come from storage.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class EventActionButtons {
    private final JButton edit = new JButton("Edit details");
    private final JButton cancel = new JButton("Cancel event");
    private final CommunityEventsViewModel viewModel;
    private final SessionViewModel session;
    private final EditEventController editController;
    private final CancelEventController cancelController;
    private EventActionDialogs dialogs = new SwingEventActionDialogs();
    private CommunityEventsView view;
    private EventRow shown;

    /**
     * Creates the buttons. They do nothing until {@link #attachTo(CommunityEventsView)}.
     *
     * @param viewModel Community view model, read for the edit error
     * @param session signed-in student
     * @param editController edits an event
     * @param cancelController cancels an event
     */
    public EventActionButtons(CommunityEventsViewModel viewModel, SessionViewModel session,
            EditEventController editController, CancelEventController cancelController) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.session = Objects.requireNonNull(session);
        this.editController = Objects.requireNonNull(editController);
        this.cancelController = Objects.requireNonNull(cancelController);
        edit.addActionListener(event -> editShown());
        cancel.addActionListener(event -> cancelShown());
    }

    /**
     * Puts the buttons on the activity details of the Community screen.
     *
     * @param communityView Community screen
     */
    public void attachTo(CommunityEventsView communityView) {
        view = communityView;
        communityView.setEventActions(this::update, edit, cancel);
    }

    void setDialogs(EventActionDialogs eventActionDialogs) {
        dialogs = Objects.requireNonNull(eventActionDialogs);
    }

    private void update(EventRow row) {
        shown = row;
        final SessionState state = session.getState();
        final boolean organizer = row != null && state.isLoggedIn() && row.isOpenForJoin()
                && state.getUserId().equals(row.getCreatorId());
        edit.setVisible(organizer);
        edit.setEnabled(organizer);
        cancel.setVisible(organizer);
        cancel.setEnabled(organizer);
    }

    private void cancelShown() {
        final EventRow row = shown;
        final String userId = session.getState().getUserId();
        if (row != null && dialogs.confirm(view, "Cancel event",
                "Cancel " + row.getTitle() + " for everyone? Everyone who joined will be told. This cannot be undone.")
                && stillShown(userId, row)) {
            cancelController.execute(userId, row.getEventId());
            view.refreshData();
        }
    }

    /** Shows the edit dialog again with the reason until the change is saved or the organizer gives up. */
    private void editShown() {
        final EventRow row = shown;
        final String userId = session.getState().getUserId();
        if (row != null) {
            Optional<EventEditFields> entered = dialogs.edit(view, EventEditFields.of(row), "");
            while (entered.isPresent() && stillShown(userId, row)) {
                final EventEditFields fields = entered.get();
                editController.execute(userId, row.getEventId(), fields.getTitle(), fields.getDescription(),
                        fields.getCapacity(), fields.getStartsAt(), fields.getEndsAt());
                final String problem = viewModel.getState().getErrorMessage();
                entered = Optional.empty();
                if (!problem.isEmpty()) {
                    entered = dialogs.edit(view, fields, problem);
                }
            }
            view.refreshData();
        }
    }

    /**
     * Checks that the same student still has the same activity's details open.
     *
     * @param userId student who started the action
     * @param row activity the action is for
     * @return whether the action may go ahead
     */
    private boolean stillShown(String userId, EventRow row) {
        final SessionState state = session.getState();
        boolean onScreen = true;
        for (Component part = edit.getParent(); part != null && part != view; part = part.getParent()) {
            onScreen = onScreen && part.isVisible();
        }
        return onScreen && state.isLoggedIn() && userId.equals(state.getUserId()) && shown != null
                && row.getEventId().equals(shown.getEventId());
    }
}
