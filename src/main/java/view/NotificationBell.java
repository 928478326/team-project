package view;

import java.util.Objects;

import javax.swing.JButton;

import interface_adapter.notifications.NotificationViewModel;

/** Header action showing the active account's unread notification count. */
public final class NotificationBell extends JButton {
    private static final int ICON = 18;
    private final NotificationViewModel viewModel;

    public NotificationBell(NotificationViewModel viewModel, Runnable onOpen) {
        this.viewModel = Objects.requireNonNull(viewModel);
        Objects.requireNonNull(onOpen);
        setIcon(new CampusIcon(CampusIcon.Shape.BELL, ICON));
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
        final String label = "Notifications (" + unread;
        setText(label + ")");
        getAccessibleContext().setAccessibleName(label + ")");
        setToolTipText(label + " unread)");
        setEnabled(!viewModel.currentUserId().isEmpty());
    }
}
