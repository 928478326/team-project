package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.time.Clock;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import app.AppBuilder;
import app.InMemoryDataAccessBundle;
import use_case.social_profile.ProfileForm;

/** Exercises profile navigation, the same three-card deck and the next sign-in round. */
class IntroductionPageTest {
    @Test
    void threeCardsStayInTheShellAndRetainTheirPositionAcrossProfileVisits() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var campus = new InMemoryDataAccessBundle();
        final JFrame frame = onEdt(() -> launch(campus));
        try {
            onEdt(() -> {
                click(frame, "View introductions");
                click(frame, "View profile");
                return null;
            });
            awaitControl(() -> find(frame, PublicProfilePage.class, page -> true).isShowing());
            onEdt(() -> {
                assertFalse(Arrays.stream(frame.getOwnedWindows()).anyMatch(Window::isShowing));
                click(frame, "Back to introduction");
                return null;
            });
            final DiscoveryDeck deck = onEdt(() -> find(frame, DiscoveryDeck.class, panel -> panel.isShowing()));
            for (int index = 1; index <= 3; index++) {
                final int card = index;
                onEdt(() -> {
                    assertEquals(deck, find(frame, DiscoveryDeck.class, panel -> panel.isShowing()));
                    final String caption = "Introduction " + card + " of 3";
                    assertTrue(find(deck, JLabel.class, label -> caption.equals(label.getText())).isShowing());
                    clickChoice(deck, card);
                    return null;
                });
            }
            awaitControl(() -> !deck.isShowing());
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
            openRecommendedProfile(again);
            onEdt(() -> {
                click(again, "Back to Find people");
                verifyPeopleTabs(again);
                openProfileIntroductions(again);
                assertTrue(find(again, JButton.class, item -> "Continue introductions".equals(item.getText()))
                        .isEnabled());
                return null;
            });
        }
        finally {
            dispose(again);
        }
    }

    @Test
    void optingOutDiscardsTheReservedDeckAndTodayInvitation() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final JFrame frame = onEdt(() -> launch(new InMemoryDataAccessBundle()));
        try {
            onEdt(() -> {
                openProfileIntroductions(frame);
                assertTrue(find(frame, JButton.class, item -> "Continue introductions".equals(item.getText()))
                        .isEnabled());
                click(frame, "My profile");
                return null;
            });
            awaitControl(() -> {
                return find(frame, JButton.class, item -> "Edit matching profile".equals(item.getText())).isEnabled();
            });
            onEdt(() -> {
                verifyOptOut(frame);
                click(frame, "Find people");
                return null;
            });
            awaitControl(() -> {
                return SwingTestSupport.search(frame, JLabel.class,
                        label -> label.isShowing() && "No recommendations right now".equals(label.getText())) != null;
            });
        }
        finally {
            dispose(frame);
        }
    }

    private static void verifyOptOut(JFrame frame) {
        click(frame, "Edit matching profile");
        final var form = find(frame, QuestionnairePanel.class, item -> item.isShowing());
        find(form, JComboBox.class, box -> true).setSelectedItem(ProfileForm.PRIVATE);
        click(frame, "Save matching profile");
        openProfileIntroductions(frame);
        assertFalse(find(frame, JButton.class, item -> "Continue introductions".equals(item.getText()))
                .isEnabled());
        click(frame, "Today");
        assertNull(SwingTestSupport.search(frame, JButton.class,
                item -> item.isShowing() && "View introductions".equals(item.getText())));
    }

    private static void openProfileIntroductions(JFrame frame) {
        find(frame, JButton.class, button -> "Profile".equals(button.getText())).doClick();
        assertTrue(find(frame, JButton.class, button -> "Edit matching profile".equals(button.getText()))
                .isShowing());
        find(frame, JButton.class, button -> "Introductions".equals(button.getText())).doClick();
        assertTrue(find(frame, JButton.class, button -> "Continue introductions".equals(button.getText()))
                .isShowing());
    }

    private static void verifyPeopleTabs(JFrame frame) {
        click(frame, "Course buddies");
        assertNull(SwingTestSupport.search(frame, JLabel.class, IntroductionPageTest::showsScore));
        click(frame, "Recommended people");
        assertTrue(find(frame, RecommendedPeoplePanel.class, Component::isShowing).isShowing());
    }

    private static void openRecommendedProfile(JFrame frame) throws Exception {
        onEdt(() -> {
            click(frame, "Find people");
            return null;
        });
        awaitControl(() -> {
            return SwingTestSupport.search(frame, JButton.class,
                    item -> item.isShowing() && "View profile".equals(item.getText())) != null;
        });
        onEdt(() -> {
            assertNull(SwingTestSupport.search(frame, JLabel.class, IntroductionPageTest::showsScore));
            click(frame, "View profile");
            return null;
        });
        awaitControl(() -> {
            return SwingTestSupport.search(frame, JLabel.class,
                    label -> label.isShowing() && "Public profile".equals(label.getText())) != null;
        });
    }

    private static void clickChoice(DiscoveryDeck deck, int card) {
        String action = "Left / Pass";
        if (card == 2) {
            action = "Right / Like";
        }
        final String label = action;
        find(deck, JButton.class, button -> label.equals(button.getText())).doClick();
    }

    private static boolean showsScore(JLabel label) {
        return label.isShowing() && label.getText() != null && label.getText().contains("Match score");
    }

    private static JFrame launch(InMemoryDataAccessBundle campus) {
        final JFrame frame = new AppBuilder(campus, Clock.systemUTC(), AppBuilder.TORONTO_ZONE)
                .addAccountAndShellViews().addCommunityAndCalendarViews().addCourseMatchAndRatingViews()
                .addProfileAndRecommendView()
                .addAuthUseCases().addCommunityAndCalendarUseCases().addCourseMatchAndRatingUseCases()
                .addProfileAndRecommendUseCases()
                .preAuthenticateDevUser("henry").build();
        frame.pack();
        frame.setVisible(true);
        return frame;
    }

    private static void click(JFrame frame, String label) {
        find(frame, JButton.class, button -> button.isShowing() && label.equals(button.getText())).doClick();
    }

    private static void dispose(JFrame frame) throws Exception {
        onEdt(() -> {
            frame.dispose();
            return null;
        });
    }
}
