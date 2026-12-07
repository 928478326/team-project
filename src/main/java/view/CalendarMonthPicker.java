package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;

/** Month heading with direct navigation to earlier years and months. */
final class CalendarMonthPicker extends JButton {
    private static final char DOWN = 0x25BE;
    private static final int COLUMNS = 3;
    private final Consumer<YearMonth> select;
    private YearMonth displayed;
    private int year;

    CalendarMonthPicker(Consumer<YearMonth> select) {
        this.select = select;
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, CampusStyle.GAP));
        setContentAreaFilled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(CampusStyle.label("", CampusStyle.LARGE, true).getFont());
        setToolTipText("Choose month and year");
        addActionListener(event -> open());
    }

    void display(YearMonth month) {
        displayed = month;
        final String title = title(month);
        setText(title + " " + DOWN);
        getAccessibleContext().setAccessibleName("Choose month, " + title);
    }

    static String title(YearMonth month) {
        return month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear();
    }

    private void open() {
        year = displayed.getYear();
        final JPopupMenu popup = new JPopupMenu();
        final JPanel page = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP);
        final JLabel caption = CampusStyle.label(String.valueOf(year), CampusStyle.PAD, true);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        final JPanel years = CampusStyle.panel(CampusStyle.WHITE, 0);
        years.add(CampusStyle.button("Previous year", () -> caption.setText(String.valueOf(--year)), false),
                BorderLayout.WEST);
        years.add(caption);
        years.add(CampusStyle.button("Next year", () -> caption.setText(String.valueOf(++year)), false),
                BorderLayout.EAST);
        page.add(years, BorderLayout.NORTH);
        final JPanel months = new JPanel(new GridLayout(0, COLUMNS, CampusStyle.GAP, CampusStyle.GAP));
        months.setOpaque(false);
        for (Month month : Month.values()) {
            months.add(CampusStyle.button(month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), () -> {
                popup.setVisible(false);
                select.accept(YearMonth.of(year, month));
                requestFocusInWindow();
            }, false));
        }
        page.add(months);
        popup.add(page);
        popup.show(this, 0, getHeight());
    }
}
