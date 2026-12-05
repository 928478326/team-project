package interface_adapter.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.AccountViewModel;
import interface_adapter.account.LoginPresenter;
import use_case.login.LoginOutputData;

class NotificationAccountChangeTest {
    @Test
    void loginWorkerPublishesAccountChangeOnEdt() throws InterruptedException, InvocationTargetException {
        final SessionViewModel session = new SessionViewModel();
        final NotificationViewModel model = new NotificationViewModel(session, SwingUtilities::invokeLater);
        final AtomicBoolean observedOnEdt = new AtomicBoolean(false);
        final AtomicReference<String> observedOwner = new AtomicReference<>();
        model.addPropertyChangeListener(event -> {
            observedOnEdt.set(SwingUtilities.isEventDispatchThread());
            observedOwner.set(model.getState().getOwnerUserId());
        });
        final LoginPresenter presenter = new LoginPresenter(
                new AccountViewModel(), session, new ViewManagerModel());

        CompletableFuture.runAsync(() -> {
            presenter.prepareSuccessView(new LoginOutputData("u2", "user2", "User 2"));
        }).join();

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(observedOnEdt.get());
            assertEquals("u2", observedOwner.get());
            assertEquals("u2", model.getState().getOwnerUserId());
            assertTrue(model.getState().getRows().isEmpty());
        });
    }

    @Test
    void queuedAccountResetUsesLatestActiveAccount() {
        final SessionViewModel session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u1", "user1", "User 1"));
        final List<Runnable> tasks = new ArrayList<>();
        final NotificationViewModel model = new NotificationViewModel(session, tasks::add);

        session.setState(SessionState.loggedIn("u2", "user2", "User 2"));
        session.firePropertyChanged();
        session.setState(SessionState.loggedIn("u3", "user3", "User 3"));
        session.firePropertyChanged();

        assertEquals("u1", model.getState().getOwnerUserId());
        tasks.get(0).run();
        assertEquals("u3", model.getState().getOwnerUserId());
        assertTrue(model.getState().getRows().isEmpty());
        tasks.get(1).run();
        assertEquals("u3", model.getState().getOwnerUserId());
    }
}
