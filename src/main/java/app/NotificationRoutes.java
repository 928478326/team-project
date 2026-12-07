package app;

import java.util.Objects;

import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.community.CommunityEventsViewModel;
import view.MainShellView;

/** Routes to available feature tabs; target-level navigation awaits the shared route API. */
final class NotificationRoutes {
    private final MainShellView shell;

    NotificationRoutes(MainShellView shell) {
        this.shell = Objects.requireNonNull(shell);
    }

    boolean open(String type, String targetId) {
        boolean opened = false;
        if (!targetId.startsWith("demo-")) {
            opened = openFeature(type);
        }
        return opened;
    }

    private boolean openFeature(String type) {
        boolean opened = true;
        switch (type) {
            case "FEEDBACK_REMINDER":
                shell.showTab(BuddyRatingViewModel.VIEW_NAME);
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
