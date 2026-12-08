package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.Icon;

/** Line icons drawn on a 24 unit grid in the color of the component that shows them. */
final class CampusIcon implements Icon {
    private static final float GRID = 24f;
    private static final float WEIGHT = 1.9f;
    private final Path2D outline;
    private final int size;
    private final Color color;

    CampusIcon(Shape shape, int size) {
        this(shape, size, null);
    }

    CampusIcon(Shape shape, int size, Color color) {
        this.outline = shape.outline;
        this.size = size;
        this.color = color;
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
    public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Color ink = color;
        if (ink == null) {
            ink = owner.getForeground();
            if (!owner.isEnabled()) {
                ink = CampusStyle.FAINT;
            }
        }
        pen.setColor(ink);
        pen.translate(x, y);
        pen.scale(size / GRID, size / GRID);
        pen.setStroke(new BasicStroke(WEIGHT, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pen.draw(outline);
        pen.dispose();
    }

    /** Available drawings; each path uses M, L, C, Q and Z plus O circle, R rounded box and A arc. */
    enum Shape {
        HOME("M4 10.5 L12 3.8 L20 10.5 V19 Q20 20.5 18.5 20.5 H5.5 Q4 20.5 4 19 Z M9.5 20.5 V14.5 H14.5 V20.5"),
        COMPASS("O 12 12 9 M15.8 8.2 L13.6 13.6 L8.2 15.8 L10.4 10.4 Z"),
        USERS("O 9 8 3.6 M2.5 20 C2.5 16.4 5.4 14.2 9 14.2 C12.6 14.2 15.5 16.4 15.5 20 "
                + "A 15.2 8 3.6 -72 144 M18.2 14.6 C20.3 15.4 21.5 17.4 21.5 20"),
        CALENDAR("R 3.5 5 17 15.5 3.5 M3.5 10.2 H20.5 M8 3 V7 M16 3 V7"),
        CHAT("M7.5 4.5 H16.5 Q20.5 4.5 20.5 8.5 V12.5 Q20.5 16.5 16.5 16.5 H12.5 L8 20.3 V16.5 H7.5 "
                + "Q3.5 16.5 3.5 12.5 V8.5 Q3.5 4.5 7.5 4.5 Z"),
        PLUS("M12 5 V19 M5 12 H19"),
        ARROW_LEFT("M19 12 H5 M11 6 L5 12 L11 18"),
        ARROW_RIGHT("M5 12 H19 M13 6 L19 12 L13 18"),
        CHEVRON_LEFT("M14.5 6 L8.5 12 L14.5 18"),
        CHEVRON_RIGHT("M9.5 6 L15.5 12 L9.5 18"),
        LOGOUT("M9.5 20.5 H6 Q3.5 20.5 3.5 18 V6 Q3.5 3.5 6 3.5 H9.5 M16 16.5 L20.5 12 L16 7.5 M20.5 12 H9.5"),
        CLOCK("O 12 12 9 M12 7 V12 L15.4 14"),
        PIN("M12 21 C8 17.4 5 14 5 10 C5 6.1 8.1 3 12 3 C15.9 3 19 6.1 19 10 C19 14 16 17.4 12 21 Z O 12 10 2.6"),
        USER("O 12 8 4 M4 20.5 C4 16.6 7.6 14.2 12 14.2 C16.4 14.2 20 16.6 20 20.5"),
        DOWNLOAD("M12 4 V15 M7 10.5 L12 15.5 L17 10.5 M4.5 19.8 H19.5"),
        SEARCH("O 11 11 6.6 M16 16 L20.5 20.5"),
        CHECK("M5 12.6 L10 17.6 L19.5 7"),
        CLOSE("M6.5 6.5 L17.5 17.5 M17.5 6.5 L6.5 17.5"),
        HEART("M12 20 C5.2 15.2 3.5 11.6 3.5 8.8 C3.5 6 5.6 4 8.2 4 C9.8 4 11.2 4.8 12 6 C12.8 4.8 14.2 4 "
                + "15.8 4 C18.4 4 20.5 6 20.5 8.8 C20.5 11.6 18.8 15.2 12 20 Z"),
        STAR("M12 3.5 L14.6 9 L20.6 9.8 L16.2 14 L17.3 20 L12 17.1 L6.7 20 L7.8 14 L3.4 9.8 L9.4 9 Z"),
        REFRESH("A 12 12 8 35 290 M19.6 3.6 V8.4 H14.8"),
        BOOK("M3.5 5.5 Q8 4 12 6.5 Q16 4 20.5 5.5 V18.5 Q16 17 12 19.5 Q8 17 3.5 18.5 Z M12 6.5 V19.5"),
        EDIT("M4 20 L4.9 16.1 L16.2 4.8 L19.2 7.8 L7.9 19.1 Z M14 7 L17 10"),
        SEND("M20.5 3.5 L10.5 13.5 M20.5 3.5 L14.2 20.5 L10.5 13.5 L3.5 9.8 Z"),
        LOCK("R 5 11 14 9.5 2.6 M8 11 V8 C8 5.6 9.8 4 12 4 C14.2 4 16 5.6 16 8 V11"),
        SPARK("M12 3.5 L13.9 10.1 L20.5 12 L13.9 13.9 L12 20.5 L10.1 13.9 L3.5 12 L10.1 10.1 Z"),
        GRID("R 4 4 6.5 6.5 2 R 13.5 4 6.5 6.5 2 R 4 13.5 6.5 6.5 2 R 13.5 13.5 6.5 6.5 2"),
        FLAG("M5.5 21 V4 M5.5 4.5 H17.5 L15 8.5 L17.5 12.5 H5.5"),
        BELL("M4.8 17.5 H19.2 L17.5 15.3 V11 C17.5 7.6 15.2 5.2 12 5.2 C8.8 5.2 6.5 7.6 6.5 11 V15.3 Z "
                + "M10 20.3 Q12 21.7 14 20.3 M12 5.2 V3.5"),
        SHIELD("M12 3.2 L19.5 6 V11.5 C19.5 16 16.4 19.4 12 20.8 C7.6 19.4 4.5 16 4.5 11.5 V6 Z");

        private final Path2D outline;

        Shape(String drawing) {
            outline = parse(drawing);
        }

        private static Path2D parse(String drawing) {
            final Path2D path = new Path2D.Float();
            final Matcher tokens = Pattern.compile("[A-Za-z]|-?[0-9.]+").matcher(drawing);
            while (tokens.find()) {
                apply(path, tokens.group().charAt(0), tokens);
            }
            return path;
        }

        /**
         * Reads the next number of the drawing; arguments are consumed left to right.
         * @param tokens position in the drawing
         * @return the number
         */
        private static float next(Matcher tokens) {
            tokens.find();
            return Float.parseFloat(tokens.group());
        }

        private static void apply(Path2D path, char command, Matcher tokens) {
            switch (command) {
                case 'M':
                    path.moveTo(next(tokens), next(tokens));
                    break;
                case 'L':
                    path.lineTo(next(tokens), next(tokens));
                    break;
                case 'H':
                    path.lineTo(next(tokens), path.getCurrentPoint().getY());
                    break;
                case 'V':
                    path.lineTo(path.getCurrentPoint().getX(), next(tokens));
                    break;
                case 'Q':
                    path.quadTo(next(tokens), next(tokens), next(tokens), next(tokens));
                    break;
                case 'C':
                    path.curveTo(next(tokens), next(tokens), next(tokens), next(tokens), next(tokens),
                            next(tokens));
                    break;
                case 'O':
                    circle(path, next(tokens), next(tokens), next(tokens));
                    break;
                case 'R':
                    box(path, new Rectangle2D.Float(next(tokens), next(tokens), next(tokens), next(tokens)),
                            next(tokens));
                    break;
                case 'A':
                    arc(path, next(tokens), next(tokens), next(tokens), tokens);
                    break;
                default:
                    path.closePath();
                    break;
            }
        }

        private static void circle(Path2D path, float centerX, float centerY, float radius) {
            path.append(new Ellipse2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2), false);
        }

        private static void box(Path2D path, Rectangle2D.Float bounds, float radius) {
            path.append(new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height, radius * 2,
                    radius * 2), false);
        }

        private static void arc(Path2D path, float centerX, float centerY, float radius, Matcher tokens) {
            path.append(new Arc2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2, next(tokens),
                    next(tokens), Arc2D.OPEN), false);
        }
    }
}
