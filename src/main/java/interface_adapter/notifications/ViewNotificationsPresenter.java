package interface_adapter.notifications;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import use_case.view_notifications.ViewNotificationsOutputBoundary;
import use_case.view_notifications.ViewNotificationsOutputData;

/** Converts notification output into local-time UI rows. */
public final class ViewNotificationsPresenter implements ViewNotificationsOutputBoundary {
    private final NotificationViewModel viewModel;
    private final DateTimeFormatter formatter;

    public ViewNotificationsPresenter(NotificationViewModel viewModel, ZoneId zoneId) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.formatter = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm", Locale.ENGLISH)
                .withZone(Objects.requireNonNull(zoneId));
    }

    @Override
    public void prepareSuccessView(ViewNotificationsOutputData outputData) {
        final List<NotificationState.NotificationRow> rows = new ArrayList<>();
        for (ViewNotificationsOutputData.NotificationItem item : outputData.getNotifications()) {
            rows.add(new NotificationState.NotificationRow(item.getNotificationId(), item.getType(),
                    item.getMessage(), item.getTargetId(), formatter.format(item.getCreatedAt()), item.isRead()));
        }
        viewModel.executeOnUiThread(() -> {
            if (viewModel.currentUserId().equals(outputData.getUserId())) {
                viewModel.publish(new NotificationState(outputData.getUserId(), rows, ""));
            }
        });
    }

    @Override
    public void prepareFailView(String userId, String errorMessage) {
        viewModel.executeOnUiThread(() -> {
            if (viewModel.currentUserId().equals(userId)) {
                final NotificationState previous = viewModel.getState();
                List<NotificationState.NotificationRow> rows = List.of();
                if (previous.getOwnerUserId().equals(userId)) {
                    rows = previous.getRows();
                }
                viewModel.publish(new NotificationState(userId, rows, errorMessage));
            }
        });
    }
}
