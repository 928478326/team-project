package view;

import java.awt.Component;
import java.io.File;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Optional;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Selects and confirms the destination for a monthly calendar export. */
final class CalendarExportDialog {
    private CalendarExportDialog() {
    }

    static Optional<String> choose(Component parent, YearMonth month, String monthLabel) {
        final JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export " + monthLabel + " to calendar file");
        chooser.setFileFilter(new FileNameExtensionFilter("iCalendar file (*.ics)", "ics"));
        chooser.setSelectedFile(new File(String.format("campusbuddy-%d-%02d.ics", month.getYear(),
                month.getMonthValue())));
        Optional<String> path = Optional.empty();
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase(Locale.ROOT).endsWith(".ics")) {
                target = new File(target.getParentFile(), target.getName() + ".ics");
            }
            final boolean confirmed = !target.exists() || JOptionPane.showConfirmDialog(parent,
                    target.getName() + " already exists. Replace it?", "Replace file",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
            if (confirmed) {
                path = Optional.of(target.getAbsolutePath());
            }
        }
        return path;
    }
}
