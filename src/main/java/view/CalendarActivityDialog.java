package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import interface_adapter.calendar.CalendarRosterLoader;
import interface_adapter.social.SocialController;

/** An activity's guest list stays open beneath each public profile. */
final class CalendarActivityDialog extends JDialog {
    private static final int WIDTH = 480;
    private static final int HEIGHT = 480;
    private final JPanel list = AgendaCards.column();
    private final String owner;
    private final SocialController social;

    CalendarActivityDialog(Component parent, String owner, String title, String when, ZoneId zone,
            SocialController social) {
        super(SwingUtilities.getWindowAncestor(parent), "Calendar activity", Dialog.ModalityType.DOCUMENT_MODAL);
        this.owner = owner;
        this.social = social;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        final JPanel body = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        final var heading = CampusStyle.panel(CampusStyle.WHITE, 0);
        heading.add(AgendaCards.copy(title, CampusStyle.LARGE, CampusStyle.INK), BorderLayout.CENTER);
        heading.add(CampusStyle.label(when + "  /  " + zone, CampusStyle.SMALL, false), BorderLayout.SOUTH);
        body.add(heading, BorderLayout.NORTH);
        final JPanel top = CampusStyle.panel(CampusStyle.WHITE, 0);
        top.add(list, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, CampusStyle.LINE));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        body.add(scroll);
        body.add(AgendaCards.actions(CampusStyle.button("Back to calendar", this::dispose, false)), BorderLayout.SOUTH);
        setContentPane(body);
        setSize(WIDTH, HEIGHT);
        setLocationRelativeTo(parent);
    }

    void load(String eventId, CalendarRosterLoader source) {
        list.removeAll();
        label("Loading people...");
        list.revalidate();
        list.repaint();
        CompletableFuture.supplyAsync(() -> source.load(owner, eventId)).whenCompleteAsync((roster, error) -> {
            if (isDisplayable() && error == null) {
                showPeople(roster.getDescription(), roster.getOrganizerId(), roster.getOrganizerName(),
                        roster.getParticipants());
            }
            else if (isDisplayable()) {
                loadFailed(() -> load(eventId, source));
            }
        }, SwingUtilities::invokeLater);
    }

    private void loadFailed(Runnable retry) {
        list.removeAll();
        label("Could not load the guest list.");
        list.add(CampusStyle.button("Try again", retry, false));
        list.revalidate();
        list.repaint();
    }

    private void showPeople(String description, String organizerId, String organizer,
            Map<String, String> participants) {
        list.removeAll();
        if (!description.isBlank()) {
            final var text = AgendaCards.copy(description, CampusStyle.BODY, CampusStyle.MUTED);
            text.setAlignmentX(LEFT_ALIGNMENT);
            list.add(text);
        }
        label("Organizer");
        person(organizerId, organizer);
        label("Participants (" + participants.size() + ")");
        participants.entrySet().stream()
                .sorted(Map.Entry.<String, String>comparingByValue(String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> person(entry.getKey(), entry.getValue()));
        list.revalidate();
        list.repaint();
    }

    private void person(String id, String name) {
        String caption = name;
        if (id.equals(owner)) {
            caption += " (you)";
        }
        final JButton button = CampusStyle.button("", () -> PublicCardDialog.show(this, social, id), false);
        button.setLayout(new BorderLayout(CampusStyle.GAP, 0));
        button.add(CampusStyle.label(caption, CampusStyle.BODY, false), BorderLayout.CENTER);
        button.add(CampusStyle.label("View profile", CampusStyle.SMALL, false), BorderLayout.EAST);
        button.getAccessibleContext().setAccessibleName(caption + " - View profile");
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.setToolTipText("View profile");
        button.setEnabled(social != null);
        list.add(button);
    }

    private void label(String title) {
        list.add(Box.createVerticalStrut(CampusStyle.GAP));
        final var label = CampusStyle.label(title, CampusStyle.PAD, true);
        label.setAlignmentX(LEFT_ALIGNMENT);
        list.add(label);
    }
}
