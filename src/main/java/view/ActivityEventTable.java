package view;

import java.util.List;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Displays the event rows delivered by the presenter and retains a selected event across refreshes. */
final class ActivityEventTable extends JTable {
    private static final String[] COLUMNS = {"When", "Community", "Event", "Organizer", "Spots", "Status"};
    private static final int[] COLUMN_WIDTHS = {130, 80, 220, 90, 55, 70};

    ActivityEventTable() {
        super(new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(COLUMN_WIDTHS[i]);
        }
    }

    void showRows(List<EventRow> rows, String previouslySelected) {
        final var tableModel = (DefaultTableModel) getModel();
        tableModel.setRowCount(0);
        int reselect = -1;
        for (int i = 0; i < rows.size(); i++) {
            final EventRow row = rows.get(i);
            tableModel.addRow(new Object[] {
                row.getStartsAtDisplay(),
                row.getCommunityName(),
                row.getTitle(),
                row.getCreatorDisplayName(),
                row.getJoinedCount() + "/" + row.getCapacity(),
                statusText(row),
            });
            if (row.getEventId().equals(previouslySelected)) {
                reselect = i;
            }
        }
        if (reselect >= 0) {
            setRowSelectionInterval(reselect, reselect);
        }
    }

    private static String statusText(EventRow row) {
        final String text;
        if (row.isJoinedByCurrentUser()) {
            text = "Joined";
        }
        else if (!row.isOpenForJoin()) {
            text = "Started";
        }
        else if (row.isFull()) {
            text = "Full";
        }
        else {
            text = "Open";
        }
        return text;
    }

}
