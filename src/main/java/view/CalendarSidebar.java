package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** Bookings for the selected month, with earlier meetups in reverse chronological order. */
final class CalendarSidebar extends JPanel {
    private static final int WIDTH = 275;
    private static final DateTimeFormatter HOLIDAY_DATE = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter BOOKING_DATE =
            DateTimeFormatter.ofPattern("EEE MMM d, yyyy", Locale.ENGLISH);
    private final JPanel monthList = AgendaCards.column();

    CalendarSidebar() {
        super(new BorderLayout());
        setPreferredSize(new Dimension(WIDTH, 0));
        add(section("Month agenda", monthList));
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

    static String activityTime(LocalDate date, String time) {
        return date.format(BOOKING_DATE) + " at " + time;
    }

    void showMonth(YearMonth month, List<CalendarEventRow> events, List<HolidayRow> holidays, Instant now,
            Consumer<CalendarEventRow> open) {
        monthList.removeAll();
        final List<CalendarEventRow> past = new ArrayList<>();
        final List<CalendarEventRow> future = new ArrayList<>();
        for (CalendarEventRow row : events) {
            if (row.getStartsAt().isAfter(now)) {
                future.add(row);
            }
            else {
                past.add(row);
            }
        }
        Collections.reverse(past);
        addGroup("Coming up", future, open);
        addGroup("Past meetups", past, open);
        if (events.isEmpty()) {
            addLine(monthList, "No activities booked this month.");
        }
        if (!holidays.isEmpty()) {
            heading("Ontario holidays");
            for (HolidayRow holiday : holidays) {
                addLine(monthList, month.atDay(holiday.getDayOfMonth()).format(HOLIDAY_DATE) + "  "
                        + holiday.getName());
            }
        }
        refresh(monthList);
    }

    void loadingMonth() {
        monthList.removeAll();
        addLine(monthList, "Loading bookings...");
        refresh(monthList);
    }

    void reportError() {
        monthList.removeAll();
        addLine(monthList, "Bookings unavailable.");
        refresh(monthList);
    }

    private void addGroup(String title, List<CalendarEventRow> events, Consumer<CalendarEventRow> open) {
        if (!events.isEmpty()) {
            heading(title);
            for (CalendarEventRow row : events) {
                addActivity(monthList, row.getFormattedDateTime(), row.getTitle(), () -> open.accept(row));
            }
        }
    }

    private void heading(String title) {
        final var heading = CampusStyle.label(title, CampusStyle.BODY, false);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        monthList.add(Box.createVerticalStrut(CampusStyle.GAP));
        monthList.add(heading);
        monthList.add(Box.createVerticalStrut(CampusStyle.GAP));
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
        button.getAccessibleContext().setAccessibleName(title + ", " + when);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        list.add(button);
        list.add(Box.createVerticalStrut(CampusStyle.GAP));
    }

    private static void refresh(JPanel list) {
        list.revalidate();
        list.repaint();
    }
}
