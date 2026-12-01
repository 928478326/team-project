package view;

import java.awt.event.HierarchyEvent;
import java.util.concurrent.TimeUnit;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import interface_adapter.buddy_rating.BuddyRatingState;
import interface_adapter.buddy_rating.BuddyRatingViewModel;

/** Nonmodal invitation to review unanswered buddy/meetup pairs while the signed-in shell is open. */
public final class MeetupFeedbackReminder extends JButton {
    private static final int REFRESH_MS = (int) TimeUnit.MINUTES.toMillis(1);

    /**
     * Observes the same list the Ratings page uses and opens its next unanswered survey.
     * @param shell signed-in navigation
     * @param ratings survey view
     * @param model session-scoped survey rows
     */
    public MeetupFeedbackReminder(MainShellView shell, BuddyRatingView ratings, BuddyRatingViewModel model) {
        setName("Meetup feedback reminder");
        setVisible(false);
        addActionListener(event -> {
            ratings.reviewPendingFeedback();
            shell.showTab(ratings.getViewName());
        });
        final Timer timer = new Timer(REFRESH_MS, event -> ratings.refreshIfIdle());
        shell.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                updatePolling(shell.isShowing(), ratings, timer);
            }
        });
        model.addPropertyChangeListener(event -> {
            if (BuddyRatingViewModel.ROWS_LOADED.equals(event.getPropertyName())) {
                final BuddyRatingState state = (BuddyRatingState) event.getNewValue();
                SwingUtilities.invokeLater(() -> {
                    if (shell.isShowing() && state == model.getState()) {
                        showCount(state);
                    }
                });
            }
        });
    }

    private void updatePolling(boolean showing, BuddyRatingView ratings, Timer timer) {
        if (showing) {
            ratings.refreshIfIdle();
            timer.start();
        }
        else {
            timer.stop();
            setVisible(false);
        }
    }

    private void showCount(BuddyRatingState state) {
        final long pending = state.getItems().stream().filter(item -> !item.isAnswered()).count();
        setText("Finished a meetup? Give feedback (" + pending + " pending)");
        setVisible(pending > 0);
    }
}
