package view;

import java.util.Objects;

import javax.swing.JButton;

import interface_adapter.notifications.NotificationViewModel;

/** Header action showing the active account's unread notification count. */
public final class NotificationBell extends JButton {
    private static final String BELL = "\uD83D\uDD14";
    private final NotificationViewModel viewModel;

    public NotificationBell(NotificationViewModel viewModel, Runnable onOpen) {
        this.viewModel = Objects.requireNonNull(viewModel);
        Objects.requireNonNull(onOpen);
        CampusButtonStyle.install(this);
        setName("notificationBell");
        setToolTipText("Open notification center");
        addActionListener(event -> {
            onOpen.run();
        });
        viewModel.addPropertyChangeListener(event -> {
            refreshLabel();
        });
        refreshLabel();
    }

    private void refreshLabel() {
        final long unread = viewModel.getState().getUnreadCount();
        setText(BELL + " (" + unread + ")");
        getAccessibleContext().setAccessibleName("Notifications (" + unread + ")");
        setToolTipText("Notifications (" + unread + " unread)");
        setEnabled(!viewModel.currentUserId().isEmpty());
    }
}
