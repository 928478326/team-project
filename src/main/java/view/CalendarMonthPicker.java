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
    private static final int POPUP_PADDING = 12;
    private final Consumer<YearMonth> select;
    private YearMonth displayed;
    private int year;

    CalendarMonthPicker(Consumer<YearMonth> select) {
        this.select = select;
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, CampusStyle.GAP));
        setContentAreaFilled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(CampusStyle.display(CampusStyle.LARGE - 2));
        setForeground(CampusStyle.INK);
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
        // Without the native shadow the popup is drawn inside the window, as part of its component tree.
        popup.putClientProperty("Popup.dropShadowPainted", false);
        popup.setBorder(BorderFactory.createEmptyBorder());
        popup.setBackground(CampusStyle.PAPER);
        popup.add(chooser(popup));
        popup.show(this, 0, getHeight());
    }

    /**
     * Builds the year stepper above the twelve month buttons.
     * @param popup menu to close once a month is picked
     * @return the popup content
     */
    private JPanel chooser(JPopupMenu popup) {
        final JLabel caption = CampusStyle.label(String.valueOf(year), CampusStyle.TITLE, true);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        final JPanel months = new JPanel(new GridLayout(0, COLUMNS, CampusStyle.GAP - 2, CampusStyle.GAP - 2));
        months.setOpaque(false);
        for (Month month : Month.values()) {
            months.add(CampusStyle.button(month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), () -> {
                popup.setVisible(false);
                select.accept(YearMonth.of(year, month));
                requestFocusInWindow();
            }, false));
        }
        final JButton earlier = CampusStyle.button("Previous year", () -> turn(-1, caption, months), false);
        earlier.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_LEFT, CampusStyle.SMALL));
        final JButton later = CampusStyle.button("Next year", () -> turn(1, caption, months), false);
        later.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_RIGHT, CampusStyle.SMALL));
        later.setHorizontalTextPosition(SwingConstants.LEADING);
        final JPanel years = CampusStyle.panel(CampusStyle.WHITE, 0);
        years.add(earlier, BorderLayout.WEST);
        years.add(caption);
        years.add(later, BorderLayout.EAST);
        final JPanel page = CampusStyle.panel(CampusStyle.WHITE, POPUP_PADDING);
        page.add(years, BorderLayout.NORTH);
        page.add(months);
        turn(0, caption, months);
        return page;
    }

    /**
     * Moves the popup to another year and marks the month that is on screen.
     * @param years how many years to move by
     * @param caption label naming the year
     * @param months the twelve month buttons in calendar order
     */
    private void turn(int years, JLabel caption, JPanel months) {
        year += years;
        caption.setText(String.valueOf(year));
        for (int index = 0; index < months.getComponentCount(); index++) {
            final JButton choice = (JButton) months.getComponent(index);
            if (year == displayed.getYear() && index + 1 == displayed.getMonthValue()) {
                CampusStyle.tonal(choice);
            }
            else {
                CampusStyle.select(choice, false);
            }
        }
    }
}
