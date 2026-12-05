package interface_adapter.notifications;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import use_case.mark_notification_read.MarkNotificationReadOutputBoundary;
import use_case.mark_notification_read.MarkNotificationReadOutputData;

/** Updates an already displayed row only after successful persistence. */
public final class MarkNotificationReadPresenter implements MarkNotificationReadOutputBoundary {
    private final NotificationViewModel viewModel;

    public MarkNotificationReadPresenter(NotificationViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(MarkNotificationReadOutputData outputData) {
        viewModel.executeOnUiThread(() -> {
            applyReadResult(outputData);
        });
    }

    private void applyReadResult(MarkNotificationReadOutputData outputData) {
        final String userId = outputData.getUserId();
        if (isCurrentOwner(userId)) {
            final List<NotificationState.NotificationRow> rows = new ArrayList<>();
            for (NotificationState.NotificationRow row : viewModel.getState().getRows()) {
                if (row.getNotificationId().equals(outputData.getNotificationId())) {
                    rows.add(row.withRead());
                }
                else {
                    rows.add(row);
                }
            }
            viewModel.publish(new NotificationState(userId, rows, ""));
        }
    }

    @Override
    public void prepareFailView(String userId, String errorMessage) {
        viewModel.executeOnUiThread(() -> {
            if (isCurrentOwner(userId)) {
                viewModel.publish(new NotificationState(userId, viewModel.getState().getRows(), errorMessage));
            }
        });
    }

    private boolean isCurrentOwner(String userId) {
        return viewModel.currentUserId().equals(userId)
                && viewModel.getState().getOwnerUserId().equals(userId);
    }
}
