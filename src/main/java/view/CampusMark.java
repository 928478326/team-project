package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/** Four seats around a study table, used in the application wordmark. */
final class CampusMark implements Icon {
    private static final int SIDE = 30;
    private static final float UNIT = 30f;
    private static final float INSET = 7.5f;
    private static final float SEAT = 6.2f;
    private static final float STEP = 8.8f;
    private static final float CORNER = 2.6f;
    private static final Color LIGHT = new Color(0x34A074);
    private static final Color DARK = new Color(0x1D6B4D);
    private final int side;

    CampusMark() {
        this(SIDE);
    }

    CampusMark(int side) {
        this.side = side;
    }

    @Override
    public int getIconWidth() {
        return side;
    }

    @Override
    public int getIconHeight() {
        return side;
    }

    @Override
    public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.translate(x, y);
        pen.scale(side / UNIT, side / UNIT);
        pen.setPaint(new GradientPaint(0, 0, LIGHT, UNIT, UNIT, DARK));
        pen.fill(new RoundRectangle2D.Float(0, 0, UNIT, UNIT, STEP + 2, STEP + 2));
        pen.setColor(Color.WHITE);
        seat(pen, INSET, INSET);
        seat(pen, INSET + STEP, INSET);
        seat(pen, INSET, INSET + STEP);
        pen.setColor(CampusStyle.GOLD);
        seat(pen, INSET + STEP, INSET + STEP);
        pen.dispose();
    }

    private static void seat(Graphics2D pen, float left, float top) {
        pen.fill(new RoundRectangle2D.Float(left, top, SEAT, SEAT, CORNER * 2, CORNER * 2));
    }
}
