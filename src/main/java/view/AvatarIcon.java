package view;

import java.awt.Component;
import java.awt.Graphics;
import java.util.Locale;

import javax.swing.Icon;

/** Compact, local initial for the signed-in account. */
final class AvatarIcon implements Icon {
    private static final int SIZE = 22;
    private final String initial;

    AvatarIcon(String name) {
        initial = name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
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
        final Graphics copy = graphics.create();
        copy.setColor(CampusStyle.MINT);
        copy.fillOval(x, y, SIZE, SIZE);
        copy.setColor(CampusStyle.INK);
        final var metrics = copy.getFontMetrics();
        copy.drawString(initial, x + (SIZE - metrics.stringWidth(initial)) / 2,
                y + (SIZE - metrics.getHeight()) / 2 + metrics.getAscent());
        copy.dispose();
    }
}
