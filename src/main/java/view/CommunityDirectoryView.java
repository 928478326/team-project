package view;

import java.awt.BorderLayout;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import interface_adapter.SessionViewModel;
import interface_adapter.ViewModel;
import interface_adapter.community_directory.CommunityDirectoryController;
import interface_adapter.community_directory.CommunityDirectoryState;
import interface_adapter.community_directory.CommunityDirectoryState.Row;
import interface_adapter.recommendation_history.VisibleImpressionController;

/** Ranked community directory with a deliberate action to open the selected event feed. */
public final class CommunityDirectoryView extends JPanel {
    private static final int GAP = 8;
    private static final int MARGIN = 12;
    private static final int HEAD_ROOM = MARGIN + 6;
    private final SessionViewModel session;
    private final DefaultTableModel model = new DefaultTableModel(new String[] {"Community", "Why it's listed"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JScrollPane scroll = new JScrollPane(table);
    private final JButton open = new JButton("Browse events");
    private final JLabel message = new JLabel(" ");
    private List<Row> rows = List.of();
    private String actor = "";
    private CommunityDirectoryController controller;
    private RecommendationExposure exposure;

    public CommunityDirectoryView(ViewModel<CommunityDirectoryState> results, SessionViewModel session,
            Consumer<String> browse, Runnable back) {
        super(new BorderLayout(0, CampusStyle.GAP + 2));
        this.session = session;
        setBackground(CampusStyle.PAPER);
        final JButton refresh = CampusStyle.button("Refresh communities", this::refreshData, false);
        refresh.setIcon(new CampusIcon(CampusIcon.Shape.REFRESH, CampusStyle.BODY));
        final JButton returnButton = CampusStyle.ghost("Back to events", () -> {
            clear();
            back.run();
        });
        returnButton.setIcon(new CampusIcon(CampusIcon.Shape.ARROW_LEFT, CampusStyle.BODY));
        CampusStyle.select(open, true);
        CampusStyle.table(table);
        message.putClientProperty("html.disable", true);
        message.setFont(CampusStyle.medium(CampusStyle.SMALL));
        message.setForeground(CampusStyle.MUTED);
        final JPanel actions = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        actions.setOpaque(false);
        actions.add(AgendaCards.actions(open, refresh), BorderLayout.WEST);
        actions.add(message, BorderLayout.CENTER);
        // The refresh and return actions are attached where the buttons are created.
        open.addActionListener(event -> {
            final int selected = table.getSelectedRow();
            if (selected >= 0 && actor.equals(session.getState().getUserId())) {
                final String id = rows.get(selected).getId();
                clear();
                browse.accept(id);
            }
        });
        open.setEnabled(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getSelectionModel().addListSelectionListener(event -> open.setEnabled(table.getSelectedRow() >= 0));
        setBorder(BorderFactory.createEmptyBorder(HEAD_ROOM, CampusStyle.PAGE, MARGIN, CampusStyle.PAGE));
        final JPanel top = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        top.setOpaque(false);
        top.add(CampusStyle.label("Recommended communities", CampusStyle.HEADLINE, true), BorderLayout.WEST);
        top.add(returnButton, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        listen(results, back);
    }

    private void listen(ViewModel<CommunityDirectoryState> results, Runnable back) {
        results.addPropertyChangeListener(event -> {
            final CommunityDirectoryState state = (CommunityDirectoryState) event.getNewValue();
            onEdt(() -> {
                final boolean refined = CommunityDirectoryState.REFINED.equals(event.getPropertyName());
                if (state == results.getState() && (!refined || actor.equals(state.getActor()))) {
                    display(state, refined);
                }
            });
        });
        session.addPropertyChangeListener(event -> {
            onEdt(() -> {
                if (!actor.equals(session.getState().getUserId())) {
                    clear();
                }
                if (!session.getState().isLoggedIn() && isVisible()) {
                    back.run();
                }
            });
        });
    }

    private static void onEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        }
        else {
            SwingUtilities.invokeLater(action);
        }
    }

    /**
     * Observes only the directory rows inside the visible viewport for each ranked delivery.
     * @param impressions community impression recorder
     */
    public void enableImpressions(VisibleImpressionController impressions) {
        enableImpressions(impressions, () -> RecommendationRegion.inForeground(table));
    }

    void enableImpressions(VisibleImpressionController impressions, BooleanSupplier foreground) {
        exposure = new RecommendationExposure(table, session, impressions, this::visibleIds, foreground);
        scroll.getViewport().addChangeListener(event -> exposure.refresh());
    }

    public void setController(CommunityDirectoryController directoryController) {
        controller = directoryController;
    }

    /** Requests a fresh order for the signed-in account. */
    public void refreshData() {
        if (session.getState().isLoggedIn() && controller != null) {
            controller.refresh(session.getState().getUserId());
        }
    }

    private void display(CommunityDirectoryState state, boolean refined) {
        final int selection = table.getSelectedRow();
        String selectedId = "";
        if (refined && selection >= 0) {
            selectedId = rows.get(selection).getId();
        }
        if (refined) {
            model.setRowCount(0);
        }
        else {
            clear();
        }
        if (session.getState().isLoggedIn() && state.getActor().equals(session.getState().getUserId())) {
            actor = state.getActor();
            rows = state.getRows();
            showRows(selectedId);
            message.setText(state.getMessage());
            trackDelivery(refined);
        }
    }

    private void showRows(String selectedId) {
        for (Row row : rows) {
            model.addRow(new Object[] {row.getName(), row.getReason()});
            if (row.getId().equals(selectedId)) {
                final int index = model.getRowCount() - 1;
                table.setRowSelectionInterval(index, index);
            }
        }
    }

    private void trackDelivery(boolean refined) {
        if (exposure != null && !rows.isEmpty()) {
            if (refined) {
                exposure.refresh();
            }
            else {
                exposure.delivered(actor);
            }
        }
    }

    private List<String> visibleIds() {
        final List<String> ids = new ArrayList<>();
        final Rectangle visible = table.getVisibleRect();
        for (int index = 0; index < rows.size(); index++) {
            if (visible.intersects(table.getCellRect(index, 0, true))) {
                ids.add(rows.get(index).getId());
            }
        }
        return ids;
    }

    private void clear() {
        if (exposure != null) {
            exposure.clear();
        }
        actor = "";
        rows = List.of();
        model.setRowCount(0);
        message.setText(" ");
    }
}
