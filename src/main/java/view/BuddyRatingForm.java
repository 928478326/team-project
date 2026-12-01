package view;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;
import interface_adapter.buddy_rating.RateBuddyController;

/** Attendance and the three post-meetup questions for the currently selected buddy. */
final class BuddyRatingForm extends JPanel {
    private static final int MAX_STARS = 5;
    private static final int MAX_OTHER = 120;
    private static final int MAX_NOTE = 300;
    private static final int ROW_GAP = 4;

    private final JComboBox<Option> attendance = choices(Option.MET, Option.NOT_MET);
    private final JComboBox<Integer> stars = new JComboBox<>();
    private final JComboBox<Option> focus = choices(Option.INTERESTS, Option.MAJOR_OR_COURSES,
            Option.AVAILABILITY, Option.ACTIVITY_STYLE, Option.OTHER, Option.NO_PREFERENCE);
    private final JComboBox<Option> meetAgain = choices(Option.YES, Option.UNSURE, Option.NO);
    private final JTextField other = new JTextField();
    private final JTextArea comment = new JTextArea(2, 0);
    private final JPanel questions = new JPanel();
    private final JPanel otherRow = field("Other focus (up to 120 characters)", other, "Other focus");
    private final Runnable edited;
    private boolean restoring;
    private boolean editable;

    BuddyRatingForm(Runnable edited) {
        super(new BorderLayout(0, ROW_GAP));
        this.edited = edited;
        questions.setLayout(new BoxLayout(questions, BoxLayout.PAGE_AXIS));
        for (int value = 1; value <= MAX_STARS; value++) {
            stars.addItem(value);
        }
        add(field("After the meetup, did you meet this buddy?", attendance, "Attendance"), BorderLayout.NORTH);
        questions.add(field("1. How strongly would you recommend this buddy? (1-5)", stars, "Recommendation score"));
        questions.add(field("2. What should your next match focus on?", focus, "Matching focus"));
        questions.add(otherRow);
        questions.add(field("3. Would you meet this buddy again?", meetAgain, "Meet again"));
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        questions.add(field("Private note (optional, up to 300 characters)", comment, "Private note"));
        add(questions, BorderLayout.CENTER);
        attendance.addActionListener(event -> attendanceChanged());
        focus.addActionListener(event -> focusChanged());
        stars.addActionListener(event -> draftChanged());
        meetAgain.addActionListener(event -> draftChanged());
        other.getDocument().addUndoableEditListener(event -> draftChanged());
        comment.getDocument().addUndoableEditListener(event -> draftChanged());
        showRating(null);
    }

    private static JPanel field(String label, JComponent control, String name) {
        final JPanel row = new JPanel(new GridLayout(1, 2, ROW_GAP, 0));
        final JLabel caption = new JLabel(label);
        caption.setLabelFor(control);
        control.setName(name);
        row.add(caption);
        if (control instanceof JTextArea) {
            row.add(new JScrollPane(control));
        }
        else {
            row.add(control);
        }
        return row;
    }

    private static JComboBox<Option> choices(Option... options) {
        final JComboBox<Option> combo = new JComboBox<>(options);
        combo.setSelectedIndex(-1);
        return combo;
    }

    void showRating(RateableBuddyRow row) {
        restoring = true;
        clearAnswers();
        attendance.setSelectedIndex(-1);
        if (row != null && row.isAnswered()) {
            if (row.hasMet()) {
                attendance.setSelectedItem(Option.MET);
                stars.setSelectedItem(row.getExistingScore());
                restoreChoice(focus, row.getFocus());
                restoreChoice(meetAgain, row.getMeetAgain());
                other.setText(row.getOtherFocus());
                comment.setText(row.getExistingComment());
            }
            else {
                attendance.setSelectedItem(Option.NOT_MET);
            }
        }
        restoring = false;
        updateFields();
    }

    private static void restoreChoice(JComboBox<Option> box, String key) {
        for (int index = 0; index < box.getItemCount(); index++) {
            if (box.getItemAt(index).name().equals(key)) {
                box.setSelectedIndex(index);
            }
        }
    }

    private void clearAnswers() {
        stars.setSelectedIndex(-1);
        meetAgain.setSelectedIndex(-1);
        focus.setSelectedIndex(-1);
        other.setText("");
        comment.setText("");
    }

    private void attendanceChanged() {
        if (!restoring) {
            if (attendance.getSelectedItem() != Option.MET) {
                restoring = true;
                clearAnswers();
                restoring = false;
            }
            updateFields();
            draftChanged();
        }
    }

    private void focusChanged() {
        if (!restoring) {
            if (focus.getSelectedItem() != Option.OTHER) {
                other.setText("");
            }
            updateFields();
            draftChanged();
        }
    }

    private void draftChanged() {
        if (!restoring) {
            edited.run();
        }
    }

    void enableInputs(boolean enabled) {
        editable = enabled;
        updateFields();
    }

    private void updateFields() {
        final boolean met = attendance.getSelectedItem() == Option.MET;
        final boolean custom = focus.getSelectedItem() == Option.OTHER;
        attendance.setEnabled(editable);
        questions.setVisible(met);
        otherRow.setVisible(custom);
        stars.setEnabled(met && editable);
        focus.setEnabled(met && editable);
        meetAgain.setEnabled(met && editable);
        comment.setEnabled(met && editable);
        other.setEnabled(met && editable && custom);
    }

    boolean isComplete() {
        final String custom = other.getText().strip();
        final boolean validFocus = focus.getSelectedIndex() >= 0
                && (focus.getSelectedItem() != Option.OTHER || !custom.isBlank() && custom.length() <= MAX_OTHER);
        final boolean complete = stars.getSelectedIndex() >= 0 && meetAgain.getSelectedIndex() >= 0
                && validFocus && comment.getText().trim().length() <= MAX_NOTE;
        return attendance.getSelectedItem() == Option.NOT_MET || attendance.getSelectedItem() == Option.MET && complete;
    }

    Runnable submission(RateBuddyController controller, String userId, RateableBuddyRow row) {
        final boolean met = attendance.getSelectedItem() == Option.MET;
        int score = 0;
        if (met) {
            score = (Integer) stars.getSelectedItem();
        }
        final RateBuddyController.Answers answers = new RateBuddyController.Answers(met, score, key(meetAgain),
                key(focus), other.getText(), comment.getText());
        return () -> controller.execute(userId, row.getBuddyUserId(), row.getEventId(), answers);
    }

    private static String key(JComboBox<Option> combo) {
        String result = "";
        if (combo.getSelectedIndex() >= 0) {
            result = combo.getItemAt(combo.getSelectedIndex()).name();
        }
        return result;
    }

    /** Stable form values with user-facing labels. */
    private enum Option {
        MET("We met"), NOT_MET("We did not meet"),
        INTERESTS("Similar interests"), MAJOR_OR_COURSES("Same major or courses"),
        AVAILABILITY("Overlapping free time"), ACTIVITY_STYLE("Similar activity style"),
        OTHER("Other"), NO_PREFERENCE("No preference"),
        YES("Yes"), UNSURE("Not sure"), NO("No");

        private final String label;

        Option(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
