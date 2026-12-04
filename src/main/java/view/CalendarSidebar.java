package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;
import interface_adapter.community.CommunityEventsState.EventRow;

/** Two scrollable agendas keep the current month and future bookings in reach at the same time. */
final class CalendarSidebar extends JPanel {
    private static final int WIDTH = 275;
    private static final DateTimeFormatter HOLIDAY_DATE = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter BOOKING_DATE =
            DateTimeFormatter.ofPattern("EEE MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter START_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private int generation;
    private final JPanel monthList = AgendaCards.column();
    private final JPanel upcomingList = AgendaCards.column();

    CalendarSidebar() {
        super(new GridLayout(2, 1, 0, CampusStyle.GAP));
        setPreferredSize(new Dimension(WIDTH, 0));
        add(section("Upcoming", upcomingList));
        add(section("This month", monthList));
    }

    private static JPanel section(String title, JPanel list) {
        final JPanel section = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP);
        section.add(CampusStyle.label(title, CampusStyle.PAD, true), BorderLayout.NORTH);
        final JPanel top = CampusStyle.panel(CampusStyle.WHITE, 0);
        top.add(list, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(top);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        section.add(scroll);
        return section;
    }

    void clearUpcoming(String message) {
        generation++;
        upcomingMessage(message);
    }

    void loadUpcoming(String owner, Function<String, List<EventRow>> source, Consumer<EventRow> open, ZoneId zone) {
        final int request = ++generation;
        upcomingMessage("Loading upcoming activities...");
        CompletableFuture.supplyAsync(() -> source.apply(owner)).whenCompleteAsync((events, error) -> {
            if (request == generation && error == null) {
                showUpcoming(events, open, zone);
            }
            else if (request == generation) {
                offerRetry(() -> loadUpcoming(owner, source, open, zone));
            }
        }, SwingUtilities::invokeLater);
    }

    private void offerRetry(Runnable retry) {
        upcomingMessage("Could not load upcoming activities.");
        upcomingList.add(CampusStyle.button("Try again", retry, false));
        refresh(upcomingList);
    }

    static String upcomingTime(EventRow row, ZoneId zone) {
        final var start = row.getStartsAt().atZone(zone);
        return activityTime(start.toLocalDate(), start.format(START_TIME));
    }

    static String activityTime(LocalDate date, String time) {
        return date.format(BOOKING_DATE) + " at " + time;
    }

    private void upcomingMessage(String message) {
        upcomingList.removeAll();
        addLine(upcomingList, message);
        refresh(upcomingList);
    }

    private void showUpcoming(List<EventRow> events, Consumer<EventRow> open, ZoneId zone) {
        upcomingList.removeAll();
        for (EventRow row : events) {
            addActivity(upcomingList, upcomingTime(row, zone), row.getTitle(), () -> open.accept(row));
        }
        if (events.isEmpty()) {
            addLine(upcomingList, "No upcoming activities.");
        }
        refresh(upcomingList);
    }

    void showMonth(YearMonth month, List<CalendarEventRow> events, List<HolidayRow> holidays,
            Consumer<CalendarEventRow> open) {
        monthList.removeAll();
        for (CalendarEventRow row : events) {
            addActivity(monthList, row.getFormattedDateTime() + "  /  " + row.getCommunityName(), row.getTitle(),
                    () -> open.accept(row));
        }
        if (events.isEmpty()) {
            addLine(monthList, "No activities this month.");
        }
        if (!holidays.isEmpty()) {
            addLine(monthList, "Ontario holidays");
            for (HolidayRow holiday : holidays) {
                addLine(monthList, month.atDay(holiday.getDayOfMonth()).format(HOLIDAY_DATE) + "  "
                        + holiday.getName());
            }
        }
        refresh(monthList);
    }

    private static void addLine(JPanel list, String text) {
        final var label = CampusStyle.label(text, CampusStyle.SMALL, false);
        label.setForeground(CampusStyle.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(label);
    }

    private static void addActivity(JPanel list, String when, String title, Runnable open) {
        addLine(list, when);
        final JButton button = CampusStyle.button(title, open, false);
        button.putClientProperty("html.disable", true);
        button.setHorizontalAlignment(SwingConstants.LEADING);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setToolTipText(title);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        list.add(button);
        list.add(Box.createVerticalStrut(CampusStyle.GAP));
    }

    private static void refresh(JPanel list) {
        list.revalidate();
        list.repaint();
    }
}
