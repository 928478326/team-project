package interface_adapter.community;

/**
 * Shows the result of an event action (leave, edit or cancel) as feedback on the Community page.
 *
 * <p>Only the message changes here. The view reloads the list after an action, so seat counts and
 * event details always come from storage.
 */
final class CommunityFeedback {

    private CommunityFeedback() {
    }

    /**
     * Shows a confirmation and clears any earlier error.
     *
     * @param viewModel Community page view model
     * @param message confirmation to show
     */
    static void showStatus(CommunityEventsViewModel viewModel, String message) {
        final CommunityEventsState state = viewModel.getState();
        state.setErrorMessage("");
        state.setClearCreateForm(false);
        state.setStatusMessage(message);
        viewModel.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }

    /**
     * Shows an error and clears any earlier confirmation.
     *
     * @param viewModel Community page view model
     * @param errorMessage error to show
     */
    static void showError(CommunityEventsViewModel viewModel, String errorMessage) {
        final CommunityEventsState state = viewModel.getState();
        state.setStatusMessage("");
        state.setClearCreateForm(false);
        state.setErrorMessage(errorMessage);
        viewModel.firePropertyChanged(CommunityEventsViewModel.FEEDBACK_PROPERTY);
    }
}
