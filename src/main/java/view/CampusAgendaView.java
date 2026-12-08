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
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import interface_adapter.SessionViewModel;
import interface_adapter.agenda.AgendaSnapshot;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;

/** Displays today's bookings and suggestions in campus time. */
public final class CampusAgendaView extends JPanel {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);
    private static final int SIDEBAR_WIDTH = 284;
    private static final int HERO_SIZE = 26;
    private static final int HERO_PAD = 26;
    private final SessionViewModel session;
    private final MainShellView shell;
    private final Clock clock;
    private final Function<String, AgendaSnapshot> loader;
    private final Consumer<String> open;
    private final JPanel body = CampusStyle.panel(CampusStyle.PAPER, 0);
    private final JLabel date = CampusStyle.caption("");
    private int generation;
    private boolean loading;

    public CampusAgendaView(MainShellView shell, SessionViewModel session, Clock clock,
            Function<String, AgendaSnapshot> loader, Consumer<String> open, CommunityEventsViewModel picks,
            Runnable openForYou) {
        super(new BorderLayout());
        this.session = session;
        this.shell = shell;
        this.clock = clock;
        this.loader = loader;
        this.open = open;
        final JPanel page = CampusStyle.page();
        final JPanel heading = new JPanel(new BorderLayout(CampusStyle.GAP, CampusStyle.SPACE));
        heading.setOpaque(false);
        final JPanel words = new JPanel(new Stack(2));
        words.setOpaque(false);
        date.setFont(CampusStyle.medium(CampusStyle.SMALL));
        words.add(date);
        words.add(CampusStyle.label("Today on campus", CampusStyle.LARGE, true));
        heading.add(words, BorderLayout.CENTER);
        final JButton calendar = link("Open my calendar", CampusRoute.CALENDAR);
        calendar.setIcon(new CampusIcon(CampusIcon.Shape.CALENDAR, CampusStyle.BODY));
        final JPanel shortcut = CampusStyle.panel(CampusStyle.PAPER, 0);
        shortcut.add(calendar, BorderLayout.SOUTH);
        heading.add(shortcut, BorderLayout.EAST);
        heading.add(new TodayForYou(picks, session, open, openForYou), BorderLayout.SOUTH);
        page.add(heading, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);
        add(CampusStyle.scroll(page, CampusStyle.PAPER));
    }

    boolean isLoading() {
        return loading;
    }

    /**
     * Identifies the destination registered with the shell.
     * @return the navigation key
     */
    public String getViewName() {
        return CampusRoute.TODAY.key();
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
                return loader.apply(owner);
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
        final JPanel stack = new JPanel(new Stack(CampusStyle.SPACE));
        stack.setOpaque(false);
        addToday(stack, snapshot);
        body.removeAll();
        final JPanel columns = new JPanel(new BorderLayout(CampusStyle.PAD, 0));
        columns.setOpaque(false);
        columns.add(stack, BorderLayout.CENTER);
        columns.add(sidebar(snapshot), BorderLayout.EAST);
        body.add(columns, BorderLayout.NORTH);
        body.revalidate();
        body.repaint();
    }

    private void addToday(JPanel stack, AgendaSnapshot snapshot) {
        String context = "Happening today";
        if (snapshot.startsInWindow()) {
            context = "Starts during your free time today";
        }
        int skip = 1;
        List<EventRow> featured = snapshot.suggestions();
        final var upcoming = snapshot.plans().stream().filter(row -> row.getStartsAt().isAfter(clock.instant()))
                .collect(Collectors.toList());
        if (!upcoming.isEmpty()) {
            featured = upcoming;
            context = "Your next plan";
            skip = 0;
        }
        int shownDiscoveries = 0;
        if (featured.isEmpty() && !snapshot.discoveries().isEmpty()) {
            featured = snapshot.discoveries();
            context = "Coming up on campus";
            shownDiscoveries = 1;
        }
        if (featured.isEmpty() && snapshot.plans().isEmpty()) {
            append(stack, openDay());
        }
        else if (!featured.isEmpty()) {
            final EventRow row = featured.get(0);
            append(stack, AgendaCards.event(row, true, context,
                    () -> open.accept(row.getEventId())));
        }
        upcoming.stream().skip(1).forEach(row -> {
            append(stack, AgendaCards.event(row, false, "Later today", () -> open.accept(row.getEventId())));
        });
        snapshot.suggestions().stream().skip(skip).limit(2).forEach(row -> {
            append(stack, AgendaCards.event(row, false, "Also on campus", () -> open.accept(row.getEventId())));
        });
        snapshot.plans().stream().filter(row -> !row.getStartsAt().isAfter(clock.instant())).forEach(row -> {
            append(stack, AgendaCards.event(row, false, "Earlier today", "Open calendar",
                    () -> shell.showTab(CampusRoute.CALENDAR.key())));
        });
        snapshot.discoveries().stream().skip(shownDiscoveries).forEach(row -> {
            append(stack, AgendaCards.event(row, false, "Coming up on campus", () -> open.accept(row.getEventId())));
        });
    }

    private JPanel sidebar(AgendaSnapshot snapshot) {
        final JPanel side = CampusStyle.panel(CampusStyle.PAPER, 0);
        final JPanel stack = new JPanel(new Stack(CampusStyle.SPACE));
        stack.setOpaque(false);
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
        schedule.add(AgendaCards.actions(CampusStyle.tonal(link("Edit free time", CampusRoute.COURSES))),
                BorderLayout.SOUTH);
        append(stack, schedule);

        side.add(stack, BorderLayout.NORTH);
        side.setPreferredSize(new Dimension(SIDEBAR_WIDTH, side.getPreferredSize().height));
        return side;
    }

    private JButton link(String text, CampusRoute route) {
        return CampusStyle.button(text, () -> shell.showTab(route.key()), false);
    }

    private JPanel openDay() {
        final CampusCard panel = new CampusCard(CampusStyle.FOREST);
        panel.setLayout(new BorderLayout(CampusStyle.GAP, CampusStyle.GAP));
        panel.setBlend(CampusStyle.DEEP);
        panel.setPadding(HERO_PAD);
        panel.setArc(CampusStyle.HERO_ARC);
        final JLabel heading = CampusStyle.label("Your day is open", HERO_SIZE, true);
        heading.setForeground(CampusStyle.WHITE);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(AgendaCards.copy("Browse campus activities to find your next meetup.",
                CampusStyle.BODY, CampusStyle.MINT));
        final JButton browse = link("Browse activities", CampusRoute.EVENTS);
        browse.setForeground(CampusStyle.FOREST);
        panel.add(AgendaCards.actions(browse), BorderLayout.SOUTH);
        return panel;
    }

    private static void append(JPanel column, JPanel component) {
        column.add(component);
    }
}
