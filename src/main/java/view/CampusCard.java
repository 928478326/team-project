package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** A rounded surface with a hairline edge and a soft shadow underneath. */
final class CampusCard extends JPanel {
    /** Space below the surface reserved for the shadow. */
    static final int SHADOW = 3;
    private static final int LIGHT = 600;
    private static final Color FAR_SHADE = new Color(20, 38, 31, 5);
    private static final Color NEAR_SHADE = new Color(20, 38, 31, 8);
    private static final float HALF = 0.5f;
    private int arc = CampusStyle.ARC;
    private Color edge;
    private Color blend;

    CampusCard(Color surface) {
        setOpaque(false);
        setBackground(surface);
        setPadding(CampusStyle.PAD);
    }

    /**
     * Sets the inner margin between the surface edge and the content.
     * @param padding margin in pixels
     */
    void setPadding(int padding) {
        setPadding(padding, padding);
    }

    void setPadding(int vertical, int horizontal) {
        setBorder(BorderFactory.createEmptyBorder(vertical + 1, horizontal + 1, vertical + 1 + SHADOW,
                horizontal + 1));
    }

    void setArc(int radius) {
        arc = radius;
        repaint();
    }

    /**
     * Overrides the hairline color; null restores the automatic edge.
     * @param color edge color
     */
    void setEdge(Color color) {
        edge = color;
        repaint();
    }

    /**
     * Fades the surface diagonally into a second color.
     * @param color color reached at the bottom right corner
     */
    void setBlend(Color color) {
        blend = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        paintSurface(pen, getBackground(), edge, getWidth(), getHeight(), arc);
        if (blend != null) {
            pen.setPaint(new java.awt.GradientPaint(0, 0, getBackground(), getWidth(), getHeight(), blend));
            pen.fillRoundRect(0, 0, getWidth(), getHeight() - SHADOW, arc, arc);
        }
        pen.dispose();
    }

    /**
     * Paints the shared card surface into any component.
     * @param pen antialiased graphics
     * @param surface fill color
     * @param outline edge color or null for the automatic edge
     * @param width component width
     * @param height component height including the shadow strip
     * @param radius corner diameter
     */
    static void paintSurface(Graphics2D pen, Color surface, Color outline, int width, int height, int radius) {
        final int body = height - SHADOW;
        final boolean light = surface.getRed() + surface.getGreen() + surface.getBlue() > LIGHT;
        pen.setColor(FAR_SHADE);
        pen.fillRoundRect(0, SHADOW, width, body, radius, radius);
        pen.setColor(NEAR_SHADE);
        pen.fillRoundRect(1, 1, width - 2, body, radius, radius);
        pen.setColor(surface);
        pen.fillRoundRect(0, 0, width, body, radius, radius);
        Color line = outline;
        if (line == null && light) {
            line = CampusStyle.LINE;
        }
        if (line != null) {
            pen.setColor(line);
            pen.draw(new java.awt.geom.RoundRectangle2D.Float(HALF, HALF, width - 1f, body - 1f, radius, radius));
        }
    }
}
