package use_case.mark_notification_read;

import java.util.Objects;

/** Validates and executes the mark-notification-read use case. */
public final class MarkNotificationReadInteractor implements MarkNotificationReadInputBoundary {
    private final MarkNotificationReadDataAccessInterface dataAccess;
    private final MarkNotificationReadOutputBoundary outputBoundary;

    public MarkNotificationReadInteractor(MarkNotificationReadDataAccessInterface dataAccess,
            MarkNotificationReadOutputBoundary outputBoundary) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.outputBoundary = Objects.requireNonNull(outputBoundary);
    }

    @Override
    public void execute(MarkNotificationReadInputData inputData) {
        final String userId = inputData.getUserId();
        final String notificationId = inputData.getNotificationId();
        if (userId.isEmpty()) {
            outputBoundary.prepareFailView(userId, "Sign in to manage your notifications.");
        }
        else if (notificationId.isEmpty()) {
            outputBoundary.prepareFailView(userId, "Choose a notification first.");
        }
        else {
            updateNotification(userId, notificationId);
        }
    }

    private void updateNotification(String userId, String notificationId) {
        boolean updated = false;
        String errorMessage = "";
        try {
            updated = dataAccess.markAsRead(userId, notificationId);
        }
        catch (IllegalStateException exception) {
            errorMessage = "Could not mark notification as read. Please try again.";
        }
        if (!errorMessage.isEmpty()) {
            outputBoundary.prepareFailView(userId, errorMessage);
        }
        else if (updated) {
            outputBoundary.prepareSuccessView(new MarkNotificationReadOutputData(userId, notificationId));
        }
        else {
            outputBoundary.prepareFailView(userId, "Notification not found.");
        }
    }
}
