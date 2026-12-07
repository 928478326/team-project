package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.demo.DemoStudent;
import view.AccountView;
import view.MainShellView;

/** Verifies the presentation inbox, private replies and a published activity across real desktop launches. */
class PersistentDesktopFlowTest {
    private static final List<DemoStudent> CONTACTS = List.of(DemoStudent.GRACIE, DemoStudent.JAMES, DemoStudent.HERRY);
    private static final String EVENT = "Robarts study group";
    private static final String MESSAGE = "Shall we meet at Robarts?";
    private static final String REPLY = "See you there!";

    @Test
    void studentsCanReconnectAndSeeThePublishedActivityAcrossLaunches(@TempDir Path folder) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = folder.resolve("campus.db").toString();
        final JFrame first = open(file);
        try {
            login(first, DemoStudent.HENRY);
            onEdt(() -> {
                publishActivity(first);
                click(first, "Messages");
                assertEquals(CONTACTS.size(), contactList(first).getModel().getSize());
                for (DemoStudent contact : CONTACTS) {
                    selectContact(first, contact);
                    send(first, MESSAGE + " " + contact.username());
                }
                return null;
            });
        }
        finally {
            close(first);
        }

        final JFrame second = open(file);
        try {
            for (DemoStudent contact : CONTACTS) {
                login(second, contact);
                onEdt(() -> {
                    click(second, "Activities");
                    click(second, "Explore");
                    label(second, EVENT);
                    replyToHenry(second, contact);
                    click(second, "Profile");
                    click(second, "Logout");
                    return null;
                });
            }
        }
        finally {
            close(second);
        }

        final JFrame third = open(file);
        try {
            login(third, DemoStudent.HENRY);
            onEdt(() -> {
                click(third, "Messages");
                for (DemoStudent contact : CONTACTS) {
                    selectContact(third, contact);
                    final String sender = contactList(third).getSelectedValue().toString();
                    historyContains(third, sender + ": " + REPLY + " " + contact.username());
                }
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

    private static void login(JFrame frame, DemoStudent student) throws Exception {
        onEdt(() -> {
            final var account = find(frame, AccountView.class, panel -> panel.isShowing());
            final var name = find(account, JTextField.class,
                    field -> field.isShowing() && !(field instanceof JPasswordField));
            assertEquals("", name.getText());
            name.setText(student.username());
            find(account, JPasswordField.class, field -> field.isShowing()).setText(student.password());
            click(frame, "Log In");
            return null;
        });
        awaitControl(() -> find(frame, MainShellView.class, panel -> true).isShowing());
        onEdt(() -> {
            label(frame, "3 introductions waiting");
            return null;
        });
    }

    private static void publishActivity(JFrame frame) {
        click(frame, "+ New activity");
        click(frame, "Study table");
        find(frame, JTextField.class, field -> field.isShowing() && "Study table".equals(field.getText()))
                .setText(EVENT);
        click(frame, "Publish event");
        label(frame, "Published \"" + EVENT + "\" for up to 4 people.");
    }

    private static void replyToHenry(JFrame frame, DemoStudent contact) {
        click(frame, "Messages");
        assertEquals(1, contactList(frame).getModel().getSize());
        selectContact(frame, DemoStudent.HENRY);
        historyContains(frame, "Henry: " + MESSAGE + " " + contact.username());
        send(frame, REPLY + " " + contact.username());
    }

    private static JList<?> contactList(JFrame frame) {
        return find(frame, JList.class, list -> list.isShowing());
    }

    private static void selectContact(JFrame frame, DemoStudent student) {
        final String name = student.username();
        final String display = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        final JList<?> list = contactList(frame);
        list.setSelectedValue(display, true);
        assertEquals(display, list.getSelectedValue());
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
