package use_case.view_notifications;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import entity.Notification;

/**
 * Interactor for retrieving and organizing notifications.
 */
public final class ViewNotificationsInteractor implements ViewNotificationsInputBoundary {
    private static final Comparator<Notification> NOTIFICATION_ORDER =
            Comparator.comparing(Notification::getCreatedAt)
                    .reversed().thenComparing(Notification::getNotificationId);

    private final ViewNotificationsDataAccessInterface dataAccess;
    private final ViewNotificationsOutputBoundary outputBoundary;

    public ViewNotificationsInteractor(ViewNotificationsDataAccessInterface dataAccess,
            ViewNotificationsOutputBoundary outputBoundary) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.outputBoundary = Objects.requireNonNull(outputBoundary);
    }

    @Override
    public void execute(ViewNotificationsInputData inputData) {
        final String userId = inputData.getUserId();
        if (userId.isEmpty()) {
            outputBoundary.prepareFailView(userId, "Sign in to view your notifications.");
        }
        else {
            loadNotifications(userId);
        }
    }

    private void loadNotifications(String userId) {
        List<Notification> notifications;
        try {
            notifications = new ArrayList<>(dataAccess.findNotificationsByUser(userId));
        }
        catch (IllegalStateException exception) {
            notifications = null;
        }
        if (notifications == null) {
            outputBoundary.prepareFailView(userId, "Could not load notifications. Please try again.");
        }
        else {
            presentNotifications(userId, notifications);
        }
    }

    private void presentNotifications(String userId, List<Notification> notifications) {
        notifications.sort(NOTIFICATION_ORDER);
        final long unreadCount = notifications.stream()
                .filter(notification -> !notification.isRead()).count();
        final List<ViewNotificationsOutputData.NotificationItem> items = notifications.stream()
                .map(ViewNotificationsOutputData.NotificationItem::new).collect(Collectors.toList());
        outputBoundary.prepareSuccessView(new ViewNotificationsOutputData(userId, items, unreadCount));
    }
}
