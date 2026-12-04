package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.event.ActionEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javax.swing.KeyStroke;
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
        final List<Object> opened = new ArrayList<>();
        feed.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, change -> opened.add(change.getNewValue()));

        model.firePropertyChanged();
        assertEquals(List.of(), opened);
        final var card = SwingTestSupport.find(feed, ActivityTile.class, item -> true);
        card.doClick();
        assertEquals(List.of(row), opened);
        final Object press = card.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
        final Object release = card.getInputMap().get(KeyStroke.getKeyStroke("released ENTER"));
        card.getActionMap().get(press).actionPerformed(new ActionEvent(card, ActionEvent.ACTION_PERFORMED, "press"));
        card.getActionMap().get(release).actionPerformed(
                new ActionEvent(card, ActionEvent.ACTION_PERFORMED, "release"));
        assertEquals(List.of(row, row), opened);
    }
}
