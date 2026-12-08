package view;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import interface_adapter.SessionViewModel;

/** A session-scoped goal shared by the activity, community and people lists. */
final class RecommendationIntentBar extends JPanel {
    private final JTextField goal = new JTextField();
    private final JLabel status = new JLabel();

    RecommendationIntentBar(SessionViewModel session, Runnable refresh) {
        super(new BorderLayout(CampusStyle.GAP, 2));
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAGE, 0, CampusStyle.PAGE));
        final JLabel label = CampusStyle.caption("What are you looking for?");
        label.setFont(CampusStyle.medium(CampusStyle.SMALL));
        label.setIcon(new CampusIcon(CampusIcon.Shape.SPARK, CampusStyle.BODY, CampusStyle.FOREST));
        label.setLabelFor(goal);
        goal.setToolTipText("Gemini compares this goal with public descriptions. Clear it for local ranking.");
        status.setFont(CampusStyle.medium(CampusStyle.SMALL));
        status.setForeground(CampusStyle.ERROR);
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
        add(CampusStyle.tonal(CampusStyle.button("Match with Gemini", apply, false)), BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);
    }

    void clear() {
        goal.setText("");
        status.setText("");
    }
}
