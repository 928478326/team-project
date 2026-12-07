package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicButtonUI;

/** Flat desktop actions with rounded surfaces and a visible keyboard focus ring. */
final class CampusButtonStyle extends BasicButtonUI {
    private static final int RADIUS = 12;
    private static final int FOCUS_TRIM = 5;
    private static final int SIDE = 13;
    private static final int VERTICAL = 7;

    static void install(JButton button) {
        button.setUI(new CampusButtonStyle());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(VERTICAL, SIDE, VERTICAL, SIDE));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize(JComponent component) {
        final Dimension size = super.getPreferredSize(component);
        if (size != null) {
            size.width += CampusStyle.GAP / 2;
        }
        return size;
    }

    @Override
    public void paint(Graphics graphics, JComponent component) {
        final JButton button = (JButton) component;
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        final boolean primary = CampusStyle.FOREST.equals(button.getBackground());
        Color fill = button.getBackground();
        Color edge = CampusStyle.LINE;
        if (primary) {
            edge = fill;
        }
        if (button.isEnabled() && (button.getModel().isRollover() || button.getModel().isPressed())) {
            fill = CampusStyle.MINT;
            if (primary) {
                fill = CampusStyle.INK;
            }
        }
        g.setColor(fill);
        g.fillRoundRect(0, 0, button.getWidth(), button.getHeight(), RADIUS, RADIUS);
        if (button.hasFocus()) {
            edge = CampusStyle.FOREST;
        }
        g.setColor(edge);
        g.drawRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, RADIUS, RADIUS);
        if (button.hasFocus()) {
            g.setColor(button.getForeground());
            g.drawRoundRect(2, 2, button.getWidth() - FOCUS_TRIM, button.getHeight() - FOCUS_TRIM, RADIUS, RADIUS);
        }
        g.dispose();
        super.paint(graphics, component);
    }
}
