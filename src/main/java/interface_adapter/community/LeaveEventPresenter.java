package interface_adapter.community;

import java.util.Objects;

import use_case.leave_event.LeaveEventOutputBoundary;
import use_case.leave_event.LeaveEventOutputData;

/**
 * Presenter for leaving a community event.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class LeaveEventPresenter implements LeaveEventOutputBoundary {

    private final CommunityEventsViewModel viewModel;

    public LeaveEventPresenter(CommunityEventsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    }

    @Override
    public void prepareSuccessView(LeaveEventOutputData outputData) {
        CommunityFeedback.showStatus(viewModel, outputData.getMessage());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        CommunityFeedback.showError(viewModel, errorMessage);
    }
}
