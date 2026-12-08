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
import interface_adapter.calendar.CalendarRosterState;
import interface_adapter.social.SocialController;

/** Event details and who is going, opened from the calendar or from an activity's details. */
final class CalendarActivityPage extends JPanel {
    private static final int PEOPLE_WIDTH = 360;
    private static final int TITLE_SIZE = 26;
    private static final int FACE = 30;
    private final JTextArea about = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.MUTED);
    private final JPanel list = AgendaCards.column();
    private final JPanel details = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.WIDE);
    private final JPanel actionSlot = new JPanel(new BorderLayout());
    private Runnable feedback;
    private final String owner;
    private final SocialController social;

    private CalendarActivityPage(String owner, String title, String when, SocialController social) {
        super(new BorderLayout(CampusStyle.SECTION, 0));
        this.owner = owner;
        this.social = social;
        setOpaque(false);
        final JPanel heading = new JPanel(new Stack(CampusStyle.GAP - 2));
        heading.setOpaque(false);
        final var time = CampusStyle.caption(when);
        time.setFont(CampusStyle.medium(CampusStyle.SMALL));
        time.setForeground(CampusStyle.FOREST);
        time.setIcon(new CampusIcon(CampusIcon.Shape.CLOCK, CampusStyle.BODY));
        time.setIconTextGap(CampusStyle.ICON_GAP);
        heading.add(time);
        heading.add(AgendaCards.copy(title, TITLE_SIZE, CampusStyle.INK));
        heading.add(about);
        actionSlot.setOpaque(false);
        heading.add(actionSlot);
        details.add(heading, BorderLayout.NORTH);
        add(CampusStyle.scroll(details, CampusStyle.PAPER));
        final JPanel people = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        people.add(list, BorderLayout.NORTH);
        final JScrollPane scroll = CampusStyle.scroll(people, CampusStyle.PAPER);
        scroll.setPreferredSize(new Dimension(PEOPLE_WIDTH, 0));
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
        actionSlot.removeAll();
        actionSlot.setBorder(BorderFactory.createEmptyBorder(CampusStyle.TIGHT, 0, 0, 0));
        actionSlot.add(AgendaCards.actions(CampusStyle.button(caption, action, true)));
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
                showPeople(roster);
            }
            else if (isDisplayable()) {
                loadFailed(() -> load(eventId, source));
            }
        }, SwingUtilities::invokeLater);
    }

    private void loadFailed(Runnable retry) {
        list.removeAll();
        label("Could not load the guest list.");
        final JButton again = CampusStyle.button("Try again", retry, false);
        again.setAlignmentX(LEFT_ALIGNMENT);
        list.add(Box.createVerticalStrut(CampusStyle.GAP));
        list.add(again);
        list.revalidate();
        list.repaint();
    }

    private void showPeople(CalendarRosterState roster) {
        list.removeAll();
        about.setText(roster.getDescription());
        if (feedback != null && roster.getParticipants().size() > 1) {
            setActivityAction("Meetup feedback", feedback);
        }
        label("Organizer");
        person(roster.getOrganizerId(), roster.getOrganizerName());
        label("Guests (" + roster.getGuests().size() + ")");
        roster.getGuests().entrySet().stream()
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
        button.setMargin(new java.awt.Insets(CampusStyle.ICON_GAP, CampusStyle.GAP, CampusStyle.ICON_GAP,
                CampusStyle.SPACE));
        final var person = CampusStyle.label(caption, CampusStyle.BODY, false);
        person.setFont(CampusStyle.medium(CampusStyle.BODY));
        person.setIcon(new AvatarIcon(name, FACE));
        person.setIconTextGap(CampusStyle.GAP);
        button.add(person, BorderLayout.CENTER);
        final var hint = CampusStyle.label("View profile", CampusStyle.SMALL, false);
        hint.setForeground(CampusStyle.FOREST);
        hint.setFont(CampusStyle.medium(CampusStyle.FINE));
        button.add(hint, BorderLayout.EAST);
        button.getAccessibleContext().setAccessibleName(caption + " - View profile");
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.setToolTipText("View profile");
        button.setEnabled(social != null);
        list.add(button);
        list.add(Box.createVerticalStrut(CampusStyle.TIGHT));
    }

    private void label(String title) {
        if (list.getComponentCount() > 0) {
            list.add(Box.createVerticalStrut(CampusStyle.SPACE));
        }
        final var label = CampusStyle.label(title, CampusStyle.TITLE - 2, true);
        label.setAlignmentX(LEFT_ALIGNMENT);
        list.add(label);
        list.add(Box.createVerticalStrut(CampusStyle.GAP - 2));
    }
}
