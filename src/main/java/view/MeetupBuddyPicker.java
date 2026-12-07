package view;

import java.util.List;

import javax.swing.JComboBox;

import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;

/** Selects a participant from one meetup and preserves that selection across refreshes. */
final class MeetupBuddyPicker extends JComboBox<String> {
    private List<RateableBuddyRow> rows = List.of();

    RateableBuddyRow selectedBuddy() {
        final int index = getSelectedIndex();
        RateableBuddyRow row = null;
        if (index >= 0 && index < rows.size()) {
            row = rows.get(index);
        }
        return row;
    }

    boolean replaceRows(List<RateableBuddyRow> items) {
        final RateableBuddyRow previous = selectedBuddy();
        removeAllItems();
        rows = items;
        int selection = -1;
        for (RateableBuddyRow row : rows) {
            if (previous != null && previous.getBuddyUserId().equals(row.getBuddyUserId())
                    && previous.getEventId().equals(row.getEventId())) {
                selection = getItemCount();
            }
            String caption = row.getBuddyDisplayName();
            if (row.hasMet()) {
                caption += "   /   " + row.getExistingScore() + " / 5";
            }
            else if (row.isAnswered()) {
                caption += "   /   Did not meet";
            }
            addItem(caption);
        }
        if (selection >= 0) {
            setSelectedIndex(selection);
        }
        return selection >= 0;
    }
}
