package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

import interface_adapter.notifications.MarkNotificationReadController;
import interface_adapter.notifications.NotificationState;
import interface_adapter.notifications.NotificationViewModel;
import interface_adapter.notifications.ViewNotificationsController;

/** Swing notification center. All user actions pass through the corresponding controller. */
public final class NotificationPanel extends JPanel {
    private static final int HEADING = 24;
    private static final int SHEET = 6;
    private static final int MESSAGE_WIDTH = 420;
    private static final int ROW_HEIGHT = 40;
    private static final int MESSAGE_COLUMN = 2;
    private static final int REFRESH_INTERVAL_MS = 60_000;
    private final NotificationViewModel viewModel;
    private final MarkNotificationReadController readController;
    private final Executor worker;
    private final JLabel summary = new JLabel();
    private final JLabel status = new JLabel();
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton readButton = new JButton("Mark as read");
    private final JButton openButton = new JButton("Open related page");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Status", "Type", "Message", "Received"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final Timer timer = new Timer(REFRESH_INTERVAL_MS, event -> {
        refreshData();
    });
    private Consumer<String> refreshAction;
    private BiPredicate<String, String> openAction;
    private List<NotificationState.NotificationRow> displayedRows = List.of();
    private String displayedOwner = "";
    private boolean readPending;
    private boolean refreshPending;

    public NotificationPanel(NotificationViewModel viewModel, ViewNotificationsController viewController,
            MarkNotificationReadController readController, Executor worker) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.refreshAction = Objects.requireNonNull(viewController)::execute;
        this.readController = Objects.requireNonNull(readController);
        this.worker = Objects.requireNonNull(worker);
        buildLayout();
        bindActions();
        render();
    }

    private void buildLayout() {
        setLayout(new BorderLayout(0, CampusStyle.PAD));
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE, CampusStyle.PAGE_BOTTOM,
                CampusStyle.PAGE));
        final JPanel header = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        header.setOpaque(false);
        summary.putClientProperty("html.disable", true);
        summary.setFont(CampusStyle.display(HEADING));
        summary.setForeground(CampusStyle.INK);
        header.add(summary, BorderLayout.CENTER);
        header.add(buildActions(), BorderLayout.EAST);
        table.setName("notificationTable");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(ROW_HEIGHT);
        table.getColumnModel().getColumn(MESSAGE_COLUMN).setPreferredWidth(MESSAGE_WIDTH);
        CampusStyle.table(table);
        final JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CampusStyle.WHITE);
        final JPanel sheet = CampusStyle.panel(CampusStyle.WHITE, SHEET);
        sheet.add(scroll);
        status.putClientProperty("html.disable", true);
        status.setFont(CampusStyle.medium(CampusStyle.SMALL));
        status.setForeground(CampusStyle.MUTED);
        add(header, BorderLayout.NORTH);
        add(sheet, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    private JPanel buildActions() {
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, CampusStyle.GAP, 0));
        actions.setOpaque(false);
        refreshButton.setName("refreshNotifications");
        readButton.setName("markNotificationRead");
        openButton.setName("openNotificationTarget");
        CampusStyle.select(refreshButton, false);
        refreshButton.setIcon(new CampusIcon(CampusIcon.Shape.REFRESH, CampusStyle.BODY));
        CampusStyle.tonal(readButton);
        readButton.setIcon(new CampusIcon(CampusIcon.Shape.CHECK, CampusStyle.BODY));
        CampusStyle.select(openButton, true);
        actions.add(refreshButton);
        actions.add(readButton);
        actions.add(openButton);
        return actions;
    }

    private void bindActions() {
        refreshButton.addActionListener(event -> {
            refreshData();
        });
        readButton.addActionListener(event -> {
            markSelectedRead();
        });
        openButton.addActionListener(event -> {
            openSelected();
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
        if (!refreshPending && !userId.isEmpty()) {
            final Consumer<String> action = refreshAction;
            refreshPending = true;
            worker.execute(() -> {
                try {
                    action.accept(userId);
                }
                finally {
                    viewModel.executeOnUiThread(() -> {
                        finishRefresh(userId);
                    });
                }
            });
        }
    }

    private void finishRefresh(String previousUserId) {
        refreshPending = false;
        if (!previousUserId.equals(viewModel.currentUserId())) {
            submitRefresh();
        }
    }

    /**
     * Installs reminder synchronization before list refresh.
     * @param action refresh action accepting the current user ID
     */
    public void setRefreshAction(Consumer<String> action) {
        refreshAction = Objects.requireNonNull(action);
    }

    /**
     * Installs navigation using the notification type and target identifier.
     * @param action returns true if a destination was opened
     */
    public void setOpenAction(BiPredicate<String, String> action) {
        openAction = Objects.requireNonNull(action);
        updateActions();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timer.start();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void openSelected() {
        final int selected = table.getSelectedRow();
        final NotificationState state = viewModel.getState();
        if (openButton.isEnabled() && hasActiveOwner() && selected >= 0 && selected < state.getRows().size()) {
            final NotificationState.NotificationRow row = state.getRows().get(selected);
            if (openAction.test(row.getType(), row.getTargetId())) {
                if (!row.isRead() && !readPending) {
                    submitRead(state.getOwnerUserId(), row.getNotificationId());
                }
            }
            else {
                status.setText("The related page is not available in this version.");
            }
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
        final String previousId = selectedNotificationId(state.getOwnerUserId());
        tableModel.setRowCount(0);
        displayedRows = List.of();
        displayedOwner = "";
        if (hasActiveOwner()) {
            displayedRows = state.getRows();
            displayedOwner = state.getOwnerUserId();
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
            restoreSelection(previousId);
        }
        else {
            summary.setText("Notifications");
            status.setText("Sign in to view notifications.");
        }
        updateActions();
    }

    private String selectedNotificationId(String owner) {
        final int selected = table.getSelectedRow();
        String selectedId = "";
        if (owner.equals(displayedOwner) && selected >= 0 && selected < displayedRows.size()) {
            selectedId = displayedRows.get(selected).getNotificationId();
        }
        return selectedId;
    }

    private void restoreSelection(String notificationId) {
        for (int index = 0; index < displayedRows.size(); index++) {
            if (displayedRows.get(index).getNotificationId().equals(notificationId)) {
                table.setRowSelectionInterval(index, index);
            }
        }
    }

    private void updateActions() {
        final List<NotificationState.NotificationRow> rows = viewModel.getState().getRows();
        final int selected = table.getSelectedRow();
        refreshButton.setEnabled(!viewModel.currentUserId().isEmpty());
        final boolean hasSelection = hasActiveOwner() && selected >= 0 && selected < rows.size();
        readButton.setEnabled(!readPending && hasSelection && !rows.get(selected).isRead());
        openButton.setEnabled(!readPending && openAction != null && hasSelection);
    }
}
