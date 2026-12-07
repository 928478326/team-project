package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

import javax.swing.Icon;

/** Initial avatar with a consistent colour for each conversation. */
final class ChatAvatar implements Icon {
    private static final int SIZE = 42;
    private static final Color[] COLORS = {CampusStyle.FOREST, new Color(0x92543F), new Color(0x4C607D),
        new Color(0x725D79), new Color(0x647147)};
    private final String initial;
    private final Color color;

    ChatAvatar(String id, String name) {
        final String clean = name.strip();
        String letter = "";
        if (!clean.isEmpty()) {
            letter = clean.substring(0, clean.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
        }
        initial = letter;
        color = COLORS[Math.floorMod(id.hashCode(), COLORS.length)];
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(color);
        pen.fillOval(x, y, SIZE, SIZE);
        pen.setColor(Color.WHITE);
        pen.setFont(new Font(Font.SERIF, Font.BOLD, CampusStyle.PAD));
        final var metrics = pen.getFontMetrics();
        pen.drawString(initial, x + (SIZE - metrics.stringWidth(initial)) / 2,
                y + (SIZE - metrics.getHeight()) / 2 + metrics.getAscent());
        pen.dispose();
    }
}
