package view;

import java.awt.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

import interface_adapter.social.SocialController;

/** Confirms disclosure before sending a timetable, then presents editable free time blocks. */
final class TimetableImport {
    private TimetableImport() {
    }

    static void select(JButton button, SocialController controller, Consumer<String> apply) {
        final JFileChooser chooser = new JFileChooser();
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("UofT timetable", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(button) == JFileChooser.APPROVE_OPTION && confirmed(button)) {
            final var path = chooser.getSelectedFile().toPath();
            button.setEnabled(false);
            new ImportWorker(button, controller, path, apply).execute();
        }
    }

    private static boolean confirmed(Component parent) {
        return JOptionPane.showConfirmDialog(parent, "Send this timetable to Google Gemini? The file may contain "
                + "your name and class details. Review the proposed Toronto-time slots before saving.",
                "Import free time", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    /** Reads the chosen file off the event thread and presents its editable draft. */
    private static final class ImportWorker extends SwingWorker<String, Void> {
        private static final int MAX_BYTES = 8 * 1024 * 1024;
        private final JButton button;
        private final SocialController controller;
        private final Path path;
        private final Consumer<String> apply;

        private ImportWorker(JButton button, SocialController controller, Path path,
                Consumer<String> apply) {
            this.button = button;
            this.controller = controller;
            this.path = path;
            this.apply = apply;
        }

        @Override
        protected String doInBackground() throws Exception {
            if (Files.size(path) > MAX_BYTES) {
                throw new IllegalArgumentException("Choose a timetable up to 8 MB.");
            }
            final String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
            String type = "image/jpeg";
            if (name.endsWith(".pdf")) {
                type = "application/pdf";
            }
            else if (name.endsWith(".png")) {
                type = "image/png";
            }
            return controller.importTimes(type, Files.readAllBytes(path));
        }

        @Override
        protected void done() {
            button.setEnabled(true);
            if (button.isShowing()) {
                try {
                    apply.accept(get());
                }
                catch (ExecutionException ex) {
                    JOptionPane.showMessageDialog(button, ex.getCause().getMessage());
                }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
}
