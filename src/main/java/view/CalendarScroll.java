package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Point;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;

import interface_adapter.calendar.CalendarState;
import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarState.HolidayRow;

/** A continuous strip of months. Replacing off-screen months preserves the position within the visible one. */
final class CalendarScroll extends JScrollPane {
    private static final int WHEEL_STEP = 22;
    private static final int HEIGHT = 425;
    private static final int RADIUS = 2;
    private static final int FOCUS_OFFSET = 70;
    private static final int HEADING_TOP = 3;
    private static final int HEADING_BOTTOM = 5;
    private static final int EDGE = 6;
    private final CalendarNeighbors neighbors = new CalendarNeighbors(this);
    private final JPanel strip = new JPanel(new GridLayout(0, 1));
    private final Map<YearMonth, MonthPage> pages = new HashMap<>();
    private final Consumer<CalendarEventRow> open;
    private final Consumer<YearMonth> select;
    private final Timer settle = new Timer(90, event -> settle());
    private LocalDate today;
    private YearMonth center;
    private boolean positioning;

    CalendarScroll(Consumer<CalendarEventRow> open, Consumer<YearMonth> select) {
        this.open = open;
        this.select = select;
        strip.setBackground(CampusStyle.PAPER);
        setViewportView(strip);
        setBorder(BorderFactory.createEmptyBorder());
        setBackground(CampusStyle.PAPER);
        getViewport().setBackground(CampusStyle.PAPER);
        setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        getVerticalScrollBar().setUnitIncrement(WHEEL_STEP);
        getViewport().getAccessibleContext().setAccessibleName("Scrollable monthly calendar");
        settle.setRepeats(false);
        getViewport().addChangeListener(event -> {
            if (!positioning && isShowing()) {
                settle.restart();
            }
        });
    }

    void reset(YearMonth month, LocalDate date) {
        pages.clear();
        today = date;
        position(month, 0);
    }

    void jump(YearMonth month) {
        position(month, 0);
    }

    private void settle() {
        if (center != null && isShowing()) {
            final int offset = getViewport().getViewPosition().y - RADIUS * HEIGHT;
            final int months = Math.floorDiv(offset + FOCUS_OFFSET, HEIGHT);
            if (months != 0) {
                final YearMonth next = center.plusMonths(months);
                position(next, offset - months * HEIGHT);
                select.accept(next);
            }
        }
    }

    private void position(YearMonth month, int offset) {
        neighbors.cancel();
        positioning = true;
        settle.stop();
        center = month;
        strip.removeAll();
        pages.keySet().removeIf(key -> {
            return key.isBefore(month.minusMonths(RADIUS)) || key.isAfter(month.plusMonths(RADIUS));
        });
        for (int step = -RADIUS; step <= RADIUS; step++) {
            final YearMonth key = month.plusMonths(step);
            strip.add(pages.computeIfAbsent(key, this::createPage));
        }
        final int height = HEIGHT * (RADIUS * 2 + 1);
        strip.setPreferredSize(new Dimension(1, height));
        getViewport().setViewSize(new Dimension(getViewport().getExtentSize().width, height));
        strip.revalidate();
        getViewport().setViewPosition(new Point(0, RADIUS * HEIGHT + offset));
        positioning = false;
        repaint();
    }

    private MonthPage createPage(YearMonth month) {
        final MonthPage page = new MonthPage(month, open);
        page.grid.renderGrid(month, today, List.of(), List.of());
        return page;
    }

    void setAdjacentReader(BiFunction<String, YearMonth, CalendarState> reader) {
        neighbors.setReader(reader);
    }

    void display(CalendarState state) {
        final YearMonth month = YearMonth.of(state.getYear(), state.getMonth());
        render(month, state.getEvents(), state.getHolidays());
        if (month.equals(center)) {
            neighbors.load(month, state.getOwnerUserId());
        }
    }

    void render(YearMonth month, List<CalendarEventRow> events, List<HolidayRow> holidays) {
        final MonthPage page = pages.get(month);
        if (page != null) {
            page.grid.renderGrid(month, today, events, holidays);
        }
    }

    /** A month heading and its Sunday-first grid. */
    private static final class MonthPage extends JPanel {
        private final CalendarGrid grid;

        MonthPage(YearMonth month, Consumer<CalendarEventRow> open) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, EDGE));
            grid = new CalendarGrid(open);
            final var heading = CampusStyle.label(CalendarMonthPicker.title(month), CampusStyle.BODY, false);
            heading.setFont(CampusStyle.medium(CampusStyle.BODY));
            heading.setForeground(CampusStyle.MUTED);
            heading.setBorder(BorderFactory.createEmptyBorder(HEADING_TOP, 2, HEADING_BOTTOM, 0));
            add(heading, BorderLayout.NORTH);
            add(grid.buildMonthPanel());
        }
    }
}
