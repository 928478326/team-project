package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextArea;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import app.AppBuilder;
import app.InMemoryDataAccessBundle;
import data_access.social.CardStore;
import use_case.social_profile.ProfileForm;

class CalendarProfileNavigationTest {
    private static final String EVENT = "CSC207 Final Review @ Bahen";
    private static final String JAMES = "u-james";
    private static final String PROFILE = "James - View profile";
    private static final String BACK = "Back to activity";

    @Test
    void calendarRestoresTheSameRosterAndRechecksProfileVisibilityOnEveryVisit() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var clock = Clock.fixed(Instant.parse("2026-11-30T17:00:00Z"), ZoneOffset.UTC);
        final var campus = new InMemoryDataAccessBundle(clock);
        campus.joinEventDataAccess().joinAtomically("u-henry", "e-csc207-review", clock.instant());
        final var cards = new CardStore(campus.socialTransactions());
        final var current = cards.read(JAMES);
        final var photos = List.of(current.getPhotos().get(0), cards.read("u-gracie").getPhotos().get(0));
        cards.write(JAMES, answers(current, ProfileForm.PUBLIC, photos));
        final JFrame frame = onEdt(() -> {
            final JFrame app = new AppBuilder(campus, clock, AppBuilder.TORONTO_ZONE)
                    .addAccountAndShellViews().addCommunityAndCalendarViews().addProfileAndRecommendView()
                    .addAuthUseCases().addCommunityAndCalendarUseCases().addProfileAndRecommendUseCases()
                    .preAuthenticateDevUser("henry").build();
            app.pack();
            app.setVisible(true);
            return app;
        });
        try {
            click(frame, "My plans");
            click(frame, "Calendar");
            waitFor(() -> button(frame, EVENT));
            click(frame, EVENT);
            waitFor(() -> person(frame));
            final var roster = onEdt(() -> find(frame, CalendarActivityPage.class, Component::isShowing));
            openJames(frame);
            waitFor(() -> find(frame, JTextArea.class, text -> text.isShowing() && "James".equals(text.getText())));
            onEdt(() -> {
                assertFalse(Arrays.stream(frame.getOwnedWindows()).anyMatch(Window::isShowing));
                assertFalse(button(frame, "Previous").isEnabled());
                button(frame, "Next").doClick();
                assertFalse(button(frame, "Next").isEnabled());
                assertTrue(button(frame, "Previous").isEnabled());
                return null;
            });
            click(frame, BACK);
            assertSame(roster, onEdt(() -> find(frame, CalendarActivityPage.class, Component::isShowing)));
            cards.write(JAMES, answers(current, ProfileForm.PRIVATE, photos));
            openJames(frame);
            final String privateMessage = "This profile is private.";
            waitFor(() -> find(frame, JLabel.class, label -> privateMessage.equals(label.getText())));
            click(frame, BACK);
            assertSame(roster, onEdt(() -> find(frame, CalendarActivityPage.class, Component::isShowing)));
            click(frame, "Back to calendar");
            assertEquals(EVENT, onEdt(() -> button(frame, EVENT).getText()));
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static ProfileForm answers(ProfileForm current, String visibility, List<String> photos) {
        return new ProfileForm(current.getGoals(), current.getInterests(), current.getFormats(), visibility,
                current.getBio(), photos, current.getAvailability());
    }

    private static void waitFor(Supplier<Component> element) throws Exception {
        awaitControl(() -> {
            boolean visible;
            try {
                visible = element.get().isShowing();
            }
            catch (AssertionError ex) {
                visible = false;
            }
            return visible;
        });
    }

    private static JButton person(JFrame frame) {
        return find(frame, JButton.class, button -> {
            return button.isShowing() && PROFILE.equals(button.getAccessibleContext().getAccessibleName());
        });
    }

    private static void openJames(JFrame frame) throws Exception {
        onEdt(() -> {
            person(frame).doClick();
            return null;
        });
    }

    private static JButton button(JFrame frame, String label) {
        return find(frame, JButton.class, item -> item.isShowing() && label.equals(item.getText()));
    }

    private static void click(JFrame frame, String label) throws Exception {
        onEdt(() -> {
            button(frame, label).doClick();
            return null;
        });
    }
}
