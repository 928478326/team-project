package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.border.Border;

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** Renders weekday headings and event and holiday cells for one calendar month. */
final class CalendarGrid {
    private static final int DAYS_PER_WEEK = 7;
    private static final int CELL_GAP = 2;
    private static final int CELL_PADDING = 3;
    private static final Color HOLIDAY_COLOR = new Color(145, 64, 42);
    private final Consumer<CalendarEventRow> open;
    private final JPanel weekdayHeader = new JPanel(new GridLayout(1, DAYS_PER_WEEK, CELL_GAP, 0));
    private final JPanel gridPanel = new JPanel(new GridLayout(0, DAYS_PER_WEEK, CELL_GAP, CELL_GAP));

    CalendarGrid(Consumer<CalendarEventRow> open) {
        this.open = open;
    }

    JPanel buildMonthPanel() {
        for (int i = 0; i < DAYS_PER_WEEK; i++) {
            final DayOfWeek day = DayOfWeek.SUNDAY.plus(i);
            final JLabel header = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    SwingConstants.CENTER);
            header.setFont(header.getFont().deriveFont(Font.BOLD));
            weekdayHeader.add(header);
        }
        gridPanel.setBackground(CampusStyle.LINE);
        gridPanel.setBorder(BorderFactory.createLineBorder(CampusStyle.LINE));

        final JPanel panel = new JPanel(new BorderLayout(0, CELL_GAP));
        panel.add(weekdayHeader, BorderLayout.NORTH);
        panel.add(gridPanel, BorderLayout.CENTER);
        return panel;
    }

    void renderGrid(YearMonth month, ZoneId zone, List<CalendarEventRow> events, List<HolidayRow> holidays) {
        gridPanel.removeAll();
        // DayOfWeek values run Monday=1..Sunday=7; the grid starts on Sunday.
        final int leadingBlanks = month.atDay(1).getDayOfWeek().getValue() % DAYS_PER_WEEK;
        final int usedCells = leadingBlanks + month.lengthOfMonth();
        final int totalCells = (usedCells + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK * DAYS_PER_WEEK;
        final LocalDate today = LocalDate.now(zone);
        for (int cell = 0; cell < totalCells; cell++) {
            final int day = cell - leadingBlanks + 1;
            if (day >= 1 && day <= month.lengthOfMonth()) {
                gridPanel.add(dayCell(day, month.atDay(day).equals(today), events, holidays));
            }
            else {
                final JPanel blank = new JPanel();
                blank.setBackground(CampusStyle.PAPER);
                gridPanel.add(blank);
            }
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JComponent dayCell(int day, boolean today, List<CalendarEventRow> events, List<HolidayRow> holidays) {
        final List<CalendarEventRow> activities = events.stream().filter(row -> row.getDayOfMonth() == day)
                .collect(Collectors.toList());
        final JComponent cell;
        final JPanel lines = AgendaCards.column();
        if (activities.isEmpty()) {
            cell = new JPanel();
            cell.setBackground(CampusStyle.WHITE);
        }
        else {
            cell = activityButton(activities, lines);
        }
        for (HolidayRow holiday : holidays) {
            if (holiday.getDayOfMonth() == day) {
                final JLabel label = CampusStyle.label(holiday.getName(), CampusStyle.SMALL, false);
                label.setForeground(HOLIDAY_COLOR);
                lines.add(label);
            }
        }
        cell.setLayout(new BorderLayout());
        cell.setBorder(dayBorder(today));
        final JLabel number = CampusStyle.label(String.valueOf(day), CampusStyle.BODY, false);
        number.setFont(number.getFont().deriveFont(Font.BOLD));
        cell.add(number, BorderLayout.NORTH);
        cell.add(lines, BorderLayout.CENTER);
        return cell;
    }

    private JButton activityButton(List<CalendarEventRow> activities, JPanel lines) {
        final JButton button = new JButton();
        button.setBackground(CampusStyle.MINT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(click -> chooseActivity(button, activities));
        final CalendarEventRow first = activities.get(0);
        String caption = first.getTimeText();
        if (activities.size() > 1) {
            caption = activities.size() + " activities";
        }
        lines.add(CampusStyle.label(caption, CampusStyle.SMALL, false));
        lines.add(CampusStyle.label(first.getTitle(), CampusStyle.SMALL, false));
        final String names = activities.stream().map(CalendarEventRow::getTitle).collect(Collectors.joining(", "));
        button.setToolTipText(names);
        button.getAccessibleContext().setAccessibleName(first.getFormattedDateTime() + " - " + names);
        return button;
    }

    private void chooseActivity(JButton anchor, List<CalendarEventRow> activities) {
        if (activities.size() == 1) {
            open.accept(activities.get(0));
        }
        else {
            final JPopupMenu choices = new JPopupMenu();
            for (CalendarEventRow row : activities) {
                final JMenuItem item = new JMenuItem(row.getTimeText() + "   " + row.getTitle());
                item.putClientProperty("html.disable", true);
                item.addActionListener(click -> open.accept(row));
                choices.add(item);
            }
            choices.show(anchor, 0, anchor.getHeight());
        }
    }

    /**
     * Builds the cell border: plain padding, or a blue outline around today's cell.
     *
     * @param isToday whether the cell shows today's date
     * @return the border for the cell
     */
    private static Border dayBorder(boolean isToday) {
        final Border border;
        if (isToday) {
            final int inner = CELL_PADDING - 2;
            border = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CampusStyle.FOREST, 2),
                    BorderFactory.createEmptyBorder(inner, inner, inner, inner));
        }
        else {
            border = BorderFactory.createEmptyBorder(CELL_PADDING, CELL_PADDING, CELL_PADDING, CELL_PADDING);
        }
        return border;
    }

}
