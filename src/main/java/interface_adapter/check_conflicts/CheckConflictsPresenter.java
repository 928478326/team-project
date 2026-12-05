package interface_adapter.check_conflicts;

import java.util.List;
import java.util.Objects;

import use_case.check_conflicts.CheckConflictsOutputBoundary;
import use_case.check_conflicts.CheckConflictsOutputData;

/** Converts use-case output into state for the Swing confirmation prompt. */
public final class CheckConflictsPresenter implements CheckConflictsOutputBoundary {
    private final CheckConflictsViewModel viewModel;

    public CheckConflictsPresenter(CheckConflictsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(CheckConflictsOutputData outputData) {
        publish(new ConflictCheckState(outputData.getConflicts(), outputData.getLimitations(), ""));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish(new ConflictCheckState(List.of(), List.of(), errorMessage));
    }

    private void publish(ConflictCheckState result) {
        viewModel.setState(result);
        viewModel.firePropertyChanged();
    }
}
