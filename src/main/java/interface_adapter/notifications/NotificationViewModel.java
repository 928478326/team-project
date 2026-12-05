package interface_adapter.notifications;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewModel;

/** Observable notification state, cleared whenever the active account changes. */
public final class NotificationViewModel extends ViewModel<NotificationState> {
    public static final String VIEW_NAME = "notifications";
    private final SessionViewModel sessionViewModel;
    private final Executor uiExecutor;

    public NotificationViewModel(SessionViewModel sessionViewModel, Executor uiExecutor) {
        super(VIEW_NAME);
        this.sessionViewModel = Objects.requireNonNull(sessionViewModel);
        this.uiExecutor = Objects.requireNonNull(uiExecutor);
        setState(new NotificationState(currentUserId(), List.of(), ""));
        sessionViewModel.addPropertyChangeListener(event -> {
            if (STATE_PROPERTY.equals(event.getPropertyName())) {
                this.uiExecutor.execute(this::clearIfAccountChanged);
            }
        });
    }

    /**
     * Returns the current account identifier, or an empty string when signed out.
     * @return the active user ID, or an empty string
     */
    public String currentUserId() {
        final SessionState session = sessionViewModel.getState();
        String userId = "";
        if (session != null && session.isLoggedIn()) {
            userId = session.getUserId();
        }
        return userId;
    }

    private void clearIfAccountChanged() {
        final String userId = currentUserId();
        if (!getState().getOwnerUserId().equals(userId)) {
            publish(new NotificationState(userId, List.of(), ""));
        }
    }

    /**
     * Schedules presentation work on the configured UI executor.
     * @param task UI state update to execute
     */
    public void executeOnUiThread(Runnable task) {
        uiExecutor.execute(task);
    }

    /**
     * Publishes new state and notifies observers. Call on the UI thread.
     * @param state the new notification state
     */
    public void publish(NotificationState state) {
        setState(state);
        firePropertyChanged();
    }
}
