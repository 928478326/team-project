package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.time.Instant;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;

import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.SharedMeetup;

class MeetupFeedbackFormTest {
    @Test
    void requiresDeliberateAnswersAndClearsHiddenFields() throws Exception {
        onEdt(this::checkRequiredFields);
    }

    private Void checkRequiredFields() {
        final BuddyRatingForm form = new BuddyRatingForm(() -> { });
        form.showRating(pending("first"));
        form.enableInputs(true);
        final JButton finish = find(form, JButton.class, item -> "Finish meetup".equals(item.getText()));
        final JComboBox<?> stars = combo(form, "Recommendation score");
        final JComboBox<?> focus = combo(form, "Matching focus");
        final JComboBox<?> again = combo(form, "Meet again");
        final JTextField other = find(form, JTextField.class, item -> "Other focus".equals(item.getName()));
        assertTrue(finish.isVisible());
        assertFalse(stars.isEnabled());
        assertFalse(form.isComplete());
        finish.doClick();
        assertFalse(finish.isVisible());
        stars.setSelectedItem(5);
        select(focus, "Other");
        select(again, "Not sure");
        assertFalse(form.isComplete());
        checkOtherText(form, other);
        select(focus, "Similar interests");
        assertTrue(form.isComplete());
        assertEquals("", other.getText());
        form.showRating(pending("second"));
        assertFalse(form.isComplete());
        assertFalse(stars.isEnabled());
        assertTrue(finish.isVisible());
        finish.doClick();
        assertEquals(-1, stars.getSelectedIndex());
        assertEquals(-1, again.getSelectedIndex());
        return null;
    }

    private static void checkOtherText(BuddyRatingForm form, JTextField other) {
        other.setText("  ");
        assertFalse(form.isComplete());
        other.setText("Same language");
        assertTrue(form.isComplete());
        other.setText("x".repeat(121));
        assertFalse(form.isComplete());
    }

    @Test
    void oldUncheckedChoiceStaysUnansweredAndSwitchingBuddiesDropsTheDraft() throws Exception {
        onEdt(this::checkLegacyAndReset);
    }

    private Void checkLegacyAndReset() {
        final BuddyRatingForm form = new BuddyRatingForm(() -> { });
        final RateableBuddyItem previous = new RateableBuddyItem(
                new SharedMeetup("event", "Study", Instant.EPOCH), "buddy", "Alex", true, 5, false, "");
        form.showRating(new RateableBuddyRow(previous, "12:00"));
        form.enableInputs(true);
        assertEquals(5, combo(form, "Recommendation score").getSelectedItem());
        assertEquals(-1, combo(form, "Meet again").getSelectedIndex());
        assertEquals(-1, combo(form, "Matching focus").getSelectedIndex());
        select(combo(form, "Matching focus"), "Other");
        final JTextField other = find(form, JTextField.class, item -> "Other focus".equals(item.getName()));
        other.setText("Quiet venues");
        form.showRating(null);
        assertFalse(combo(form, "Recommendation score").isEnabled());
        assertEquals("", other.getText());
        assertFalse(form.isComplete());
        return null;
    }

    private static RateableBuddyRow pending(String buddy) {
        final SharedMeetup meetup = new SharedMeetup("event", "Study", Instant.EPOCH);
        return new RateableBuddyRow(new RateableBuddyItem(meetup, buddy, buddy, null), "12:00");
    }

    private static JComboBox<?> combo(BuddyRatingForm form, String name) {
        return find(form, JComboBox.class, item -> name.equals(item.getName()));
    }

    private static void select(JComboBox<?> combo, String label) {
        int selected = -1;
        for (int index = 0; index < combo.getItemCount(); index++) {
            if (label.equals(combo.getItemAt(index).toString())) {
                selected = index;
                break;
            }
        }
        assertTrue(selected >= 0, "Missing option " + label);
        combo.setSelectedIndex(selected);
    }
}
