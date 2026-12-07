package app;

import java.util.Objects;
import java.util.function.Predicate;

import interface_adapter.community.CommunityEventsViewModel;
import view.MainShellView;

/** Opens feedback reminders for their specific meetup and activity updates in the community. */
final class NotificationRoutes {
    private final MainShellView shell;

    private final Predicate<String> feedback;

    NotificationRoutes(MainShellView shell, Predicate<String> feedback) {
        this.feedback = feedback;
        this.shell = Objects.requireNonNull(shell);
    }

    boolean open(String type, String targetId) {
        boolean opened = false;
        if (!targetId.startsWith("demo-")) {
            opened = openFeature(type, targetId);
        }
        return opened;
    }

    private boolean openFeature(String type, String targetId) {
        boolean opened = true;
        switch (type) {
            case "FEEDBACK_REMINDER":
                opened = feedback.test(targetId);
                break;
            case "EVENT_JOINED":
            case "EVENT_LEFT":
            case "EVENT_UPDATED":
            case "EVENT_CANCELLED":
            case "EVENT_REMINDER":
                shell.showTab(CommunityEventsViewModel.VIEW_NAME);
                break;
            default:
                opened = false;
                break;
        }
        return opened;
    }
}
