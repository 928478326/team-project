package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;

/** Today and Upcoming render account-specific event data off the Swing event thread. */
public final class CampusAgendaView extends JPanel {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);
    private static final int SIDEBAR_WIDTH = 265;
    private static final int PAGE_SIZE = 40;
    private final SessionViewModel session;
    private final MainShellView shell;
    private final Clock clock;
    private final boolean today;
    private final BiFunction<String, Boolean, AgendaSnapshot> loader;
    private final Consumer<String> open;
    private final JPanel body = CampusStyle.panel(CampusStyle.PAPER, 0);
    private final JLabel date = CampusStyle.label("", CampusStyle.BODY, false);
    private int generation;
    private boolean loading;

    public CampusAgendaView(MainShellView shell, SessionViewModel session, Clock clock, boolean today,
            BiFunction<String, Boolean, AgendaSnapshot> loader, Consumer<String> open) {
        super(new BorderLayout());
        this.session = session;
        this.shell = shell;
        this.clock = clock;
        this.today = today;
        this.loader = loader;
        this.open = open;
        final JPanel page = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.PAD);
        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(date, BorderLayout.NORTH);
        String title = "Your upcoming plans";
        if (today) {
            title = "Today on campus";
        }
        heading.add(CampusStyle.label(title, PAGE_SIZE, true));
        page.add(heading, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);
        final JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        add(scroll);
    }

    boolean isLoading() {
        return loading;
    }

    /**
     * Identifies the destination registered with the shell.
     * @return the navigation key
     */
    public String getViewName() {
        String key = CampusRoute.UPCOMING.key();
        if (today) {
            key = CampusRoute.TODAY.key();
        }
        return key;
    }

    /** Refreshes the current screen and discards results from earlier requests or accounts. */
    public void refreshData() {
        final String owner = session.getState().getUserId();
        final int request = ++generation;
        loading = true;
        date.setText(LocalDate.now(clock).format(DATE) + "    /    Toronto");
        showMessage("Loading your activities...", false);
        new SwingWorker<AgendaSnapshot, Void>() {
            @Override
            protected AgendaSnapshot doInBackground() {
                return loader.apply(owner, today);
            }

            @Override
            protected void done() {
                if (request == generation && session.getState().getUserId().equals(owner)) {
                    loading = false;
                    try {
                        render(get());
                    }
                    catch (ExecutionException ex) {
                        showMessage("Your activities could not be loaded.", true);
                    }
                    catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        showMessage("Loading was interrupted.", true);
                    }
                }
            }
        }.execute();
    }

    private void showMessage(String message, boolean retry) {
        body.removeAll();
        final JPanel line = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        line.add(CampusStyle.label(message, CampusStyle.BODY, false));
        if (retry) {
            line.add(CampusStyle.button("Try again", this::refreshData, false), BorderLayout.EAST);
        }
        body.add(line, BorderLayout.NORTH);
        body.revalidate();
        body.repaint();
    }

    private void render(AgendaSnapshot snapshot) {
        final JPanel stack = AgendaCards.column();
        if (today) {
            addToday(stack, snapshot);
        }
        else {
            for (EventRow row : snapshot.plans()) {
                append(stack, AgendaCards.event(row, false, "Going", () -> open.accept(row.getEventId())));
            }
            if (snapshot.plans().isEmpty()) {
                append(stack, empty("Nothing booked yet", "Activities you join will appear here."));
            }
        }
        body.removeAll();
        final JPanel columns = CampusStyle.panel(CampusStyle.PAPER, 0);
        columns.add(stack, BorderLayout.CENTER);
        if (today) {
            columns.add(sidebar(snapshot), BorderLayout.EAST);
        }
        body.add(columns, BorderLayout.NORTH);
        body.revalidate();
        body.repaint();
    }

    private void addToday(JPanel stack, AgendaSnapshot snapshot) {
        String context = "Recommended for you";
        if (snapshot.startsInWindow()) {
            context = "Starts during your free time today";
        }
        int skip = 1;
        List<EventRow> featured = snapshot.suggestions();
        if (!snapshot.plans().isEmpty()) {
            featured = snapshot.plans();
            context = "Your next plan";
            skip = 0;
        }
        if (featured.isEmpty()) {
            append(stack, empty("Your day is open", "Explore community activities or publish a plan of your own."));
        }
        else {
            final EventRow row = featured.get(0);
            append(stack, AgendaCards.event(row, true, context,
                    () -> open.accept(row.getEventId())));
        }
        snapshot.suggestions().stream().skip(skip).limit(2).forEach(row -> {
            append(stack, AgendaCards.event(row, false, "Also on campus", () -> open.accept(row.getEventId())));
        });
    }

    private JPanel sidebar(AgendaSnapshot snapshot) {
        final JPanel side = CampusStyle.panel(CampusStyle.PAPER, 0);
        final JPanel stack = AgendaCards.column();
        final String day = LocalDate.now(clock).getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                .toUpperCase(Locale.ROOT);
        final String times = snapshot.freeTime().lines().filter(line -> line.startsWith(day + " "))
                .map(line -> line.substring(day.length()).strip()).collect(Collectors.joining("\n"));
        String detail = times;
        if (times.isBlank()) {
            detail = "No free time saved for today.";
        }
        final JPanel schedule = AgendaCards.section("Your free time",
                AgendaCards.copy(detail, CampusStyle.BODY, CampusStyle.MUTED));
        schedule.add(action("Manage schedule", CampusRoute.COURSES), BorderLayout.SOUTH);
        append(stack, schedule);
        final String next = snapshot.plans().stream().findFirst().map(EventRow::getStartsAtDisplay)
                .orElse("No upcoming activities yet.");
        final JPanel agenda = AgendaCards.section("On your calendar",
                AgendaCards.copy(next, CampusStyle.BODY, CampusStyle.MUTED));
        agenda.add(action("See my plans", CampusRoute.UPCOMING), BorderLayout.SOUTH);
        append(stack, agenda);
        if (snapshot.feedbackCount() > 0) {
            append(stack, action("Meetup feedback (" + snapshot.feedbackCount() + ")", CampusRoute.RATINGS));
        }
        append(stack, action("View introductions", CampusRoute.INTRO));
        side.add(stack, BorderLayout.NORTH);
        side.setPreferredSize(new Dimension(SIDEBAR_WIDTH, side.getPreferredSize().height));
        return side;
    }

    private JPanel action(String text, CampusRoute route) {
        return AgendaCards.actions(CampusStyle.button(text, () -> shell.showTab(route.key()), false));
    }

    private JPanel empty(String heading, String text) {
        final JPanel panel = AgendaCards.section(heading, AgendaCards.copy(text, CampusStyle.BODY, CampusStyle.MUTED));
        panel.add(action("Browse activities", CampusRoute.EVENTS), BorderLayout.SOUTH);
        return panel;
    }

    private static void append(JPanel column, JPanel component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        column.add(component);
        column.add(Box.createVerticalStrut(CampusStyle.GAP));
    }
}
