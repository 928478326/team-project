package view;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.time.Clock;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.AppBuilder;
import app.SqliteDataAccessBundle;
import entity.Community;

/** Exercises the account-to-shell transition with the persistent event adapter wired in. */
class SqliteCommunitySignupTest {
    @Test
    void signupOpensTodayAndActivitiesLoadsCommunityChoices(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Needs a display for JFrame assembly.");
        final SqliteDataAccessBundle data = new SqliteDataAccessBundle(directory.resolve("campus.db").toString());
        final JFrame frame = onEdt(() -> {
            return new AppBuilder(data, Clock.systemUTC(), AppBuilder.TORONTO_ZONE)
                    .addAccountAndShellViews().addCommunityAndCalendarViews()
                    .addAuthUseCases().addCommunityAndCalendarUseCases().build();
        });
        try {
            final JComboBox<?> filter = onEdt(() -> {
                final CommunityEventsView community = find(frame, CommunityEventsView.class, item -> true);
                final JComboBox<?> choices = find(community, JComboBox.class,
                        item -> "All communities".equals(String.valueOf(item.getSelectedItem())));
                register(frame);
                return choices;
            });
            awaitControl(() -> {
                return find(frame, CampusAgendaView.class, view -> "today".equals(view.getViewName())).isVisible()
                        && data.loginDataAccess().findByUsername("maple").isPresent();
            });
            onEdt(() -> {
                find(frame, JButton.class, item -> "Activities".equals(item.getText())).doClick();
                return null;
            });
            awaitControl(() -> filter.getItemCount() == Community.defaultCommunities().size() + 2);
            assertTrue(data.loginDataAccess().findByUsername("maple").isPresent());
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static void register(JFrame frame) {
        final JTabbedPane tabs = find(frame, JTabbedPane.class, item -> item.indexOfTab("Sign Up") >= 0);
        tabs.setSelectedIndex(tabs.indexOfTab("Sign Up"));
        final Container form = (Container) tabs.getSelectedComponent();
        find(form, JTextField.class, item -> !(item instanceof JPasswordField)).setText("maple");
        final JPasswordField password = find(form, JPasswordField.class, item -> true);
        password.setText("campus-study-2026");
        find(form, JPasswordField.class, item -> item != password).setText("campus-study-2026");
        find(form, JButton.class, item -> "Create Account".equals(item.getText())).doClick();
    }
}
