package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.YearMonth;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JPanel;

/** Month navigation and export actions for the personal calendar. */
final class CalendarToolbar extends JPanel {
    private final CalendarMonthPicker picker;
    private final JButton previous;
    private final JButton next;
    private final JButton current;
    private final JButton export;
    private YearMonth displayed;

    CalendarToolbar(Consumer<YearMonth> show, Runnable thisMonth, Runnable exportMonth) {
        super(new BorderLayout());
        picker = new CalendarMonthPicker(show);
        previous = CampusStyle.button("Previous", () -> show.accept(displayed.minusMonths(1)), false);
        next = CampusStyle.button("Next", () -> show.accept(displayed.plusMonths(1)), false);
        current = CampusStyle.button("This month", thisMonth, false);
        export = CampusStyle.button("Export .ics", exportMonth, false);
        final JPanel months = new JPanel(new FlowLayout(FlowLayout.LEADING, CampusStyle.GAP, 0));
        months.add(picker);
        months.add(previous);
        months.add(next);
        months.add(current);
        add(months, BorderLayout.WEST);
        add(AgendaCards.actions(export), BorderLayout.EAST);
    }

    void display(YearMonth month) {
        displayed = month;
        picker.display(month);
    }

    void setLoading(boolean loading) {
        picker.setEnabled(!loading);
        previous.setEnabled(!loading);
        next.setEnabled(!loading);
        current.setEnabled(!loading);
        export.setEnabled(!loading);
    }
}
