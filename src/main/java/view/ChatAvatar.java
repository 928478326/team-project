package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

import javax.swing.Icon;

/** Initial avatar with a consistent colour for each conversation. */
final class ChatAvatar implements Icon {
    private static final int SIZE = 42;
    private static final float GLYPH = 18f;
    private static final Color[][] TINTS = {
        {new Color(0xDDEFE4), new Color(0x1D6B4D)},
        {new Color(0xFBEBC8), new Color(0x8A5A00)},
        {new Color(0xE1E9FB), new Color(0x2F4E9E)},
        {new Color(0xF9E1DA), new Color(0xA3402B)},
        {new Color(0xEADFF7), new Color(0x6A3FA0)},
    };
    private final String initial;
    private final Color fill;
    private final Color ink;

    ChatAvatar(String id, String name) {
        final String clean = name.strip();
        String letter = "";
        if (!clean.isEmpty()) {
            letter = clean.substring(0, clean.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
        }
        initial = letter;
        final Color[] tint = TINTS[Math.floorMod(id.hashCode(), TINTS.length)];
        fill = tint[0];
        ink = tint[1];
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
        pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        pen.setColor(fill);
        pen.fillOval(x, y, SIZE, SIZE);
        pen.setColor(ink);
        pen.setFont(CampusStyle.display(GLYPH));
        final var metrics = pen.getFontMetrics();
        pen.drawString(initial, x + (SIZE - metrics.stringWidth(initial)) / 2,
                y + (SIZE - metrics.getHeight()) / 2 + metrics.getAscent());
        pen.dispose();
    }
}
