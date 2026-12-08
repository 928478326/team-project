package view;

import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** A single composer surface enclosing the message field and its send action. */
final class ChatComposer extends JPanel {
    private static final int ARC = 32;
    private static final int MARGIN = 6;
    private final JTextField input = new JTextField() {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                graphics.setColor(CampusStyle.FAINT);
                final var metrics = graphics.getFontMetrics();
                graphics.drawString("Write a message...", 0, (getHeight() - metrics.getHeight()) / 2
                        + metrics.getAscent());
            }
        }
    };

    ChatComposer(JButton send) {
        super(new BorderLayout(CampusStyle.GAP, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(MARGIN, CampusStyle.PAD, MARGIN, MARGIN));
        input.setOpaque(false);
        input.setBorder(BorderFactory.createEmptyBorder());
        input.setFont(CampusStyle.text(CampusStyle.BODY));
        input.getAccessibleContext().setAccessibleName("Write a message");
        input.addActionListener(event -> send.doClick(0));
        add(input);
        add(send, BorderLayout.EAST);
    }

    JTextField field() {
        return input;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(CampusStyle.PAPER);
        pen.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        pen.setColor(CampusStyle.LINE);
        pen.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        pen.dispose();
        super.paintComponent(graphics);
    }
}
