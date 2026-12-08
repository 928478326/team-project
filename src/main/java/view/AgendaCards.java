package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Layouts for the featured invitation, smaller activity rows and schedule summary. */
final class AgendaCards {
    private static final int FEATURE_SIZE = 26;
    private static final int CARD_SIZE = 17;
    private static final int FEATURE_PAD = 26;
    private static final int BUTTON_INSET = 18;
    private static final Color FEATURE_TEXT = new Color(0xD6E5DC);

    private AgendaCards() {
    }

    static JPanel event(EventRow row, boolean feature, String caption, Runnable open) {
        return event(row, feature, caption, "View activity", open);
    }

    static JPanel event(EventRow row, boolean feature, String caption, String action, Runnable open) {
        Color text = CampusStyle.INK;
        Color accent = CampusStyle.MUTED;
        Color quiet = CampusStyle.MUTED;
        int size = CARD_SIZE;
        if (feature) {
            text = CampusStyle.WHITE;
            accent = CampusStyle.GOLD;
            quiet = FEATURE_TEXT;
            size = FEATURE_SIZE;
        }
        final CampusCard card = surface(feature);
        final JLabel context = CampusStyle.label(caption + "    /    " + row.getCommunityName(), CampusStyle.SMALL,
                false);
        context.setFont(CampusStyle.medium(CampusStyle.FINE));
        context.setForeground(accent);
        card.add(context, BorderLayout.NORTH);
        final JPanel words = new JPanel(new BorderLayout(0, CampusStyle.TIGHT));
        words.setOpaque(false);
        words.add(copy(row.getTitle(), size, text), BorderLayout.NORTH);
        if (feature && !row.getDescription().isBlank()) {
            words.add(copy(row.getDescription(), CampusStyle.BODY, quiet), BorderLayout.CENTER);
        }
        card.add(words, BorderLayout.CENTER);
        card.add(footer(row, quiet, viewButton(feature, action, open)), BorderLayout.SOUTH);
        return card;
    }

    private static CampusCard surface(boolean feature) {
        final CampusCard card;
        if (feature) {
            card = new CampusCard(CampusStyle.FOREST);
            card.setBlend(CampusStyle.DEEP);
            card.setPadding(FEATURE_PAD);
            card.setArc(CampusStyle.HERO_ARC);
        }
        else {
            card = new CampusCard(CampusStyle.WHITE);
        }
        card.setLayout(new BorderLayout(CampusStyle.GAP, CampusStyle.GAP - 2));
        return card;
    }

    private static JPanel footer(EventRow row, Color quiet, JButton view) {
        final JPanel footer = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(CampusStyle.TIGHT, 0, 0, 0));
        final JLabel when = CampusStyle.label(row.getStartsAtDisplay() + "  /  " + row.getJoinedCount()
                + " of " + row.getCapacity() + " going", CampusStyle.SMALL, false);
        when.setForeground(quiet);
        when.setIcon(new CampusIcon(CampusIcon.Shape.CLOCK, CampusStyle.BODY + 1));
        when.setIconTextGap(CampusStyle.ICON_GAP);
        footer.add(when, BorderLayout.CENTER);
        footer.add(view, BorderLayout.EAST);
        return footer;
    }

    private static JButton viewButton(boolean feature, String action, Runnable open) {
        final JButton view = CampusStyle.button(action, open, false);
        if (feature) {
            view.setForeground(CampusStyle.FOREST);
            view.setFont(CampusStyle.display(CampusStyle.CONTROL_SIZE));
            view.putClientProperty("FlatLaf.style", "arc: 16; borderWidth: 0; hoverBackground: #EAF4EE;"
                    + "pressedBackground: #D7EADF; focusedBackground: #FFFFFF");
            view.setMargin(new Insets(CampusStyle.GAP - 2, BUTTON_INSET, CampusStyle.GAP - 2, BUTTON_INSET));
        }
        else {
            CampusStyle.tonal(view);
        }
        return view;
    }

    static JTextArea copy(String value, int size, Color color) {
        final JTextArea text = new JTextArea(value);
        if (size >= CARD_SIZE) {
            text.setFont(CampusStyle.display(size));
        }
        else {
            text.setFont(CampusStyle.text(size));
        }
        text.setForeground(color);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setMargin(new Insets(0, 0, 0, 0));
        text.setBorder(BorderFactory.createEmptyBorder());
        return text;
    }

    static JPanel section(String title, Component content) {
        final JPanel panel = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        panel.add(CampusStyle.label(title, CARD_SIZE, true), BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    static JPanel actions(JButton... buttons) {
        final int gap = CampusStyle.GAP - 2;
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        row.setBorder(BorderFactory.createEmptyBorder(0, -gap, 0, 0));
        row.setOpaque(false);
        for (JButton button : buttons) {
            row.add(button);
        }
        return row;
    }

    static JPanel column() {
        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }
}
