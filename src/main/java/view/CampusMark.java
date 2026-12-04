package view;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/** Four seats around a study table, used in the application wordmark. */
final class CampusMark implements Icon {
    private static final int SIDE = 30;
    private static final int INSET = 7;
    private static final int SEAT = 6;
    private static final int STEP = 9;

    @Override
    public int getIconWidth() {
        return SIDE;
    }

    @Override
    public int getIconHeight() {
        return SIDE;
    }

    @Override
    public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(CampusStyle.FOREST);
        pen.fillRoundRect(x, y, SIDE, SIDE, STEP, STEP);
        pen.setColor(CampusStyle.MINT);
        pen.fillRoundRect(x + INSET, y + INSET, SEAT, SEAT, 2, 2);
        pen.fillRoundRect(x + INSET + STEP, y + INSET, SEAT, SEAT, 2, 2);
        pen.fillRoundRect(x + INSET, y + INSET + STEP, SEAT, SEAT, 2, 2);
        pen.setColor(CampusStyle.GOLD);
        pen.fillRoundRect(x + INSET + STEP, y + INSET + STEP, SEAT, SEAT, 2, 2);
        pen.dispose();
    }
}
