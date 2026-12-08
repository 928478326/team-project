package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.time.YearMonth;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Month navigation and export actions for the personal calendar. */
final class CalendarToolbar extends JPanel {
    private final CalendarMonthPicker picker;
    private final JButton previous;
    private final JButton next;
    private final JButton current;
    private final JButton export;
    private YearMonth displayed;

    CalendarToolbar(Consumer<YearMonth> show, Runnable thisMonth, Runnable exportMonth) {
        super(new BorderLayout(CampusStyle.GAP, 0));
        setOpaque(false);
        picker = new CalendarMonthPicker(show);
        previous = CampusStyle.button("Previous", () -> show.accept(displayed.minusMonths(1)), false);
        next = CampusStyle.button("Next", () -> show.accept(displayed.plusMonths(1)), false);
        current = CampusStyle.button("This month", thisMonth, false);
        export = CampusStyle.tonal(CampusStyle.button("Export .ics", exportMonth, false));
        previous.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_LEFT, CampusStyle.BODY));
        next.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_RIGHT, CampusStyle.BODY));
        next.setHorizontalTextPosition(SwingConstants.LEADING);
        export.setIcon(new CampusIcon(CampusIcon.Shape.DOWNLOAD, CampusStyle.BODY));

        final JPanel month = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        month.setOpaque(false);
        month.add(picker);
        add(centered(month), BorderLayout.WEST);

        final int gap = CampusStyle.GAP - 2;
        final JPanel steps = new JPanel(new FlowLayout(FlowLayout.TRAILING, gap, 0));
        steps.setOpaque(false);
        steps.add(previous);
        steps.add(current);
        steps.add(next);
        steps.add(Box.createHorizontalStrut(gap / 2));
        steps.add(export);
        final JPanel actions = centered(steps);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, -gap));
        add(actions, BorderLayout.EAST);
    }

    /**
     * Centers a row vertically so the title and the buttons share one middle line.
     * @param row content to center
     * @return the wrapping panel
     */
    private static JPanel centered(JPanel row) {
        final JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        holder.add(row);
        return holder;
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
