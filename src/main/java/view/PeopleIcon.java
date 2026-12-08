package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/** Two people, drawn for the button that opens an activity's guest list. */
final class PeopleIcon implements Icon {
    private static final int WIDTH = 20;
    private static final int HEIGHT = 16;
    private static final int HALF_TURN = 180;
    private static final int HEAD = 6;
    private static final int SHOULDERS = 10;
    /** Where each person starts: the one behind first, so the one in front is painted over it. */
    private static final int[] HEAD_X = {10, 3};
    private static final int[] HEAD_Y = {1, 3};
    private static final int[] SHOULDERS_X = {8, 1};
    private static final int[] SHOULDERS_Y = {8, 11};
    private static final Color[] COLORS = {CampusStyle.MUTED, CampusStyle.INK};

    @Override
    public int getIconWidth() {
        return WIDTH;
    }

    @Override
    public int getIconHeight() {
        return HEIGHT;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        final Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (int index = 0; index < COLORS.length; index++) {
            copy.setColor(COLORS[index]);
            copy.fillOval(x + HEAD_X[index], y + HEAD_Y[index], HEAD, HEAD);
            copy.fillArc(x + SHOULDERS_X[index], y + SHOULDERS_Y[index], SHOULDERS, SHOULDERS, 0, HALF_TURN);
        }
        copy.dispose();
    }
}
