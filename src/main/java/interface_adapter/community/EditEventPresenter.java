package interface_adapter.community;

import java.util.Objects;

import use_case.edit_event.EditEventOutputBoundary;
import use_case.edit_event.EditEventOutputData;

/**
 * Presenter for editing an event the student organized.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class EditEventPresenter implements EditEventOutputBoundary {

    private final CommunityEventsViewModel viewModel;

    public EditEventPresenter(CommunityEventsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    }

    @Override
    public void prepareSuccessView(EditEventOutputData outputData) {
        CommunityFeedback.showStatus(viewModel, outputData.getMessage());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        CommunityFeedback.showError(viewModel, errorMessage);
    }
}
