package view;

import java.awt.Cursor;
import java.util.List;

import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JComboBox;

import interface_adapter.buddy_rating.BuddyRatingState.RateableBuddyRow;

/** Selects a participant from one meetup and preserves that selection across refreshes. */
final class MeetupBuddyPicker extends JComboBox<String> {
    private static final int FACE = 22;
    private List<RateableBuddyRow> rows = List.of();

    MeetupBuddyPicker() {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final DefaultListCellRenderer cells = new DefaultListCellRenderer();
        cells.putClientProperty("html.disable", true);
        cells.setIconTextGap(CampusStyle.GAP);
        setRenderer((list, value, index, chosen, focused) -> {
            cells.getListCellRendererComponent(list, value, index, chosen, focused);
            final Icon face = face(index);
            cells.setIcon(face);
            cells.setDisabledIcon(face);
            return cells;
        });
    }

    /**
     * Finds the avatar for a row of the list, or for the chosen buddy when the closed box is painted.
     * @param index list row, or -1 for the closed box
     * @return the buddy's avatar, or null when there is no such buddy
     */
    private Icon face(int index) {
        int position = index;
        if (position < 0) {
            position = getSelectedIndex();
        }
        Icon icon = null;
        if (position >= 0 && position < rows.size()) {
            icon = new AvatarIcon(rows.get(position).getBuddyDisplayName(), FACE);
        }
        return icon;
    }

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
