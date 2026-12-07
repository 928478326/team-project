package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Edits recurring meetings while retaining the storage format understood by conflict checks. */
final class ClassTimesEditor extends JPanel {
    private static final int FIELD_WIDTH = 9;
    private final List<Meeting> meetings = new ArrayList<>();
    private final JPanel list = AgendaCards.column();
    private final JButton add = CampusStyle.button("Add class", this::addMeeting, false);
    private final JLabel empty = CampusStyle.label("No class times added yet.", CampusStyle.BODY, false);

    ClassTimesEditor() {
        super(new BorderLayout(0, CampusStyle.GAP));
        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(CampusStyle.label("Weekly classes", CampusStyle.PAD, true));
        heading.add(add, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        final JPanel content = CampusStyle.panel(CampusStyle.PAPER, 0);
        content.add(list, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        add(scroll);
        render();
    }

    private void addMeeting() {
        final Meeting meeting = new Meeting();
        meetings.add(meeting);
        render();
        meeting.course.requestFocusInWindow();
        SwingUtilities.invokeLater(() -> list.scrollRectToVisible(meeting.getBounds()));
    }

    private void render() {
        list.removeAll();
        if (meetings.isEmpty()) {
            final JPanel panel = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
            panel.add(empty);
            list.add(panel);
        }
        for (Meeting meeting : meetings) {
            list.add(meeting);
            list.add(Box.createVerticalStrut(CampusStyle.GAP));
        }
        list.revalidate();
        list.repaint();
    }

    String getText() {
        return meetings.stream().map(Meeting::text).collect(Collectors.joining("\n"));
    }

    void setText(String text) {
        meetings.clear();
        text.lines().filter(line -> !line.isBlank()).forEach(line -> {
            final Meeting meeting = new Meeting();
            meeting.read(line);
            meetings.add(meeting);
        });
        render();
        setEnabled(isEnabled());
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        add.setEnabled(enabled);
        meetings.forEach(meeting -> meeting.enableFields(enabled));
    }

    /** Input fields for one weekly meeting. */
    private final class Meeting extends JPanel {
        private final JTextField course = new JTextField(FIELD_WIDTH * 2);
        private final JComboBox<String> weekday = new JComboBox<>();
        private final JTextField start = new JTextField(FIELD_WIDTH);
        private final JTextField end = new JTextField(FIELD_WIDTH);
        private final JTextField first = new JTextField(FIELD_WIDTH);
        private final JTextField last = new JTextField(FIELD_WIDTH);
        private final JButton remove = CampusStyle.button("Remove", () -> {
            meetings.remove(this);
            render();
            add.requestFocusInWindow();
        }, false);

        private Meeting() {
            super(new GridBagLayout());
            setBackground(CampusStyle.WHITE);
            setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP, CampusStyle.GAP, CampusStyle.GAP,
                    CampusStyle.GAP));
            for (DayOfWeek day : DayOfWeek.values()) {
                weekday.addItem(day.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
            }
            final GridBagConstraints cell = new GridBagConstraints();
            cell.gridx = 0;
            cell.gridy = 0;
            cell.anchor = GridBagConstraints.WEST;
            cell.fill = GridBagConstraints.HORIZONTAL;
            cell.insets = new Insets(0, CampusStyle.GAP / 2, CampusStyle.GAP / 2, CampusStyle.GAP / 2);
            cell.weightx = 2;
            field(cell, "Course and section", course, "CSC207H1F LEC0101");
            cell.weightx = 1;
            field(cell, "Day", weekday, "Weekly meeting day");
            field(cell, "From", start, "HH:mm");
            field(cell, "Until", end, "HH:mm");
            cell.gridy = 1;
            cell.gridx = 0;
            field(cell, "First date", first, "YYYY-MM-DD");
            field(cell, "Last date", last, "YYYY-MM-DD");
            cell.gridx += 1;
            cell.weightx = 0;
            cell.fill = GridBagConstraints.NONE;
            cell.anchor = GridBagConstraints.SOUTHEAST;
            add(remove, cell);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
        }

        private void field(GridBagConstraints cell, String label, JComponent input, String hint) {
            final JPanel field = CampusStyle.panel(CampusStyle.WHITE, 0);
            field.setLayout(new BorderLayout(0, 2));
            final JLabel caption = CampusStyle.label(label, CampusStyle.SMALL, false);
            caption.setForeground(CampusStyle.MUTED);
            caption.setLabelFor(input);
            input.setToolTipText(hint);
            input.getAccessibleContext().setAccessibleName(label);
            if (input instanceof JTextField) {
                input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CampusStyle.LINE),
                        BorderFactory.createEmptyBorder(CampusStyle.GAP / 2, CampusStyle.GAP, CampusStyle.GAP / 2,
                                CampusStyle.GAP)));
            }
            field.add(caption, BorderLayout.NORTH);
            field.add(input);
            add(field, cell);
            cell.gridx++;
        }

        private void read(String line) {
            final String[] values = line.strip().split("\\s*\\|\\s*", -1);
            final JTextField[] fields = {course, null, start, end, first, last};
            for (int index = 0; index < Math.min(fields.length, values.length); index++) {
                if (fields[index] != null) {
                    fields[index].setText(values[index]);
                }
                else {
                    selectDay(values[index]);
                }
            }
        }

        private void selectDay(String name) {
            for (int index = 0; index < weekday.getItemCount(); index++) {
                if (weekday.getItemAt(index).equalsIgnoreCase(name)) {
                    weekday.setSelectedIndex(index);
                }
            }
        }

        private String text() {
            return String.join(" | ", course.getText().strip(), weekday.getSelectedItem().toString()
                    .toUpperCase(Locale.ROOT), start.getText().strip(), end.getText().strip(),
                    first.getText().strip(), last.getText().strip());
        }

        private void enableFields(boolean enabled) {
            for (Component control : List.of(course, weekday, start, end, first, last, remove)) {
                control.setEnabled(enabled);
            }
        }
    }
}
