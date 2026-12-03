package interface_adapter.class_times;

import java.util.Objects;

import interface_adapter.SessionViewModel;
import use_case.edit_class_times.ClassTimesOutputBoundary;

/** Publishes results only for the account that is still signed in. */
public final class ClassTimesPresenter implements ClassTimesOutputBoundary {
    private final ClassTimesViewModel viewModel;
    private final SessionViewModel session;

    public ClassTimesPresenter(ClassTimesViewModel viewModel, SessionViewModel session) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.session = Objects.requireNonNull(session);
    }

    @Override
    public void present(String userId, String text, String message, boolean error) {
        if (session.getState().isLoggedIn() && session.getState().getUserId().equals(userId)) {
            viewModel.setState(new ClassTimesState(userId, text, message, error));
            viewModel.firePropertyChanged();
        }
    }
}
