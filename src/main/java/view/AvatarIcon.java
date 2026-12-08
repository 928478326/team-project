package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

import javax.swing.Icon;

/** Compact, local initial for a student, tinted by their name. */
final class AvatarIcon implements Icon {
    private static final int SIZE = 22;
    private static final float GLYPH = 0.44f;
    private static final Color[][] TINTS = {
        {new Color(0xDDEFE4), new Color(0x1D6B4D)},
        {new Color(0xFBEBC8), new Color(0x8A5A00)},
        {new Color(0xE1E9FB), new Color(0x2F4E9E)},
        {new Color(0xF9E1DA), new Color(0xA3402B)},
        {new Color(0xEADFF7), new Color(0x6A3FA0)},
        {new Color(0xD9F0F2), new Color(0x1C6C78)},
    };
    private final String initial;
    private final int size;
    private final Color fill;
    private final Color ink;

    AvatarIcon(String name) {
        this(name, SIZE);
    }

    AvatarIcon(String name, int size) {
        String shown = "?";
        if (name != null && !name.isBlank()) {
            final String trimmed = name.trim();
            shown = trimmed.substring(0, trimmed.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
        }
        initial = shown;
        this.size = size;
        final Color[] tint = TINTS[Math.floorMod(String.valueOf(name).hashCode(), TINTS.length)];
        fill = tint[0];
        ink = tint[1];
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        final Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        copy.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        copy.setColor(fill);
        copy.fillOval(x, y, size, size);
        copy.setColor(ink);
        copy.setFont(CampusStyle.display(size * GLYPH));
        final FontMetrics metrics = copy.getFontMetrics();
        copy.drawString(initial, x + (size - metrics.stringWidth(initial)) / 2f,
                y + (size - metrics.getHeight()) / 2f + metrics.getAscent());
        copy.dispose();
    }
}
