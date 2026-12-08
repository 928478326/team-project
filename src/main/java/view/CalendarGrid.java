package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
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

import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** Renders weekday headings and event and holiday cells for one calendar month. */
final class CalendarGrid {
    private static final int DAYS_PER_WEEK = 7;
    private static final int CELL_GAP = 1;
    private static final int CELL_PADDING = 4;
    private static final int CARD_PADDING = 10;
    private static final int HEADER_GAP = 6;
    private static final int TODAY_SIDE = 6;
    private static final float DAY_SIZE = 12f;
    private static final float TIME_SIZE = 10.5f;
    private static final float NAME_SIZE = 11.5f;
    private static final Color HOLIDAY_COLOR = new Color(0xA3582B);
    private static final Color BLANK = new Color(0xF8FAF7);
    private static final Color TODAY = new Color(0xF2F9F4);
    private final Consumer<CalendarEventRow> open;
    private final JPanel weekdayHeader = new JPanel(new GridLayout(1, DAYS_PER_WEEK, CELL_GAP, 0));
    private final JPanel gridPanel = new JPanel(new Cells());

    CalendarGrid(Consumer<CalendarEventRow> open) {
        this.open = open;
    }

    JPanel buildMonthPanel() {
        for (int i = 0; i < DAYS_PER_WEEK; i++) {
            final DayOfWeek day = DayOfWeek.SUNDAY.plus(i);
            final JLabel header = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    SwingConstants.CENTER);
            header.setFont(CampusStyle.medium(DAY_SIZE));
            header.setForeground(CampusStyle.MUTED);
            weekdayHeader.add(header);
        }
        weekdayHeader.setOpaque(false);
        weekdayHeader.setBorder(BorderFactory.createEmptyBorder(0, 0, HEADER_GAP, 0));
        gridPanel.setBackground(CampusStyle.LINE);
        gridPanel.setBorder(BorderFactory.createLineBorder(CampusStyle.LINE));

        final CampusCard panel = new CampusCard(CampusStyle.WHITE);
        panel.setLayout(new BorderLayout());
        panel.setPadding(CARD_PADDING, CARD_PADDING + 2);
        panel.add(weekdayHeader, BorderLayout.NORTH);
        panel.add(gridPanel, BorderLayout.CENTER);
        return panel;
    }

    void renderGrid(YearMonth month, LocalDate today, List<CalendarEventRow> events, List<HolidayRow> holidays) {
        gridPanel.removeAll();
        // DayOfWeek values run Monday=1..Sunday=7; the grid starts on Sunday.
        final int leadingBlanks = month.atDay(1).getDayOfWeek().getValue() % DAYS_PER_WEEK;
        final int usedCells = leadingBlanks + month.lengthOfMonth();
        final int totalCells = (usedCells + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK * DAYS_PER_WEEK;
        for (int cell = 0; cell < totalCells; cell++) {
            final int day = cell - leadingBlanks + 1;
            if (day >= 1 && day <= month.lengthOfMonth()) {
                gridPanel.add(dayCell(day, month.atDay(day).equals(today), events, holidays));
            }
            else {
                final JPanel blank = new JPanel();
                blank.setBackground(BLANK);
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
        }
        else {
            cell = activityButton(activities, lines);
        }
        cell.setBackground(CampusStyle.WHITE);
        if (today) {
            cell.setBackground(TODAY);
        }
        final JPanel date = dateCorner(day, today);
        JPanel notes = lines;
        if (!activities.isEmpty()) {
            // A booked day keeps its rows for the activity, so holidays sit beside the date.
            notes = new JPanel(new GridLayout(1, 0, 2, 0));
            notes.setOpaque(false);
            date.add(notes, BorderLayout.CENTER);
        }
        for (HolidayRow holiday : holidays) {
            if (holiday.getDayOfMonth() == day) {
                notes.add(holidayLabel(holiday.getName()));
                if (activities.isEmpty()) {
                    cell.setToolTipText(holiday.getName());
                }
            }
        }
        cell.setLayout(new BorderLayout());
        cell.setBorder(BorderFactory.createEmptyBorder(CELL_PADDING, CELL_PADDING, 2, CELL_PADDING));
        cell.add(date, BorderLayout.NORTH);
        cell.add(lines, BorderLayout.CENTER);
        return cell;
    }

    private static JLabel holidayLabel(String name) {
        final JLabel label = CampusStyle.label(name, CampusStyle.SMALL, false);
        label.setFont(CampusStyle.medium(NAME_SIZE));
        label.setForeground(HOLIDAY_COLOR);
        label.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));
        return label;
    }

    private static JPanel dateCorner(int day, boolean today) {
        JLabel number = CampusStyle.label(String.valueOf(day), CampusStyle.SMALL, false);
        number.setFont(CampusStyle.medium(DAY_SIZE));
        number.setForeground(CampusStyle.MUTED);
        number.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        if (today) {
            number = new Tag(String.valueOf(day), CampusStyle.FOREST, CampusStyle.WHITE);
            number.setBorder(BorderFactory.createEmptyBorder(0, TODAY_SIDE, 0, TODAY_SIDE));
            number.getAccessibleContext().setAccessibleName("Today, " + day);
        }
        final JPanel date = new JPanel(new BorderLayout(2, 0));
        date.setOpaque(false);
        date.add(number, BorderLayout.WEST);
        return date;
    }

    private JButton activityButton(List<CalendarEventRow> activities, JPanel lines) {
        final JButton button = new JButton();
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(click -> chooseActivity(button, activities));
        final CalendarEventRow first = activities.get(0);
        String caption = first.getTimeText();
        if (activities.size() > 1) {
            caption = activities.size() + " activities";
        }
        final JLabel time = CampusStyle.label(caption, CampusStyle.SMALL, false);
        time.setFont(CampusStyle.display(TIME_SIZE));
        time.setForeground(CampusStyle.FOREST);
        final JLabel name = CampusStyle.label(first.getTitle(), CampusStyle.SMALL, false);
        name.setFont(CampusStyle.text(NAME_SIZE));
        lines.add(new Chip(time, name));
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

    /** Seven columns that share leftover pixels, so every grid line stays one pixel wide. */
    private static final class Cells implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component component) {
            // Cells are placed by their order alone.
        }

        @Override
        public void removeLayoutComponent(Component component) {
            // Cells are placed by their order alone.
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int width = 0;
            int height = 0;
            for (Component child : parent.getComponents()) {
                final Dimension size = child.getPreferredSize();
                width = Math.max(width, size.width);
                height = Math.max(height, size.height);
            }
            final Insets insets = parent.getInsets();
            final int rows = parent.getComponentCount() / DAYS_PER_WEEK;
            return new Dimension(insets.left + insets.right + DAYS_PER_WEEK * (width + CELL_GAP) - CELL_GAP,
                    insets.top + insets.bottom + rows * (height + CELL_GAP) - CELL_GAP);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            final Insets insets = parent.getInsets();
            return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
        }

        @Override
        public void layoutContainer(Container parent) {
            final Insets insets = parent.getInsets();
            final int rows = parent.getComponentCount() / DAYS_PER_WEEK;
            final int width = parent.getWidth() - insets.left - insets.right + CELL_GAP;
            final int height = parent.getHeight() - insets.top - insets.bottom + CELL_GAP;
            for (int index = 0; index < rows * DAYS_PER_WEEK; index++) {
                final int column = index % DAYS_PER_WEEK;
                final int row = index / DAYS_PER_WEEK;
                final int left = width * column / DAYS_PER_WEEK;
                final int right = width * (column + 1) / DAYS_PER_WEEK - CELL_GAP;
                final int top = height * row / rows;
                final int bottom = height * (row + 1) / rows - CELL_GAP;
                parent.getComponent(index).setBounds(insets.left + left, insets.top + top, right - left,
                        bottom - top);
            }
        }
    }

    /** A tinted block that marks a booked activity inside its day. */
    private static final class Chip extends JPanel {
        private static final int ARC = 8;
        private static final int BAR = 3;
        private static final int INSET = 7;
        /** Lines sit closer than their label heights because the type carries its own leading. */
        private static final int TIGHT = -3;

        Chip(JLabel time, JLabel name) {
            setLayout(new Stack(TIGHT));
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(1, INSET, 1, BAR));
            add(time);
            add(name);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D pen = (Graphics2D) graphics.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(CampusStyle.MINT);
            pen.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
            pen.setColor(CampusStyle.FOREST);
            pen.fillRoundRect(0, 0, BAR, getHeight(), BAR, BAR);
            pen.dispose();
        }
    }

}
