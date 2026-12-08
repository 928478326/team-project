package view;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.Optional;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** {@link EventActionDialogs} shown with {@link JOptionPane}. */
final class SwingEventActionDialogs implements EventActionDialogs {
    private static final int TEXT_COLUMNS = 28;
    private static final int DESCRIPTION_ROWS = 4;

    @Override
    public boolean confirm(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    @Override
    public Optional<EventEditFields> edit(Component parent, EventEditFields fields, String problem) {
        final JTextField title = new JTextField(fields.getTitle(), TEXT_COLUMNS);
        final JTextArea description = new JTextArea(fields.getDescription(), DESCRIPTION_ROWS, TEXT_COLUMNS);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        final JTextField capacity = new JTextField(fields.getCapacity(), TEXT_COLUMNS);
        final JTextField startsAt = new JTextField(fields.getStartsAt(), TEXT_COLUMNS);
        final JTextField endsAt = new JTextField(fields.getEndsAt(), TEXT_COLUMNS);
        final JPanel form = new JPanel(new GridLayout(0, 1));
        if (!problem.isEmpty()) {
            final JLabel error = new JLabel(problem);
            error.setForeground(CampusStyle.ERROR);
            form.add(error);
        }
        form.add(new JLabel("Title"));
        form.add(title);
        form.add(new JLabel("Description"));
        form.add(new JScrollPane(description));
        form.add(new JLabel("Capacity, including you (2-100)"));
        form.add(capacity);
        form.add(new JLabel("Starts at (yyyy-MM-dd HH:mm, Toronto)"));
        form.add(startsAt);
        form.add(new JLabel("Ends at (yyyy-MM-dd HH:mm, Toronto)"));
        form.add(endsAt);
        Optional<EventEditFields> entered = Optional.empty();
        if (JOptionPane.showConfirmDialog(parent, form, "Edit activity", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            entered = Optional.of(new EventEditFields(title.getText(), description.getText(), capacity.getText(),
                    startsAt.getText(), endsAt.getText()));
        }
        return entered;
    }
}
