package view;

import java.awt.Rectangle;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Connects intentional event selections and visible table rows to recommendation measurements. */
final class ActivityTableGestures {
    private static final Set<Integer> SELECTION_KEYS = Set.of(KeyEvent.VK_ENTER, KeyEvent.VK_SPACE, KeyEvent.VK_UP,
            KeyEvent.VK_DOWN, KeyEvent.VK_HOME, KeyEvent.VK_END, KeyEvent.VK_PAGE_UP, KeyEvent.VK_PAGE_DOWN);
    private final JTable table;
    private final Supplier<List<EventRow>> rows;
    private final RecommendationTracking detail;
    private final Runnable opened;

    ActivityTableGestures(JTable table, Supplier<List<EventRow>> rows, RecommendationTracking detail, Runnable opened) {
        this.table = table;
        this.rows = rows;
        this.detail = detail;
        this.opened = opened;
        table.getSelectionModel().addListSelectionListener(event -> detail.clear());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && table.rowAtPoint(event.getPoint())
                        == table.getSelectedRow()) {
                    openSelected();
                }
            }
        });
        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent event) {
                if (SELECTION_KEYS.contains(event.getKeyCode())) {
                    openSelected();
                }
            }
        });
    }

    private void openSelected() {
        final int selected = table.getSelectedRow();
        final List<EventRow> items = rows.get();
        if (selected >= 0 && selected < items.size()) {
            final EventRow row = items.get(table.convertRowIndexToModel(selected));
            opened.run();
            detail.openEvent(row.getEventId(), row.getCommunityId());
        }
    }

    List<String> idsIn(Rectangle visible) {
        final List<String> ids = new ArrayList<>();
        if (!visible.isEmpty()) {
            final List<EventRow> items = rows.get();
            final int first = table.rowAtPoint(visible.getLocation());
            for (int i = first; i >= 0 && i < table.getRowCount() && i < items.size()
                    && table.getCellRect(i, 0, true).y < visible.getMaxY(); i++) {
                ids.add(items.get(table.convertRowIndexToModel(i)).getEventId());
            }
        }
        return ids;
    }
}
