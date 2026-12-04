package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.ViewRateableBuddiesController;
import interface_adapter.buddy_rating.ViewRateableBuddiesPresenter;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.SharedMeetup;

class MeetupFeedbackRefreshTest {
    private final List<RateableBuddyItem> available = new CopyOnWriteArrayList<>();
    private BuddyRatingView view;
    private BuddyRatingTable table;
    private JPanel host;

    @Test
    void draftSurvivesRefreshingTheListAfterAnotherMeetup() throws Exception {
        available.add(pending("first"));
        try {
            onEdt(this::openRatings);
            awaitControl(() -> table.getRowCount() == 1 && table.isEnabled());
            onEdt(() -> {
                assertTrue(view.isShowing());
                find(view, JButton.class, item -> "Finish meetup".equals(item.getText())).doClick();
                combo("Recommendation score").setSelectedItem(5);
                view.setVisible(false);
                assertFalse(view.isShowing());
                available.add(0, pending("second"));
                view.refreshData();
                return null;
            });
            awaitControl(() -> table.getRowCount() == 2 && table.isEnabled());
            onEdt(() -> {
                view.setVisible(true);
                assertEquals("second", table.getValueAt(0, 1));
                assertEquals("first", table.selectedBuddy().getEventId());
                assertTrue(combo("Recommendation score").isShowing());
                assertEquals(5, combo("Recommendation score").getSelectedItem());
                return null;
            });
        }
        finally {
            onEdt(() -> {
                if (host != null) {
                    host.removeNotify();
                }
                return null;
            });
        }
    }

    private Void openRatings() {
        final BuddyRatingViewModel model = new BuddyRatingViewModel();
        final SessionViewModel session = new SessionViewModel();
        session.setState(SessionState.loggedIn("author", "author", "Author"));
        final ViewRateableBuddiesPresenter presenter = new ViewRateableBuddiesPresenter(model, ZoneOffset.UTC);
        view = new BuddyRatingView(model, session);
        view.setViewRateableBuddiesController(new ViewRateableBuddiesController(
                input -> presenter.prepareSuccessView(new ViewRateableBuddiesOutputData(available))));
        host = new JPanel();
        host.add(view);
        host.addNotify();
        table = find(view, BuddyRatingTable.class, item -> true);
        view.refreshData();
        return null;
    }

    private JComboBox<?> combo(String name) {
        return find(view, JComboBox.class, choice -> name.equals(choice.getName()));
    }

    private static RateableBuddyItem pending(String event) {
        return new RateableBuddyItem(new SharedMeetup(event, event, Instant.EPOCH), "same-buddy", "Alex", null);
    }
}
