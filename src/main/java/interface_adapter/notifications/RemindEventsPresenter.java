package interface_adapter.notifications;

import java.util.Objects;
import java.util.function.Consumer;

import use_case.remind_events.RemindEventsOutputBoundary;

/** Refreshes the list after synchronization and preserves any reminder error. */
public final class RemindEventsPresenter implements RemindEventsOutputBoundary {
    private final NotificationViewModel model;
    private final Consumer<String> reload;

    public RemindEventsPresenter(NotificationViewModel model, Consumer<String> reload) {
        this.model = Objects.requireNonNull(model);
        this.reload = Objects.requireNonNull(reload);
    }

    @Override
    public void prepareSuccessView(String userId) {
        if (model.currentUserId().equals(userId)) {
            reload.accept(userId);
        }
    }

    @Override
    public void prepareFailView(String userId, String errorMessage) {
        if (model.currentUserId().equals(userId)) {
            reload.accept(userId);
            final NotificationState current = model.getState();
            if (current.getOwnerUserId().equals(userId)) {
                model.publish(new NotificationState(userId, current.getRows(), errorMessage));
            }
        }
    }
}
