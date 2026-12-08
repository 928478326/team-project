package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

/** A short status or category in a fully rounded pill. */
final class Tag extends JLabel {
    private static final float SIZE = 12f;
    private static final int SIDE = 10;
    private static final int RISE = 3;
    private static final Color QUIET = new Color(0xECEFEA);

    Tag(String text, Color fill, Color ink) {
        super(text);
        putClientProperty("html.disable", true);
        setFont(CampusStyle.medium(SIZE));
        setBorder(BorderFactory.createEmptyBorder(RISE, SIDE, RISE, SIDE));
        tint(fill, ink);
    }

    /**
     * A green pill for positive or available states.
     * @param text words to show
     * @return the pill
     */
    static Tag fresh(String text) {
        return new Tag(text, CampusStyle.MINT, CampusStyle.FOREST);
    }

    /**
     * A grey pill for neutral or closed states.
     * @param text words to show
     * @return the pill
     */
    static Tag quiet(String text) {
        return new Tag(text, QUIET, CampusStyle.MUTED);
    }

    void tint(Color fill, Color ink) {
        setBackground(fill);
        setForeground(ink);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(getBackground());
        pen.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        pen.dispose();
        super.paintComponent(graphics);
    }
}
