package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Layouts for the featured invitation, smaller activity rows and schedule summary. */
final class AgendaCards {
    private static final int FEATURE_SIZE = 30;
    private static final int CARD_SIZE = 21;

    private AgendaCards() {
    }

    static JPanel event(EventRow row, boolean feature, String caption, Runnable open) {
        return event(row, feature, caption, "View activity", open);
    }

    static JPanel event(EventRow row, boolean feature, String caption, String action, Runnable open) {
        Color surface = CampusStyle.WHITE;
        Color text = CampusStyle.INK;
        Color accent = CampusStyle.MUTED;
        int size = CARD_SIZE;
        if (feature) {
            surface = CampusStyle.FOREST;
            text = CampusStyle.WHITE;
            accent = CampusStyle.GOLD;
            size = FEATURE_SIZE;
        }
        final JPanel card = CampusStyle.panel(surface, CampusStyle.PAD);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CampusStyle.LINE),
                card.getBorder()));
        final JLabel context = CampusStyle.label(caption + "    /    " + row.getCommunityName(), CampusStyle.SMALL,
                false);
        context.setForeground(accent);
        card.add(context, BorderLayout.NORTH);
        final JPanel words = CampusStyle.panel(surface, 0);
        final JTextArea title = copy(row.getTitle(), size, text);
        title.setFont(new Font(Font.SERIF, Font.PLAIN, size));
        words.add(title, BorderLayout.NORTH);
        if (feature && !row.getDescription().isBlank()) {
            words.add(copy(row.getDescription(), CampusStyle.BODY, text), BorderLayout.CENTER);
        }
        card.add(words, BorderLayout.CENTER);
        final JPanel footer = CampusStyle.panel(surface, 0);
        final JLabel when = CampusStyle.label(row.getStartsAtDisplay() + "  /  " + row.getJoinedCount()
                + " of " + row.getCapacity() + " going", CampusStyle.SMALL, false);
        when.setForeground(text);
        footer.add(when, BorderLayout.CENTER);
        footer.add(CampusStyle.button(action, open, !feature), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    static JTextArea copy(String value, int size, Color color) {
        final JTextArea text = new JTextArea(value);
        text.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, size));
        text.setForeground(color);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        return text;
    }

    static JPanel section(String title, Component content) {
        final JPanel panel = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        panel.add(CampusStyle.label(title, CARD_SIZE, true), BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    static JPanel actions(JButton... buttons) {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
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
