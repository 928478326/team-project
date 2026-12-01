package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.time.Clock;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import app.AppBuilder;
import app.InMemoryDataAccessBundle;

/** Exercises the same modal window across three votes and the cooldown on the next entry. */
class IntroductionPopupTest {
    @Test
    void threeCardsCloseOnePopupAndMessagesStaysInTheTopBar() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var campus = new InMemoryDataAccessBundle();
        final JFrame frame = onEdt(() -> launch(campus));
        try {
            awaitControl(() -> visiblePopup(frame) != null);
            final DiscoveryDialog popup = onEdt(() -> visiblePopup(frame));
            assertTrue(onEdt(popup::isModal));
            for (int index = 1; index <= 3; index++) {
                final int card = index;
                onEdt(() -> {
                    assertEquals(popup, visiblePopup(frame));
                    final String caption = "Introduction " + card + " of 3";
                    assertTrue(find(popup, JLabel.class, label -> caption.equals(label.getText())).isShowing());
                    clickChoice(popup, card);
                    return null;
                });
            }
            awaitControl(() -> visiblePopup(frame) == null);
            onEdt(() -> {
                final JButton messages = find(frame, JButton.class, button -> "Messages".equals(button.getText()));
                assertTrue(messages.isShowing());
                messages.doClick();
                assertTrue(find(frame, InboxPanel.class, panel -> true).isShowing());
                openProfileIntroductions(frame);
                return null;
            });
        }
        finally {
            dispose(frame);
        }
        final JFrame again = onEdt(() -> launch(campus));
        try {
            onEdt(() -> {
                assertFalse(Arrays.stream(again.getOwnedWindows()).anyMatch(Window::isShowing));
                return null;
            });
        }
        finally {
            dispose(again);
        }
    }

    private static void openProfileIntroductions(JFrame frame) {
        find(frame, JButton.class, button -> "Profile".equals(button.getText())).doClick();
        assertTrue(find(frame, JButton.class, button -> "Edit matching profile".equals(button.getText()))
                .isShowing());
        find(frame, JButton.class, button -> "Introductions".equals(button.getText())).doClick();
        assertTrue(find(frame, JButton.class, button -> "Continue introductions".equals(button.getText()))
                .isShowing());
    }

    private static void clickChoice(DiscoveryDialog dialog, int card) {
        String action = "Left / Pass";
        if (card == 2) {
            action = "Right / Like";
        }
        final String label = action;
        find(dialog, JButton.class, button -> label.equals(button.getText())).doClick();
    }

    private static JFrame launch(InMemoryDataAccessBundle campus) {
        final JFrame frame = new AppBuilder(campus, Clock.systemUTC(), AppBuilder.TORONTO_ZONE)
                .addAccountAndShellViews().addCommunityAndCalendarViews().addProfileAndRecommendView()
                .addAuthUseCases().addCommunityAndCalendarUseCases().addProfileAndRecommendUseCases()
                .preAuthenticateDevUser("henry").build();
        frame.pack();
        frame.setVisible(true);
        return frame;
    }

    private static DiscoveryDialog visiblePopup(JFrame frame) {
        return Arrays.stream(frame.getOwnedWindows()).filter(DiscoveryDialog.class::isInstance)
                .map(DiscoveryDialog.class::cast).filter(Window::isShowing).findFirst().orElse(null);
    }

    private static void dispose(JFrame frame) throws Exception {
        onEdt(() -> {
            frame.dispose();
            return null;
        });
    }
}
