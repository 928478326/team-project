package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import interface_adapter.calendar.CalendarRosterLoader;
import interface_adapter.social.SocialController;

/** Event details and who is going, opened from the calendar or from an activity's details. */
final class CalendarActivityPage extends JPanel {
    private static final int PEOPLE_WIDTH = 360;
    private final JTextArea about = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.MUTED);
    private final JPanel list = AgendaCards.column();
    private final JPanel details = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
    private Runnable feedback;
    private final String owner;
    private final SocialController social;

    private CalendarActivityPage(String owner, String title, String when, SocialController social) {
        super(new BorderLayout());
        this.owner = owner;
        this.social = social;
        setOpaque(false);
        final JPanel heading = CampusStyle.panel(CampusStyle.WHITE, 0);
        heading.add(CampusStyle.label(when, CampusStyle.SMALL, false), BorderLayout.NORTH);
        final var name = AgendaCards.copy(title, CampusStyle.LARGE, CampusStyle.INK);
        name.setFont(CampusStyle.label("", CampusStyle.LARGE, true).getFont());
        heading.add(name);
        heading.add(about, BorderLayout.SOUTH);
        details.add(heading, BorderLayout.NORTH);
        final JPanel content = CampusStyle.panel(CampusStyle.WHITE, 0);
        content.add(details, BorderLayout.NORTH);
        final JScrollPane overview = new JScrollPane(content);
        overview.setBorder(BorderFactory.createEmptyBorder());
        overview.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(overview);
        final JPanel people = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        people.add(list, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(people);
        scroll.setPreferredSize(new Dimension(PEOPLE_WIDTH, 0));
        scroll.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, CampusStyle.LINE));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        add(scroll, BorderLayout.EAST);
    }

    static CalendarActivityPage open(CalendarView source, String owner, String id, String title, String when,
            SocialController social, CalendarRosterLoader loader) {
        final var roster = new CalendarActivityPage(owner, title, when, social);
        roster.place(source, "Back to calendar", id, loader);
        return roster;
    }

    static CalendarActivityPage openFromActivity(Component source, String owner, String id, String title,
            String when, SocialController social, CalendarRosterLoader loader) {
        final var roster = new CalendarActivityPage(owner, title, when, social);
        roster.place(source, "Back to activity", id, loader);
        return roster;
    }

    private void place(Component source, String backLabel, String id, CalendarRosterLoader loader) {
        MainShellView.containing(source).showDetail(this, backLabel);
        load(id, loader);
    }

    void setFeedbackAction(Runnable action) {
        feedback = action;
    }

    void setActivityAction(String caption, Runnable action) {
        details.add(AgendaCards.actions(CampusStyle.button(caption, action, true)), BorderLayout.SOUTH);
        details.revalidate();
        details.repaint();
    }

    private void load(String eventId, CalendarRosterLoader source) {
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
        about.setText(description);
        if (feedback != null && participants.size() > 1) {
            setActivityAction("Meetup feedback", feedback);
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
        final JButton button = CampusStyle.button("", () -> {
            PublicProfilePage.open(this, social, id, "Back to activity");
        }, false);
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
