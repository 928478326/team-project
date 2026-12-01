package view;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Readable detail pane shared by the directory and links from the user's agenda. */
final class ActivityDetails extends JPanel {
    private final JLabel community = CampusStyle.label("Activity details", CampusStyle.SMALL, false);
    private final JTextArea title = AgendaCards.copy("", CampusStyle.LARGE, CampusStyle.INK);
    private final JTextArea description = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.MUTED);
    private final JLabel time = CampusStyle.label("", CampusStyle.BODY, false);
    private final JLabel host = CampusStyle.label("", CampusStyle.SMALL, false);

    ActivityDetails(JButton organizer, JButton join) {
        super(new BorderLayout());
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        final JPanel heading = CampusStyle.panel(CampusStyle.WHITE, 0);
        heading.add(community, BorderLayout.NORTH);
        title.setFont(CampusStyle.label("", CampusStyle.LARGE, true).getFont());
        heading.add(title, BorderLayout.CENTER);
        heading.add(time, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        final JPanel body = CampusStyle.panel(CampusStyle.WHITE, 0);
        body.add(host, BorderLayout.NORTH);
        body.add(description, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        CampusStyle.select(join, true);
        card.add(AgendaCards.actions(join, organizer), BorderLayout.SOUTH);
        add(card);
    }

    void showRow(EventRow row) {
        if (row == null) {
            community.setText("Activity details");
            title.setText("Select an activity");
            time.setText("");
            host.setText("");
            description.setText("");
        }
        else {
            community.setText(row.getCommunityName());
            title.setText(row.getTitle());
            time.setText(row.getStartsAtDisplay() + " (Toronto)");
            host.setText("Hosted by " + row.getCreatorDisplayName() + "    /    " + row.getJoinedCount()
                    + " of " + row.getCapacity() + " going");
            description.setText(row.getDescription());
        }
    }
}
