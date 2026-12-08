package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.time.Instant;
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
import javax.swing.SwingConstants;

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** Bookings for the selected month, with earlier meetups in reverse chronological order. */
final class CalendarSidebar extends JPanel {
    private static final int WIDTH = 290;
    private static final int CARD_PADDING = 16;
    private static final int LINE_BOTTOM = 3;
    private static final float LINE_SIZE = 12.5f;
    private static final DateTimeFormatter HOLIDAY_DATE = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);
    private final JPanel monthList = AgendaCards.column();

    CalendarSidebar() {
        super(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, 0));
        add(section("Month agenda", monthList));
    }

    private static JPanel section(String title, JPanel list) {
        final JPanel section = CampusStyle.panel(CampusStyle.WHITE, CARD_PADDING);
        section.add(CampusStyle.label(title, CampusStyle.TITLE - 1, true), BorderLayout.NORTH);
        final JPanel top = CampusStyle.panel(CampusStyle.WHITE, 0);
        top.add(list, BorderLayout.NORTH);
        section.add(CampusStyle.scroll(top, CampusStyle.WHITE));
        return section;
    }

    void showMonth(YearMonth month, List<CalendarEventRow> events, List<HolidayRow> holidays, Instant now,
            Consumer<CalendarEventRow> open) {
        monthList.removeAll();
        final List<CalendarEventRow> past = new ArrayList<>();
        final List<CalendarEventRow> future = new ArrayList<>();
        for (CalendarEventRow row : events) {
            if (row.getEndsAt().isAfter(now)) {
                future.add(row);
            }
            else {
                past.add(row);
            }
        }
        Collections.reverse(past);
        addGroup("Coming up", future, open, true);
        addGroup("Past meetups", past, open, false);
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

    private void addGroup(String title, List<CalendarEventRow> events, Consumer<CalendarEventRow> open,
            boolean ahead) {
        if (!events.isEmpty()) {
            heading(title);
            for (CalendarEventRow row : events) {
                final JButton button = addActivity(monthList, row.getFormattedDateTime(), row.getTitle(),
                        () -> open.accept(row));
                if (ahead) {
                    CampusStyle.tonal(button);
                    button.setForeground(CampusStyle.INK);
                }
            }
        }
    }

    private void heading(String title) {
        final var heading = CampusStyle.label(title, CampusStyle.SMALL, true);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));
        monthList.add(Box.createVerticalStrut(CampusStyle.GAP));
        monthList.add(heading);
        monthList.add(Box.createVerticalStrut(CampusStyle.GAP - 2));
    }

    private static void addLine(JPanel list, String text) {
        final var label = CampusStyle.caption(text);
        label.setFont(CampusStyle.text(LINE_SIZE));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(1, 2, LINE_BOTTOM, 0));
        list.add(label);
    }

    private static JButton addActivity(JPanel list, String when, String title, Runnable open) {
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
        return button;
    }

    private static void refresh(JPanel list) {
        list.revalidate();
        list.repaint();
    }
}
