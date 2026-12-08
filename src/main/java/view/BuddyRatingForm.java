package view;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;
import interface_adapter.buddy_rating.RateBuddyController;

/** Opens a survey when the student finishes the selected meetup. */
final class BuddyRatingForm extends JPanel {
    private static final int MAX_STARS = 5;
    private static final int MAX_OTHER = 120;
    private static final int MAX_NOTE = 300;
    private static final int ROW_GAP = 8;
    private static final int QUESTION_SIZE = CampusStyle.TITLE - 1;

    private final JButton finish = new JButton("We met");
    private final JLabel meetup = CampusStyle.label("", QUESTION_SIZE, true);
    private final JPanel header = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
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
    private boolean finished;
    private boolean selected;

    BuddyRatingForm(Runnable edited) {
        super(new BorderLayout(0, CampusStyle.SPACE));
        this.edited = edited;
        setOpaque(false);
        for (int value = 1; value <= MAX_STARS; value++) {
            stars.addItem(value);
        }
        buildHeader();
        add(header, BorderLayout.NORTH);
        buildQuestions();
        add(questions, BorderLayout.CENTER);
        bindActions();
        showRating(null);
    }

    private void buildHeader() {
        header.setOpaque(false);
        CampusStyle.select(finish, true);
        finish.setIcon(new CampusIcon(CampusIcon.Shape.CHECK, CampusStyle.BODY));
        header.add(meetup, BorderLayout.CENTER);
        header.add(finish, BorderLayout.EAST);
    }

    private void buildQuestions() {
        questions.setOpaque(false);
        questions.setLayout(new BoxLayout(questions, BoxLayout.PAGE_AXIS));
        questions.add(field("How strongly would you recommend this buddy? (1-5)", stars, "Recommendation score"));
        questions.add(field("What should your next match focus on?", focus, "Matching focus"));
        questions.add(otherRow);
        questions.add(field("Would you meet this buddy again?", meetAgain, "Meet again"));
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        questions.add(field("Private note (optional, up to 300 characters)", comment, "Private note"));
    }

    private void bindActions() {
        finish.addActionListener(event -> {
            finished = true;
            updateFields();
            draftChanged();
        });
        focus.addActionListener(event -> focusChanged());
        stars.addActionListener(event -> draftChanged());
        meetAgain.addActionListener(event -> draftChanged());
        other.getDocument().addUndoableEditListener(event -> draftChanged());
        comment.getDocument().addUndoableEditListener(event -> draftChanged());
    }

    private static JPanel field(String label, JComponent control, String name) {
        final JPanel row = new JPanel(new GridLayout(1, 2, CampusStyle.PAD, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 0, ROW_GAP, 0));
        final JLabel caption = CampusStyle.label(label, CampusStyle.BODY, false);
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
        selected = row != null;
        finished = selected && row.hasMet();
        meetup.setText("");
        if (selected) {
            meetup.setText("Did you meet " + row.getBuddyDisplayName() + " at this activity?");
        }
        if (finished) {
            stars.setSelectedItem(row.getExistingScore());
            restoreChoice(focus, row.getFocus());
            restoreChoice(meetAgain, row.getMeetAgain());
            other.setText(row.getOtherFocus());
            comment.setText(row.getExistingComment());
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
        final boolean custom = focus.getSelectedItem() == Option.OTHER;
        final boolean pending = selected && !finished;
        setVisible(selected);
        header.setVisible(pending);
        meetup.setVisible(pending);
        finish.setVisible(pending);
        finish.setEnabled(editable && pending);
        questions.setVisible(finished);
        otherRow.setVisible(custom);
        stars.setEnabled(finished && editable);
        focus.setEnabled(finished && editable);
        meetAgain.setEnabled(finished && editable);
        comment.setEnabled(finished && editable);
        other.setEnabled(finished && editable && custom);
    }

    boolean isOpen() {
        return finished;
    }

    boolean isComplete() {
        final String custom = other.getText().strip();
        final boolean validFocus = focus.getSelectedIndex() >= 0
                && (focus.getSelectedItem() != Option.OTHER || !custom.isBlank() && custom.length() <= MAX_OTHER);
        final boolean complete = stars.getSelectedIndex() >= 0 && meetAgain.getSelectedIndex() >= 0
                && validFocus && comment.getText().trim().length() <= MAX_NOTE;
        return finished && complete;
    }

    Runnable submission(RateBuddyController controller, String userId, RateableBuddyRow row) {
        final int score = (Integer) stars.getSelectedItem();
        final RateBuddyController.Answers answers = new RateBuddyController.Answers(true, score, key(meetAgain),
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
        INTERESTS("Similar interests"), MAJOR_OR_COURSES("Shared courses"),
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
