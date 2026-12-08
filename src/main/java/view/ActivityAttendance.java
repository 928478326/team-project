package view;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Attendance feedback and the actions available for the displayed activity. */
final class ActivityAttendance extends JPanel {
    private final JLabel status = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JButton join;
    private final JButton plans;
    private final JButton cancel = new JButton("Cancel RSVP");
    private final JButton organizer;
    private Predicate<EventRow> hostedByViewer = row -> false;

    ActivityAttendance(JButton join, JButton plans, JButton organizer) {
        this.join = join;
        this.plans = plans;
        this.organizer = organizer;
        CampusButtonStyle.install(organizer);
        CampusButtonStyle.install(plans);
        CampusButtonStyle.install(cancel);
        CampusStyle.select(plans, true);
        setLayout(new FlowLayout(FlowLayout.LEADING, CampusStyle.GAP, 0));
        setOpaque(false);
        status.setOpaque(true);
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        status.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP / 2, CampusStyle.GAP,
                CampusStyle.GAP / 2, CampusStyle.GAP));
        add(status);
        add(join);
        add(plans);
        add(cancel);
        add(organizer);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, CampusStyle.LINE),
                BorderFactory.createEmptyBorder(CampusStyle.GAP, 0, 0, 0)));
    }

    void display(EventRow row, boolean checking) {
        final boolean joined = row != null && row.isJoinedByCurrentUser();
        final boolean hosting = joined && hostedByViewer.test(row);
        final String message = statusMessage(row, checking, hosting);
        join.setVisible(row != null && message.isEmpty());
        join.setEnabled(join.isVisible());
        plans.setVisible(joined && plans.getActionListeners().length > 0);
        plans.setEnabled(plans.isVisible());
        cancel.setVisible(joined && !hosting && canWithdraw(row));
        cancel.setEnabled(cancel.isVisible());
        organizer.setVisible(row != null && organizer.getActionListeners().length > 0);
        organizer.setEnabled(organizer.isVisible());
        setVisible(row != null);
        Color surface = CampusStyle.PAPER;
        Color ink = CampusStyle.MUTED;
        if (joined && !row.isCancelled()) {
            surface = CampusStyle.MINT;
            ink = CampusStyle.FOREST;
        }
        status.setText(message);
        status.setForeground(ink);
        status.setBackground(surface);
        status.setVisible(!message.isEmpty());
    }

    /**
     * Shows Cancel RSVP for joined activities the viewer does not host. An organizer cannot leave
     * their own activity; they cancel it instead.
     *
     * @param action withdrawal action
     * @param hosted tells whether the signed-in student organizes an activity
     */
    void enableCancellation(Runnable action, Predicate<EventRow> hosted) {
        cancel.addActionListener(event -> action.run());
        hostedByViewer = hosted;
    }

    private static String statusMessage(EventRow row, boolean checking, boolean hosting) {
        String message = "";
        if (row != null && row.isCancelled()) {
            message = "Cancelled";
        }
        else if (row != null && row.isJoinedByCurrentUser()) {
            message = joinedStatus(hosting);
        }
        else if (row != null && !row.isOpenForJoin()) {
            message = "Already started";
        }
        else if (row != null && row.isFull()) {
            message = "Event is full";
        }
        else if (checking) {
            message = "Checking your schedule...";
        }
        return message;
    }

    private boolean canWithdraw(EventRow row) {
        return row.isOpenForJoin() && cancel.getActionListeners().length > 0;
    }

    private static String joinedStatus(boolean hosting) {
        final String role;
        if (hosting) {
            role = "hosting";
        }
        else {
            role = "going";
        }
        return "\u2713" + "  You're " + role;
    }

    void focusAction() {
        if (join.isVisible()) {
            join.requestFocusInWindow();
        }
        else if (plans.isVisible()) {
            plans.requestFocusInWindow();
        }
        else {
            organizer.requestFocusInWindow();
        }
    }
}
