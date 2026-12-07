package interface_adapter.class_times;

import java.util.Objects;
import java.util.concurrent.Executor;

import interface_adapter.SessionViewModel;
import use_case.edit_class_times.ClassTimesOutputBoundary;

/** Publishes results on the UI executor only for the account that is still signed in. */
public final class ClassTimesPresenter implements ClassTimesOutputBoundary {
    private final ClassTimesViewModel viewModel;
    private final SessionViewModel session;
    private final Executor uiExecutor;

    public ClassTimesPresenter(ClassTimesViewModel viewModel, SessionViewModel session, Executor uiExecutor) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.session = Objects.requireNonNull(session);
        this.uiExecutor = Objects.requireNonNull(uiExecutor);
    }

    @Override
    public void present(String userId, String text, String message, boolean error) {
        uiExecutor.execute(() -> {
            if (session.getState().isLoggedIn() && session.getState().getUserId().equals(userId)) {
                viewModel.setState(new ClassTimesState(userId, text, message, error));
                viewModel.firePropertyChanged();
            }
        });
    }
}
