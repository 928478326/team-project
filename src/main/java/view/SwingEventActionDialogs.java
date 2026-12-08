package view;

import java.awt.Component;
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
    private static final int FIELD_GAP = 6;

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
        final JPanel form = new JPanel(new Stack(FIELD_GAP));
        if (!problem.isEmpty()) {
            final JLabel error = CampusStyle.caption(problem);
            error.setForeground(CampusStyle.ERROR);
            form.add(error);
        }
        form.add(CampusStyle.caption("Title"));
        form.add(title);
        form.add(CampusStyle.caption("Description"));
        form.add(new JScrollPane(description));
        form.add(CampusStyle.caption("Capacity, including you (2-100)"));
        form.add(capacity);
        form.add(CampusStyle.caption("Starts at (yyyy-MM-dd HH:mm, Toronto)"));
        form.add(startsAt);
        form.add(CampusStyle.caption("Ends at (yyyy-MM-dd HH:mm, Toronto)"));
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
