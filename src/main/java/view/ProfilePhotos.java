package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Imports a bounded JPEG or PNG and strips its metadata before storage. */
final class ProfilePhotos {
    private static final int MAX_DIMENSION = 16000;
    private static final int MAX_EDGE = 640;
    private static final int MAX_BYTES = 12 * 1024 * 1024;

    private ProfilePhotos() {
    }

    static List<String> choose(Component parent, int remaining) throws IOException {
        final JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("JPEG or PNG", "jpg", "jpeg", "png"));
        final List<String> imported = new ArrayList<>();
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            final File[] files = chooser.getSelectedFiles();
            if (files.length > remaining) {
                throw new IOException("Choose up to five photos in total.");
            }
            for (File file : files) {
                imported.add(importFile(file));
            }
        }
        return imported;
    }

    static String importFile(File source) throws IOException {
        if (source.length() > MAX_BYTES) {
            throw new IOException("Choose a JPEG or PNG under 12 MB.");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(source)) {
            if (input == null) {
                throw new IOException("Cannot open this photo.");
            }
            final Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("Choose a valid JPEG or PNG image.");
            }
            final ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                return encode(reader);
            }
            finally {
                reader.dispose();
            }
        }
    }

    private static String encode(ImageReader reader) throws IOException {
        final int width = reader.getWidth(0);
        final int height = reader.getHeight(0);
        final String format = reader.getFormatName();
        if (!("JPEG".equalsIgnoreCase(format) || "PNG".equalsIgnoreCase(format))
                || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IOException("Choose a JPEG or PNG up to 16000 pixels per side.");
        }
        final var params = reader.getDefaultReadParam();
        final int sample = Math.max(1, Math.max(width, height) / MAX_EDGE);
        params.setSourceSubsampling(sample, sample, 0, 0);
        final BufferedImage decoded = reader.read(0, params);
        final Dimension size = fit(width, height, MAX_EDGE);
        final BufferedImage copy = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
        final Graphics2D graphics = copy.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(decoded, 0, 0, size.width, size.height, null);
        graphics.dispose();
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(copy, "jpg", output);
        return Base64.getEncoder().encodeToString(output.toByteArray());
    }

    static ImageIcon icon(String encoded, int edge) {
        final ImageIcon original = new ImageIcon(Base64.getDecoder().decode(encoded));
        final Dimension size = fit(original.getIconWidth(), original.getIconHeight(), edge);
        return new ImageIcon(original.getImage().getScaledInstance(size.width, size.height, Image.SCALE_SMOOTH));
    }

    private static Dimension fit(int width, int height, int edge) {
        final double scale = Math.min(1.0, (double) edge / Math.max(width, height));
        return new Dimension(Math.max(1, (int) (width * scale)), Math.max(1, (int) (height * scale)));
    }
}
