import app.Main;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.AbstractButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Opens the unmodified application and prepares the three fields the presenter will submit live. */
public final class Rehearsal {
    private int stage;
    private final long deadline = System.nanoTime() + 25_000_000_000L;
    private final Timer timer = new Timer(180, e -> prepare());

    public static void main(String[] args) {
        Main.main(new String[]{"--sqlite"});
        SwingUtilities.invokeLater(() -> new Rehearsal().timer.start());
    }

    private void prepare() {
        if (System.nanoTime() > deadline) {
            timer.stop();
            System.err.println("Automatic setup timed out. Use the manual setup in demo/three-minute/README.md.");
            return;
        }
        List<Component> controls = new ArrayList<>();
        for (Window window : Window.getWindows()) collect(window, controls);
        if (stage == 0) {
            JTextField user = field(controls, f -> !(f instanceof JPasswordField));
            JTextField password = field(controls, f -> f instanceof JPasswordField);
            if (user != null && password != null) {
                user.setText("gracie");
                password.setText("pass1234");
                if (click(controls, "Log In")) stage++;
            }
        } else if (stage == 1 && click(controls, "Find people")) {
            stage++;
        } else if (stage == 2 && click(controls, "Courses & free time")) {
            stage++;
        } else if (stage == 3) {
            if (preset(controls, "CSC207", "CSC236H1F")
                    && preset(controls, "LEC0101", "LEC0101")
                    && preset(controls, "TUT0101", "TUT0101")
                    && click(controls, "Profile")) {
                timer.stop();
                System.out.println("Ready on Gracie's profile. Add / Update is reserved for the live demo.");
            }
        }
    }

    private static void collect(Component c, List<Component> controls) {
        if (!c.isShowing()) return;
        controls.add(c);
        if (c instanceof Container)
            for (Component child : ((Container)c).getComponents()) collect(child, controls);
    }

    private static boolean click(List<Component> controls, String label) {
        for (Component c : controls) {
            if (c instanceof AbstractButton && c.isEnabled() && label.equals(((AbstractButton)c).getText())) {
                ((AbstractButton)c).doClick();
                return true;
            }
        }
        return false;
    }

    private static JTextField field(List<Component> controls, Predicate<JTextField> matches) {
        for (Component c : controls) {
            if (c instanceof JTextField && matches.test((JTextField)c)) return (JTextField)c;
        }
        return null;
    }

    private static boolean preset(List<Component> controls, String placeholder, String value) {
        JTextField f = field(controls, t -> placeholder.equals(t.getClientProperty("JTextField.placeholderText")));
        if (f == null) return false;
        f.setText(value);
        return true;
    }
}
