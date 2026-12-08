package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;

class RecommendationIntentBarTest {
    @Test
    void appliesAnOptionalGoalAcrossRoutesAndClearsItWhenSwitchingAccounts() throws Exception {
        onEdt(() -> {
            exerciseGoalField();
            return null;
        });
    }

    private static void exerciseGoalField() {
        final var session = new SessionViewModel();
        final var shell = new MainShellView(session);
        final var refreshes = new AtomicInteger();
        shell.addFeatureTab("today", "Today", new JPanel(), refreshes::incrementAndGet);
        shell.addFeatureTab("add_people", "People", new JPanel(), refreshes::incrementAndGet);
        final var bar = find(shell, RecommendationIntentBar.class, component -> true);
        final var goal = find(bar, JTextField.class, component -> true);
        final var apply = find(bar, JButton.class, component -> true);
        assertFalse(bar.isVisible());
        signIn(session, "first");
        assertTrue(bar.isVisible());
        goal.setText("weekly practice");
        final int before = refreshes.get();
        apply.doClick();
        assertEquals(before + 1, refreshes.get());
        shell.showTab("add_people");
        assertEquals("weekly practice", session.intentFor("first"));
        goal.setText("");
        goal.postActionEvent();
        assertEquals("", session.intentFor("first"));
        goal.setText("new goal");
        apply.doClick();
        signIn(session, "second");
        assertEquals("", goal.getText());
        assertEquals("", session.intentFor("second"));
    }

    private static void signIn(SessionViewModel session, String id) {
        session.setState(SessionState.loggedIn(id, id, id));
        session.firePropertyChanged();
    }
}
