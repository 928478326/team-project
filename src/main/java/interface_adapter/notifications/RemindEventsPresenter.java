package interface_adapter.notifications;

import java.util.Objects;
import java.util.function.Consumer;

import use_case.remind_events.RemindEventsOutputBoundary;

/** Refreshes the list on the worker and publishes reminder errors on the UI thread. */
public final class RemindEventsPresenter implements RemindEventsOutputBoundary {
    private final NotificationViewModel model;
    private final Consumer<String> reload;

    public RemindEventsPresenter(NotificationViewModel model, Consumer<String> reload) {
        this.model = Objects.requireNonNull(model);
        this.reload = Objects.requireNonNull(reload);
    }

    @Override
    public void prepareSuccessView(String userId) {
        reload.accept(userId);
    }

    @Override
    public void prepareFailView(String userId, String errorMessage) {
        reload.accept(userId);
        model.executeOnUiThread(() -> {
            final NotificationState current = model.getState();
            if (model.currentUserId().equals(userId) && current.getOwnerUserId().equals(userId)) {
                model.publish(new NotificationState(userId, current.getRows(), errorMessage));
            }
        });
    }
}
