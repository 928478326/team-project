package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

class CommunityFeedEventOpenedTest {
    @Test
    void onlyOpeningTheRowWithMouseOrKeyboardPublishesItsDisplayedEvent() throws Exception {
        SwingUtilities.invokeAndWait(CommunityFeedEventOpenedTest::checkGestures);
    }

    private static void checkGestures() {
        final var model = new CommunityEventsViewModel();
        final var feed = new CommunityEventsView(model, new SessionViewModel());
        final var event = new Event("e1", "study", "host", "Reading group", "", 2, Instant.EPOCH);
        final var row = new EventRow(new EventItem(event, "Study", "Host", 0, false, true), "Tomorrow");
        model.getState().setEvents(List.of(row));
        model.firePropertyChanged();
        final var list = (JPanel) ((BorderLayout) feed.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        final var scroll = (JScrollPane) ((BorderLayout) list.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        final var table = (JTable) scroll.getViewport().getView();
        final List<Object> opened = new ArrayList<>();
        feed.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, change -> opened.add(change.getNewValue()));

        table.setRowSelectionInterval(0, 0);
        model.firePropertyChanged();
        assertEquals(List.of(), opened);
        table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_RELEASED, 0, 0, 1, 1,
                1, false, MouseEvent.BUTTON1));
        assertEquals(List.of(row), opened);
        final var enter = new KeyEvent(table, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, '\n');
        for (var listener : table.getKeyListeners()) {
            listener.keyReleased(enter);
        }
        assertEquals(List.of(row, row), opened);
    }
}
