package interface_adapter.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.view_notifications.ViewNotificationsOutputData;

/** Verifies that a reminder failure is published after reload and is scoped to its owner. */
class RemindEventsPresenterTest {
    private static final String OWNER = "user-one";
    private static final String OTHER = "user-two";
    private static final String ERROR = "Could not synchronize reminders.";
    private final List<Runnable> uiTasks = new ArrayList<>();
    private final SessionViewModel session = new SessionViewModel();

    @Test
    void failureIsPublishedAfterReload() {
        signIn(OWNER);
        final NotificationViewModel model = new NotificationViewModel(session, uiTasks::add);
        final RemindEventsPresenter presenter = createPresenter(model);
        presenter.prepareFailView(OWNER, ERROR);
        assertTrue(model.getState().getErrorMessage().isEmpty());
        runUiTasks();
        assertEquals(OWNER, model.getState().getOwnerUserId());
        assertEquals(ERROR, model.getState().getErrorMessage());
    }

    @Test
    void delayedFailureCannotOverwriteNewAccount() {
        signIn(OWNER);
        final NotificationViewModel model = new NotificationViewModel(session, uiTasks::add);
        final RemindEventsPresenter presenter = createPresenter(model);
        presenter.prepareFailView(OWNER, ERROR);
        signIn(OTHER);
        runUiTasks();
        assertEquals(OTHER, model.getState().getOwnerUserId());
        assertTrue(model.getState().getErrorMessage().isEmpty());
        assertTrue(model.getState().getRows().isEmpty());
    }

    private static RemindEventsPresenter createPresenter(NotificationViewModel model) {
        final ViewNotificationsPresenter reload = new ViewNotificationsPresenter(model, ZoneId.of("UTC"));
        return new RemindEventsPresenter(model, userId -> {
            reload.prepareSuccessView(new ViewNotificationsOutputData(userId, List.of(), 0L));
        });
    }

    private void signIn(String userId) {
        session.setState(SessionState.loggedIn(userId, userId, userId));
        session.firePropertyChanged();
    }

    private void runUiTasks() {
        while (!uiTasks.isEmpty()) {
            uiTasks.remove(0).run();
        }
    }
}
