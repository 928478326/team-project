package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;
import static view.SwingTestSupport.search;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import app.AppBuilder;
import app.InMemoryDataAccessBundle;
import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;

/** Goes from the first recommendation to the same activity and back to a confirmed plan. */
class CampusNavigationTest {
    @Test
    void renameRefreshesHeaderWithoutLeavingProfileOrItsOpenDetail() throws Exception {
        onEdt(() -> {
            checkRename();
            return null;
        });
    }

    private static void checkRename() {
        final var session = new SessionViewModel();
        final var shell = new MainShellView(session);
        final var profile = new JPanel();
        shell.addFeatureTab(CampusRoute.TODAY.key(), "Today", new JPanel(), null);
        shell.addFeatureTab(CampusRoute.PROFILE.key(), "Profile", profile, null);
        session.setState(SessionState.loggedIn("id", "student", "Old name"));
        session.firePropertyChanged();
        shell.showTab(CampusRoute.PROFILE.key());
        final var detail = new JPanel();
        shell.showDetail(detail, "Back");
        session.setState(session.getState().withDisplayName("New name"));
        session.firePropertyChanged();
        find(shell, JButton.class, button -> "New name / Profile and privacy".equals(button.getToolTipText()));
        assertTrue(javax.swing.SwingUtilities.isDescendingFrom(detail, shell));
        shell.back();
        assertTrue(profile.isVisible());
    }

    @Test
    void joiningFromTodayUpdatesTheCalendarAndKeepsCourseTimesReachable() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final Clock clock = Clock.fixed(Instant.parse("2026-11-30T17:00:00Z"), ZoneOffset.UTC);
        final var data = new InMemoryDataAccessBundle(clock);
        final String title = "Afternoon study group";
        data.createEventDataAccess().saveEvent(new Event("same-day", "study", "u-james", title, "", 4,
                clock.instant().plusSeconds(3600)));
        final JFrame frame = onEdt(() -> build(data, clock));
        try {
            final CampusAgendaView today = onEdt(() -> agenda(frame, "today"));
            awaitControl(() -> today.isShowing() && !today.isLoading());
            onEdt(() -> {
                click(frame, "View activity");
                click(frame, "Join event");
                return null;
            });
            acceptScheduleCheck();
            awaitControl(() -> confirmed(frame));
            onEdt(() -> {
                click(frame, "View in My plans");
                return null;
            });
            awaitControl(() -> {
                return search(frame, JButton.class, button -> button.isShowing() && title.equals(button.getText()))
                        != null;
            });
            onEdt(() -> {
                click(frame, title);
                click(frame, "Manage activity");
                assertTrue(confirmed(frame));
                click(frame, "My plans");
                click(frame, "Course times");
                assertTrue(find(frame, ClassTimesPanel.class, panel -> panel.isShowing()).isShowing());
                click(frame, "Today");
                return null;
            });
            awaitControl(() -> today.isShowing() && !today.isLoading());
            onEdt(() -> {
                final JLabel next = find(today, JLabel.class, label -> label.getText().startsWith("Your next plan"));
                assertEquals("Your next plan    /    Study", next.getText());
                return null;
            });
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    @Test
    void todayOpensUpcomingPersonalPicksAfterBrowsingThePastCatalog() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final Clock clock = Clock.fixed(Instant.parse("2026-11-30T17:00:00Z"), ZoneOffset.UTC);
        final JFrame frame = onEdt(() -> build(new InMemoryDataAccessBundle(clock), clock));
        try {
            awaitControl(() -> {
                return search(frame, JButton.class,
                        button -> button.isShowing() && "View pick".equals(button.getText())) != null;
            });
            onEdt(() -> {
                checkPersonalPicks(frame);
                return null;
            });
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static void checkPersonalPicks(JFrame frame) {
        final var home = find(frame, TodayForYou.class, item -> item.isShowing());
        assertTrue(find(home, JButton.class, item -> "View pick".equals(item.getText())).isShowing());
        click(frame, "See all picks");
        click(frame, "All activities");
        final var range = find(frame, JComboBox.class, item -> item.isShowing());
        range.setSelectedItem("Past");
        click(frame, "Today");
        click(frame, "See all picks");
        assertEquals("Upcoming", range.getSelectedItem());
        assertTrue(find(frame, JButton.class, item -> "For you".equals(item.getText())).isSelected());
        final var tile = find(frame, ActivityTile.class, item -> item.isShowing());
        assertTrue(find(tile, JLabel.class, item -> item.getText().endsWith("/   For you")).isShowing());
    }

    @Test
    void recommendedActivityCanBeJoinedAndReturningKeepsTheFilter() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final Clock clock = Clock.fixed(Instant.parse("2026-11-30T17:00:00Z"), ZoneOffset.UTC);
        final JFrame frame = onEdt(() -> build(new InMemoryDataAccessBundle(clock), clock));
        try {
            onEdt(() -> {
                click(frame, "Activities");
                openStudyActivity(frame);
                click(frame, "Join event");
                return null;
            });
            acceptScheduleCheck();
            awaitControl(() -> confirmed(frame));
            onEdt(() -> {
                click(frame, "View in My plans");
                return null;
            });
            awaitControl(() -> {
                return search(frame, CalendarMonthPicker.class, button -> {
                    return button.isShowing() && button.getText().startsWith("December 2026");
                }) != null;
            });
            onEdt(() -> {
                click(frame, "Activities");
                assertTrue(confirmed(frame));
                click(frame, "Cancel RSVP");
                assertTrue(find(frame, JButton.class, item -> item.isShowing() && "Join event".equals(item.getText()))
                        .isEnabled());
                click(frame, "Back to activities");
                checkReturningFeed(frame);
                return null;
            });
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static boolean confirmed(JFrame frame) {
        final JLabel status = search(frame, JLabel.class, label -> {
            return label.isShowing() && label.getText().endsWith("You're going");
        });
        return status != null && search(frame, JButton.class, button -> {
            return button.isShowing() && "Join event".equals(button.getText());
        }) == null;
    }

    private static void checkReturningFeed(JFrame frame) {
        assertTrue(find(frame, JButton.class, button -> "For you".equals(button.getText())).isSelected());
        assertEquals(2, find(frame, ActivityFeed.class, panel -> panel.isShowing()).getComponentCount());
        click(frame, "Sports");
        click(frame, "Show all activities");
        assertEquals(3, find(frame, ActivityFeed.class, panel -> panel.isShowing()).getComponentCount());
    }

    private static void acceptScheduleCheck() throws Exception {
        awaitControl(() -> scheduleDialog() != null);
        onEdt(() -> {
            final JOptionPane pane = find(scheduleDialog(), JOptionPane.class, item -> item.isShowing());
            assertEquals(JOptionPane.YES_NO_OPTION, pane.getOptionType());
            pane.setValue(JOptionPane.YES_OPTION);
            return null;
        });
    }

    private static JDialog scheduleDialog() {
        return Arrays.stream(Window.getWindows()).filter(window -> window instanceof JDialog && window.isShowing())
                .map(JDialog.class::cast).filter(dialog -> "Schedule check".equals(dialog.getTitle()))
                .findFirst().orElse(null);
    }

    private static void openStudyActivity(JFrame frame) {
        find(frame, ActivityTile.class, tile -> {
            return tile.isShowing() && tile.getAccessibleContext().getAccessibleName().contains("CSC207");
        }).doClick();
    }

    private static JFrame build(InMemoryDataAccessBundle data, Clock clock) {
        final JFrame frame = new AppBuilder(data, clock, AppBuilder.TORONTO_ZONE)
                .addAccountAndShellViews().addCommunityAndCalendarViews().addCourseMatchAndRatingViews()
                .addAuthUseCases().addCommunityAndCalendarUseCases().addCourseMatchAndRatingUseCases()
                .preAuthenticateDevUser("henry").build();
        frame.pack();
        frame.setVisible(true);
        return frame;
    }

    private static CampusAgendaView agenda(JFrame frame, String name) {
        return find(frame, CampusAgendaView.class, view -> name.equals(view.getViewName()));
    }

    private static void click(JFrame frame, String label) {
        find(frame, JButton.class, button -> button.isShowing() && label.equals(button.getText())).doClick();
    }
}
