package view;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Set;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

/** Recognizes mouse and keyboard actions that open the selected row's event details. */
final class EventTableActions {
    private static final Set<Integer> SELECTION_KEYS = Set.of(KeyEvent.VK_ENTER, KeyEvent.VK_SPACE, KeyEvent.VK_UP,
            KeyEvent.VK_DOWN, KeyEvent.VK_HOME, KeyEvent.VK_END, KeyEvent.VK_PAGE_UP, KeyEvent.VK_PAGE_DOWN);

    private EventTableActions() {
    }

    static void install(JTable table, Runnable openSelected) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && table.getSelectedRow() >= 0
                        && table.rowAtPoint(event.getPoint()) == table.getSelectedRow()) {
                    openSelected.run();
                }
            }
        });
        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent event) {
                if (table.getSelectedRow() >= 0 && SELECTION_KEYS.contains(event.getKeyCode())) {
                    openSelected.run();
                }
            }
        });
    }
}
