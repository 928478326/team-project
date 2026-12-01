package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/** Shared type, color and controls for the campus desktop. */
public final class CampusStyle {
    static final Color PAPER = new Color(0xFAF9F4);
    static final Color WHITE = new Color(0xFFFEFA);
    static final Color ERROR = new Color(0x983929);
    static final Color INK = new Color(0x18372E);
    static final Color FOREST = new Color(0x205340);
    static final Color MUTED = new Color(0x51675C);
    static final Color LINE = new Color(0xD5DED2);
    static final Color MINT = new Color(0xE5EEE1);
    static final Color GOLD = new Color(0xF7CF87);
    static final int SMALL = 13;
    static final int BODY = 15;
    static final int PAD = 20;
    static final int LARGE = 32;
    static final int GAP = 10;
    private static final int ROW = 32;

    private CampusStyle() {
    }

    /** Applies the desktop theme before feature views are created. */
    public static void install() {
        final var regular = new FontUIResource(Font.SANS_SERIF, Font.PLAIN, SMALL);
        for (String component : new String[]{"Button", "Label", "Table", "TableHeader", "TextField", "TextArea",
            "PasswordField", "ComboBox", "List", "TabbedPane", "CheckBox", "TitledBorder", "Spinner"}) {
            UIManager.put(component + ".font", regular);
        }
        UIManager.put("Panel.background", PAPER);
        UIManager.put("Label.foreground", INK);
        UIManager.put("CheckBox.background", PAPER);
        UIManager.put("Table.selectionBackground", MINT);
        UIManager.put("Table.selectionForeground", INK);
        UIManager.put("Table.gridColor", LINE);
        UIManager.put("Table.rowHeight", ROW);
        UIManager.put("TableHeader.background", MINT);
        UIManager.put("Viewport.background", WHITE);
        UIManager.put("ButtonUI", "javax.swing.plaf.basic.BasicButtonUI");
        UIManager.put("Button.background", WHITE);
        UIManager.put("Button.foreground", INK);
        UIManager.put("Button.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(GAP / 2, GAP, GAP / 2, GAP)));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(LINE));
    }

    static JLabel label(String text, int size, boolean serif) {
        final JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        String family = Font.SANS_SERIF;
        if (serif) {
            family = Font.SERIF;
        }
        label.setFont(new Font(family, Font.PLAIN, size));
        label.setForeground(INK);
        return label;
    }

    static JButton button(String text, Runnable click, boolean primary) {
        final JButton button = new JButton(text);
        button.addActionListener(event -> click.run());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        select(button, primary);
        return button;
    }

    static void select(JButton button, boolean selected) {
        button.setBackground(WHITE);
        button.setForeground(INK);
        if (selected) {
            button.setBackground(FOREST);
            button.setForeground(WHITE);
        }
    }

    static JPanel panel(Color surface, int padding) {
        final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
        panel.setBackground(surface);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return panel;
    }
}
