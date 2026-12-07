package view;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import interface_adapter.SessionViewModel;

/** A session-scoped goal shared by the activity, community and people lists. */
final class RecommendationIntentBar extends JPanel {
    private final JTextField goal = new JTextField();
    private final JLabel status = new JLabel();

    RecommendationIntentBar(SessionViewModel session, Runnable refresh) {
        super(new BorderLayout(CampusStyle.GAP, 0));
        final JLabel label = new JLabel("What are you looking for?");
        label.setLabelFor(goal);
        goal.setToolTipText("Gemini compares this goal with public descriptions. Clear it for local ranking.");
        final Runnable apply = () -> {
            try {
                session.setRecommendationIntent(goal.getText());
                status.setText("");
                refresh.run();
            }
            catch (IllegalArgumentException invalid) {
                status.setText(invalid.getMessage());
            }
        };
        goal.addActionListener(event -> apply.run());
        add(label, BorderLayout.WEST);
        add(goal, BorderLayout.CENTER);
        add(CampusStyle.button("Match with Gemini", apply, false), BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);
    }

    void clear() {
        goal.setText("");
        status.setText("");
    }
}
