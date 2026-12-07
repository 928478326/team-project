package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.time.Clock;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.demo.DemoStudent;
import view.AccountView;
import view.MainShellView;

/** Drives two sample logins, a mutual introduction, private replies and an activity through the desktop UI. */
class PersistentDesktopFlowTest {
    private static final String EVENT = "Robarts study group";
    private static final String MESSAGE = "Shall we meet at Robarts?";
    private static final String REPLY = "See you there!";

    @Test
    void studentsCanReconnectAndSeeThePublishedActivityAcrossLaunches(@TempDir Path folder) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = folder.resolve("campus.db").toString();
        final JFrame first = open(file);
        try {
            login(first, "henry");
            onEdt(() -> {
                likeFirst(first, "Gracie");
                click(first, "+ New activity");
                click(first, "Study table");
                find(first, JTextField.class, field -> field.isShowing() && "Study table".equals(field.getText()))
                        .setText(EVENT);
                click(first, "Publish event");
                label(first, "Published \"" + EVENT + "\" for up to 4 people.");
                return null;
            });
        }
        finally {
            close(first);
        }

        final JFrame second = open(file);
        try {
            login(second, "gracie");
            onEdt(() -> {
                likeFirst(second, "Henry");
                click(second, "Activities");
                click(second, "Explore");
                label(second, EVENT);
                click(second, "Messages");
                send(second, MESSAGE);
                return null;
            });
        }
        finally {
            close(second);
        }

        final JFrame third = open(file);
        try {
            login(third, "henry");
            onEdt(() -> {
                click(third, "Messages");
                historyContains(third, "Gracie: " + MESSAGE);
                send(third, REPLY);
                click(third, "Profile");
                click(third, "Logout");
                return null;
            });
            login(third, "gracie");
            onEdt(() -> {
                click(third, "Messages");
                historyContains(third, "Henry: " + REPLY);
                return null;
            });
        }
        finally {
            close(third);
        }
    }

    private static JFrame open(String file) throws Exception {
        final var campus = SqliteDataAccessBundle.withSampleAccounts(file);
        return onEdt(() -> Main.showApplication(campus, Clock.systemUTC()));
    }

    private static void login(JFrame frame, String username) throws Exception {
        onEdt(() -> {
            final var account = find(frame, AccountView.class, panel -> panel.isShowing());
            final var name = find(account, JTextField.class,
                    field -> field.isShowing() && !(field instanceof JPasswordField));
            assertEquals("", name.getText());
            name.setText(username);
            find(account, JPasswordField.class, field -> field.isShowing()).setText(DemoStudent.PASSWORD);
            click(frame, "Log In");
            return null;
        });
        awaitControl(() -> find(frame, MainShellView.class, panel -> true).isShowing());
        onEdt(() -> {
            label(frame, "3 introductions waiting");
            return null;
        });
    }

    private static void likeFirst(JFrame frame, String name) {
        click(frame, "View introductions");
        label(frame, "Introduction 1 of 3");
        label(frame, name);
        click(frame, "Right / Like");
        click(frame, "Back to Today");
    }

    private static void send(JFrame frame, String message) {
        find(frame, JTextField.class, field -> field.isShowing() && field.isEnabled()).setText(message);
        click(frame, "Send");
        historyContains(frame, "You: " + message);
    }

    private static void historyContains(JFrame frame, String text) {
        final var history = find(frame, JTextArea.class, area -> area.isShowing() && !area.isEditable());
        assertTrue(history.getText().contains(text), history.getText());
    }

    private static void label(JFrame frame, String text) {
        find(frame, JLabel.class, label -> label.isShowing() && text.equals(label.getText()));
    }

    private static void click(JFrame frame, String text) {
        final var action = find(frame, JButton.class, button -> button.isShowing() && text.equals(button.getText()));
        assertTrue(action.isEnabled(), text);
        action.doClick();
    }

    private static void close(JFrame frame) throws Exception {
        onEdt(() -> {
            frame.dispose();
            return null;
        });
    }
}
