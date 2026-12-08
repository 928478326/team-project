package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.text.DefaultCaret;

/** Layout and text styles shared by the profile editor and saved card. */
final class ProfileLayout {
    static final int GAP = 12;
    static final int PAD = 20;
    static final int HEADING = 18;
    static final int TITLE = 26;
    static final Color CANVAS = CampusStyle.PAPER;
    static final Color INK = CampusStyle.INK;
    static final Color MUTED = CampusStyle.MUTED;
    static final Color TEAL = CampusStyle.FOREST;
    static final Color LINE = CampusStyle.LINE;

    private ProfileLayout() {
    }

    static JLabel heading(String text, int size) {
        final JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        label.setFont(CampusStyle.display(size));
        label.setForeground(INK);
        return label;
    }

    static JPanel column() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        return panel;
    }

    static void append(JPanel column, Component component) {
        final GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = 0;
        cell.weightx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(0, 0, GAP, 0);
        column.add(component, cell);
    }

    static JPanel card(String title, JComponent content) {
        final JPanel panel = CampusStyle.panel(CampusStyle.WHITE, PAD + 2);
        ((BorderLayout) panel.getLayout()).setVgap(GAP + 2);
        panel.add(heading(title, HEADING - 1), BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    static JTextArea wrappingText() {
        final JTextArea area = new JTextArea();
        area.setFont(CampusStyle.text(CampusStyle.BODY));
        area.setMargin(new Insets(0, 0, 0, 0));
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setForeground(INK);
        if (area.getCaret() instanceof DefaultCaret) {
            // Read-only copy must not drag the surrounding page to its last line when the text changes.
            ((DefaultCaret) area.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        }
        return area;
    }

    static JPanel field(String caption, JComponent input) {
        final JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        final JLabel label = new JLabel(caption);
        label.putClientProperty("html.disable", true);
        label.setLabelFor(input);
        label.setFont(CampusStyle.medium(CampusStyle.FINE));
        label.setForeground(MUTED);
        panel.add(label, BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }
}
