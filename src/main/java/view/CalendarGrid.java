package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** Renders weekday headings and event and holiday cells for one calendar month. */
final class CalendarGrid {
    private static final int DAYS_PER_WEEK = 7;
    private static final int CELL_GAP = 2;
    private static final int CELL_PADDING = 3;
    private static final int CELL_TEXT_WIDTH = 76;
    private static final Color HOLIDAY_COLOR = new Color(176, 0, 32);
    private static final Color EVENT_COLOR = new Color(0, 70, 140);
    private static final Color GRID_LINE_COLOR = new Color(205, 205, 205);
    private static final Color TODAY_COLOR = new Color(0, 90, 200);
    private static final Color OUTSIDE_MONTH_COLOR = new Color(245, 245, 245);
    private final JPanel weekdayHeader = new JPanel(new GridLayout(1, DAYS_PER_WEEK, CELL_GAP, 0));
    private final JPanel gridPanel = new JPanel(new GridLayout(0, DAYS_PER_WEEK, CELL_GAP, CELL_GAP));

    JPanel buildMonthPanel() {
        for (int i = 0; i < DAYS_PER_WEEK; i++) {
            final DayOfWeek day = DayOfWeek.SUNDAY.plus(i);
            final JLabel header = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    SwingConstants.CENTER);
            header.setFont(header.getFont().deriveFont(Font.BOLD));
            weekdayHeader.add(header);
        }
        gridPanel.setBackground(GRID_LINE_COLOR);
        gridPanel.setBorder(BorderFactory.createLineBorder(GRID_LINE_COLOR));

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
                blank.setBackground(OUTSIDE_MONTH_COLOR);
                gridPanel.add(blank);
            }
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private static JPanel dayCell(int day, boolean isToday, List<CalendarEventRow> events, List<HolidayRow> holidays) {
        final JPanel cell = new JPanel(new BorderLayout());
        cell.setBackground(Color.WHITE);
        cell.setBorder(dayBorder(isToday));

        final JLabel number = new JLabel(String.valueOf(day));
        number.setFont(number.getFont().deriveFont(Font.BOLD));
        if (isToday) {
            number.setForeground(TODAY_COLOR);
        }
        cell.add(number, BorderLayout.NORTH);

        final StringBuilder html = new StringBuilder("<html><div style='width:" + CELL_TEXT_WIDTH + "px'>");
        final StringBuilder tooltip = new StringBuilder();
        for (HolidayRow holiday : holidays) {
            if (holiday.getDayOfMonth() == day) {
                html.append("<font color='").append(hex(HOLIDAY_COLOR)).append("'>")
                        .append(escapeHtml(holiday.getName())).append("</font><br>");
                tooltip.append(holiday.getName()).append(" (holiday)  ");
            }
        }
        for (CalendarEventRow event : events) {
            if (event.getDayOfMonth() == day) {
                html.append("<font color='").append(hex(EVENT_COLOR)).append("'>")
                        .append(escapeHtml(event.getTimeText() + ' ' + event.getTitle())).append("</font><br>");
                tooltip.append(event.getTimeText()).append(' ').append(event.getTitle()).append("  ");
            }
        }
        html.append("</div></html>");
        final JLabel content = new JLabel(html.toString());
        content.setVerticalAlignment(SwingConstants.TOP);
        cell.add(content, BorderLayout.CENTER);
        if (tooltip.length() > 0) {
            cell.setToolTipText(tooltip.toString().trim());
            content.setToolTipText(tooltip.toString().trim());
        }
        return cell;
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
            border = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TODAY_COLOR, 2),
                    BorderFactory.createEmptyBorder(inner, inner, inner, inner));
        }
        else {
            border = BorderFactory.createEmptyBorder(CELL_PADDING, CELL_PADDING, CELL_PADDING, CELL_PADDING);
        }
        return border;
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
