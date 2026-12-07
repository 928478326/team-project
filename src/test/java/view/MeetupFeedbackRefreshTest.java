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
    private MeetupBuddyPicker picker;
    private JPanel host;

    @Test
    void draftSurvivesRefreshingTheListAfterAnotherMeetup() throws Exception {
        available.add(pending("first"));
        try {
            onEdt(this::openRatings);
            awaitControl(() -> picker.getItemCount() == 1 && picker.isEnabled());
            onEdt(() -> {
                assertTrue(view.isShowing());
                find(view, JButton.class, item -> "We met".equals(item.getText())).doClick();
                combo("Recommendation score").setSelectedItem(5);
                view.setVisible(false);
                assertFalse(view.isShowing());
                addNewParticipants();
                view.refreshData();
                return null;
            });
            awaitControl(() -> picker.getItemCount() == 2 && picker.isEnabled());
            onEdt(() -> {
                view.setVisible(true);
                assertEquals("Morgan", picker.getItemAt(0));
                assertEquals("first", picker.selectedBuddy().getEventId());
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

    private void addNewParticipants() {
        available.add(0, pending("second"));
        available.add(0, new RateableBuddyItem(new SharedMeetup("first", "first", Instant.EPOCH),
                "other-buddy", "Morgan", null));
    }

    private Void openRatings() {
        final BuddyRatingViewModel model = new BuddyRatingViewModel();
        final SessionViewModel session = new SessionViewModel();
        session.setState(SessionState.loggedIn("author", "author", "Author"));
        final ViewRateableBuddiesPresenter presenter = new ViewRateableBuddiesPresenter(model, ZoneOffset.UTC);
        view = new BuddyRatingView(model, session);
        view.setViewRateableBuddiesController(new ViewRateableBuddiesController(
                input -> presenter.prepareSuccessView(new ViewRateableBuddiesOutputData(available))));
        final MainShellView shell = new MainShellView(session);
        shell.addFeatureTab("calendar", "Calendar", new JPanel(), null);
        host = shell;
        host.addNotify();
        view.openEvent(shell, "first", "first", "Back to calendar");
        picker = find(view, MeetupBuddyPicker.class, item -> true);
        return null;
    }

    private JComboBox<?> combo(String name) {
        return find(view, JComboBox.class, choice -> name.equals(choice.getName()));
    }

    private static RateableBuddyItem pending(String event) {
        return new RateableBuddyItem(new SharedMeetup(event, event, Instant.EPOCH), "same-buddy", "Alex", null);
    }
}
