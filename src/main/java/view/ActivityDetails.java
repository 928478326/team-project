package view;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Readable detail pane shared by the directory and links from the user's agenda. */
final class ActivityDetails extends JPanel {
    private static final int IMAGE_HEIGHT = 188;
    private final JPanel cover = CampusStyle.panel(CampusStyle.PAPER, 0);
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
        final JScrollPane note = new JScrollPane(description);
        note.setBorder(null);
        note.getViewport().setBackground(CampusStyle.WHITE);
        body.add(note, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        CampusStyle.select(join, true);
        card.add(AgendaCards.actions(join, organizer), BorderLayout.SOUTH);
        cover.setPreferredSize(new Dimension(1, IMAGE_HEIGHT));
        add(cover, BorderLayout.NORTH);
        add(card);
    }

    void showRow(EventRow row) {
        cover.removeAll();
        cover.setVisible(row != null);
        if (row == null) {
            community.setText("Activity details");
            title.setText("Select an activity");
            time.setText("");
            host.setText("");
            description.setText("");
        }
        else {
            cover.add(new ActivityCover(row.getCommunityId(), IMAGE_HEIGHT));
            community.setText(row.getCommunityName());
            title.setText(row.getTitle());
            time.setText(row.getStartsAtDisplay() + " (Toronto)");
            host.setText("Hosted by " + row.getCreatorDisplayName() + "    /    " + row.getJoinedCount()
                    + " of " + row.getCapacity() + " going");
            String text = row.getDescription();
            if (!row.getExplanation().isEmpty()) {
                text = text + "\n\n" + row.getExplanation();
            }
            description.setText(text);
        }
        cover.revalidate();
        cover.repaint();
    }
}
