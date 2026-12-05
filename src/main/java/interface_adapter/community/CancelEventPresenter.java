package interface_adapter.community;

import java.util.Objects;

import use_case.cancel_event.CancelEventOutputBoundary;
import use_case.cancel_event.CancelEventOutputData;

/**
 * Presenter for cancelling an event the student organized.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class CancelEventPresenter implements CancelEventOutputBoundary {

    private final CommunityEventsViewModel viewModel;

    public CancelEventPresenter(CommunityEventsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    }

    @Override
    public void prepareSuccessView(CancelEventOutputData outputData) {
        CommunityFeedback.showStatus(viewModel, outputData.getMessage());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        CommunityFeedback.showError(viewModel, errorMessage);
    }
}
