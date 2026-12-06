package view;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** Bundled category editorial photography. Each tile uses the same crop rules at any window width. */
final class ActivityCover extends JComponent {
    private static final List<String> CATEGORIES = List.of("study", "gaming", "food", "sports", "chill");
    private static final int COLUMNS = 2;
    private static final int ROWS = 3;
    private static final BufferedImage SHEET = load();
    private final int index;

    ActivityCover(String category, int height) {
        final int cell = CATEGORIES.indexOf(category);
        if (cell < 0) {
            index = CATEGORIES.size();
        }
        else {
            index = cell;
        }
        setPreferredSize(new Dimension(1, height));
    }

    private static BufferedImage load() {
        BufferedImage image = null;
        try (InputStream stream = ActivityCover.class.getResourceAsStream("/activities/covers.jpg")) {
            if (stream != null) {
                image = ImageIO.read(stream);
            }
        }
        catch (IOException ex) {
            image = null;
        }
        return image;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        final int width = getWidth();
        final int height = getHeight();
        if (SHEET == null || width == 0 || height == 0) {
            graphics.setColor(CampusStyle.MINT);
            graphics.fillRect(0, 0, width, height);
        }
        else {
            final int cellWidth = SHEET.getWidth() / COLUMNS;
            final int cellHeight = SHEET.getHeight() / ROWS;
            final double scale = Math.max((double) width / cellWidth, (double) height / cellHeight);
            final int cropWidth = Math.max(1, (int) Math.round(width / scale));
            final int cropHeight = Math.max(1, (int) Math.round(height / scale));
            final int left = index % COLUMNS * cellWidth + (cellWidth - cropWidth) / 2;
            final int top = index / COLUMNS * cellHeight + (cellHeight - cropHeight) / 2;
            final Graphics2D pen = (Graphics2D) graphics.create();
            pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            pen.drawImage(SHEET, 0, 0, width, height, left, top, left + cropWidth, top + cropHeight, null);
            pen.dispose();
        }
    }
}
