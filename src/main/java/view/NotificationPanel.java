package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import interface_adapter.notifications.MarkNotificationReadController;
import interface_adapter.notifications.NotificationState;
import interface_adapter.notifications.NotificationViewModel;
import interface_adapter.notifications.ViewNotificationsController;

/** Swing notification center. All user actions pass through the corresponding controller. */
public final class NotificationPanel extends JPanel {
    private static final int PADDING = 12;
    private static final int MESSAGE_WIDTH = 360;
    private static final int ROW_HEIGHT = 28;
    private static final int MESSAGE_COLUMN = 2;
    private final NotificationViewModel viewModel;
    private final ViewNotificationsController viewController;
    private final MarkNotificationReadController readController;
    private final Executor worker;
    private final JLabel summary = new JLabel();
    private final JLabel status = new JLabel();
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton readButton = new JButton("Mark as read");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Status", "Type", "Message", "Received"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private boolean readPending;

    public NotificationPanel(NotificationViewModel viewModel, ViewNotificationsController viewController,
            MarkNotificationReadController readController, Executor worker) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.viewController = Objects.requireNonNull(viewController);
        this.readController = Objects.requireNonNull(readController);
        this.worker = Objects.requireNonNull(worker);
        buildLayout();
        bindActions();
        render();
    }

    private void buildLayout() {
        setLayout(new BorderLayout(PADDING, PADDING));
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
        final JPanel header = new JPanel(new BorderLayout());
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshButton.setName("refreshNotifications");
        readButton.setName("markNotificationRead");
        actions.add(refreshButton);
        actions.add(readButton);
        header.add(summary, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        table.setName("notificationTable");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(ROW_HEIGHT);
        table.getColumnModel().getColumn(MESSAGE_COLUMN).setPreferredWidth(MESSAGE_WIDTH);
        add(header, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    private void bindActions() {
        refreshButton.addActionListener(event -> {
            refreshData();
        });
        readButton.addActionListener(event -> {
            markSelectedRead();
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            updateActions();
        });
        viewModel.addPropertyChangeListener(event -> {
            render();
        });
    }

    /** Reloads notifications for the active account without blocking the UI. */
    public void refreshData() {
        if (SwingUtilities.isEventDispatchThread()) {
            submitRefresh();
        }
        else {
            SwingUtilities.invokeLater(this::submitRefresh);
        }
    }

    private void submitRefresh() {
        final String userId = viewModel.currentUserId();
        if (!userId.isEmpty()) {
            worker.execute(() -> {
                viewController.execute(userId);
            });
        }
    }

    private void markSelectedRead() {
        final int selected = table.getSelectedRow();
        final NotificationState state = viewModel.getState();
        if (!readPending && hasActiveOwner() && selected >= 0 && selected < state.getRows().size()) {
            final NotificationState.NotificationRow row = state.getRows().get(selected);
            if (!row.isRead()) {
                submitRead(state.getOwnerUserId(), row.getNotificationId());
            }
        }
    }

    private void submitRead(String userId, String notificationId) {
        readPending = true;
        updateActions();
        worker.execute(() -> {
            try {
                readController.execute(userId, notificationId);
            }
            finally {
                SwingUtilities.invokeLater(this::finishRead);
            }
        });
    }

    private void finishRead() {
        readPending = false;
        updateActions();
    }

    private boolean hasActiveOwner() {
        final String userId = viewModel.currentUserId();
        return !userId.isEmpty() && userId.equals(viewModel.getState().getOwnerUserId());
    }

    private void render() {
        final NotificationState state = viewModel.getState();
        tableModel.setRowCount(0);
        if (hasActiveOwner()) {
            for (NotificationState.NotificationRow row : state.getRows()) {
                String readStatus = "Unread";
                if (row.isRead()) {
                    readStatus = "Read";
                }
                tableModel.addRow(new Object[]{readStatus, row.getType().replace('_', ' '),
                    row.getMessage(), row.getFormattedTime()});
            }
            summary.setText("Notifications - " + state.getUnreadCount() + " unread");
            String message = state.getErrorMessage();
            if (message.isEmpty() && state.getRows().isEmpty()) {
                message = "No notifications yet.";
            }
            status.setText(message);
        }
        else {
            summary.setText("Notifications");
            status.setText("Sign in to view notifications.");
        }
        updateActions();
    }

    private void updateActions() {
        final List<NotificationState.NotificationRow> rows = viewModel.getState().getRows();
        final int selected = table.getSelectedRow();
        refreshButton.setEnabled(!viewModel.currentUserId().isEmpty());
        readButton.setEnabled(!readPending && hasActiveOwner() && selected >= 0 && selected < rows.size()
                && !rows.get(selected).isRead());
    }
}
