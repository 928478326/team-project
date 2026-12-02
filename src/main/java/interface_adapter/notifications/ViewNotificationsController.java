package interface_adapter.notifications;

import java.util.Objects;

import use_case.view_notifications.ViewNotificationsInputBoundary;
import use_case.view_notifications.ViewNotificationsInputData;

/** Loads notifications for the signed-in user supplied by the view. */
public final class ViewNotificationsController {
    private final ViewNotificationsInputBoundary interactor;

    public ViewNotificationsController(ViewNotificationsInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /**
     * Sends a request for the active account.
     * @param userId signed-in user ID supplied by the view
     */
    public void execute(String userId) {
        interactor.execute(new ViewNotificationsInputData(userId));
    }
}
