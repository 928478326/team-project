package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import interface_adapter.social.ChatLine;

/** Directional, wrapping message bubbles with send times and date separators. */
final class ChatTranscript extends JScrollPane {
    private static final int PADDING = 8;
    private static final int STAMP_INSET = 4;
    private static final ZoneId ZONE = ZoneId.of("America/Toronto");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private final JPanel stack = AgendaCards.column();
    private final JPanel canvas = new JPanel(new BorderLayout());
    private int size = -1;
    private String active = "";

    ChatTranscript() {
        stack.setOpaque(false);
        canvas.setBackground(CampusStyle.WHITE);
        canvas.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP, 2, CampusStyle.GAP, 2));
        canvas.add(stack, BorderLayout.NORTH);
        setViewportView(canvas);
        getViewport().setBackground(CampusStyle.WHITE);
        setBorder(BorderFactory.createEmptyBorder());
        setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
    }

    void display(String peer, String name, List<ChatLine> lines) {
        final boolean switched = !active.equals(peer);
        if (switched || size != lines.size()) {
            final var bar = getVerticalScrollBar();
            final boolean follow = switched || bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - PADDING;
            active = peer;
            size = lines.size();
            rebuild(name, lines);
            if (follow) {
                SwingUtilities.invokeLater(() -> bar.setValue(bar.getMaximum()));
            }
        }
    }

    private void rebuild(String name, List<ChatLine> lines) {
        stack.removeAll();
        LocalDate previous = null;
        for (ChatLine line : lines) {
            final var sent = line.getTime().atZone(ZONE);
            if (!sent.toLocalDate().equals(previous)) {
                previous = sent.toLocalDate();
                note(previous.format(DAY));
            }
            stack.add(message(name, line, sent.format(TIME)));
        }
        if (lines.isEmpty()) {
            stack.add(Box.createVerticalStrut(CampusStyle.LARGE));
            if (active.isEmpty()) {
                note("Conversations appear here when you both like each other.");
            }
            else {
                final JLabel avatar = new JLabel(new ChatAvatar(active, name));
                avatar.setAlignmentX(CENTER_ALIGNMENT);
                stack.add(avatar);
                stack.add(Box.createVerticalStrut(CampusStyle.GAP));
                final JLabel contact = CampusStyle.label(name, CampusStyle.TITLE, true);
                contact.setAlignmentX(CENTER_ALIGNMENT);
                stack.add(contact);
                note("Send your first message to " + name + ".");
            }
        }
        canvas.revalidate();
        canvas.repaint();
    }

    private void note(String text) {
        final JLabel date = CampusStyle.caption(text);
        date.setAlignmentX(CENTER_ALIGNMENT);
        date.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP, 0, CampusStyle.GAP, 0));
        stack.add(date);
    }

    private JPanel message(String name, ChatLine line, String time) {
        int align = FlowLayout.LEFT;
        int timeAlign = SwingConstants.LEADING;
        String sender = name;
        if (line.isOutgoing()) {
            align = FlowLayout.RIGHT;
            timeAlign = SwingConstants.TRAILING;
            sender = "You";
        }
        final Bubble bubble = new Bubble(line);
        bubble.getAccessibleContext().setAccessibleName(sender + ": " + line.getText());
        final JPanel group = new JPanel(new BorderLayout());
        group.setOpaque(false);
        group.add(bubble);
        final JLabel stamp = CampusStyle.label(time, CampusStyle.SMALL - 1, false);
        stamp.setHorizontalAlignment(timeAlign);
        stamp.setForeground(CampusStyle.FAINT);
        stamp.setBorder(BorderFactory.createEmptyBorder(2, STAMP_INSET, 0, STAMP_INSET));
        group.add(stamp, BorderLayout.SOUTH);
        final JPanel row = new JPanel(new FlowLayout(align, CampusStyle.GAP, 4));
        row.setOpaque(false);
        row.add(group);
        return row;
    }

    /** A selectable text body with a width bounded by the conversation pane. */
    private final class Bubble extends JTextArea {
        private static final int INSET = 12;
        private static final int ROUND = 22;
        private static final int MAX_WIDTH = 480;
        private final Color fill;

        Bubble(ChatLine line) {
            super(line.getText());
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setOpaque(false);
            setFont(CampusStyle.text(CampusStyle.BODY));
            setBorder(BorderFactory.createEmptyBorder(PADDING, INSET, PADDING, INSET));
            if (line.isOutgoing()) {
                fill = CampusStyle.FOREST;
                setForeground(Color.WHITE);
            }
            else {
                fill = CampusStyle.MINT;
                setForeground(CampusStyle.INK);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            final int available = Math.max(100, getViewport().getWidth() * 3 / 4);
            final int natural = getFontMetrics(getFont()).stringWidth(getText()) + 2 * INSET + 2;
            final int width = Math.min(Math.min(MAX_WIDTH, available), natural);
            final var textView = getUI().getRootView(this);
            textView.setSize(width - 2 * INSET, Short.MAX_VALUE);
            final int height = (int) Math.ceil(textView.getPreferredSpan(javax.swing.text.View.Y_AXIS));
            return new Dimension(width, height + getInsets().top + getInsets().bottom);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D pen = (Graphics2D) graphics.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(fill);
            pen.fillRoundRect(0, 0, getWidth(), getHeight(), ROUND, ROUND);
            pen.dispose();
            super.paintComponent(graphics);
        }
    }
}
