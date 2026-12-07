package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import interface_adapter.community.CommunityEventsState.EventRow;

/** One keyboard-accessible activity: cover, invitation, time, organizer and availability. */
final class ActivityTile extends JButton {
    private static final int COVER_HEIGHT = 211;
    private static final int SHORT_COVER = 179;
    private static final int TITLE_SIZE = 21;
    private static final int PADDING = 15;
    private static final Color HOVER = new Color(0xF0F5EB);
    private final JPanel copy = CampusStyle.panel(CampusStyle.WHITE, PADDING);

    ActivityTile(EventRow row, boolean compact, Runnable open) {
        setLayout(new BorderLayout());
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(BorderFactory.createLineBorder(CampusStyle.LINE));
        setContentAreaFilled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        int height = COVER_HEIGHT;
        if (compact) {
            height = SHORT_COVER;
        }
        add(new ActivityCover(row.getCommunityId(), height), BorderLayout.NORTH);
        copy.add(heading(row), BorderLayout.NORTH);
        copy.add(CampusStyle.label(row.getStartsAtDisplay() + " (Toronto)", CampusStyle.BODY, false));
        copy.add(metadata(row), BorderLayout.SOUTH);
        add(copy, BorderLayout.CENTER);
        getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                updateAppearance();
                scrollRectToVisible(new Rectangle(getSize()));
            }

            @Override
            public void focusLost(FocusEvent event) {
                updateAppearance();
            }
        });
        setRolloverEnabled(true);
        getModel().addChangeListener(event -> updateAppearance());
        addActionListener(event -> open.run());
        getAccessibleContext().setAccessibleName("View activity: " + row.getTitle());
        getAccessibleContext().setAccessibleDescription(row.getStartsAtDisplay() + ", " + availability(row));
    }

    private static JPanel heading(EventRow row) {
        final JLabel title = CampusStyle.label(row.getTitle(), TITLE_SIZE, true);
        final JPanel headline = CampusStyle.panel(CampusStyle.WHITE, 0);
        headline.setOpaque(false);
        String categoryText = row.getCommunityName();
        if (!row.getRecommendationOwner().isEmpty()) {
            categoryText += "   /   For you";
        }
        final JLabel category = CampusStyle.label(categoryText, CampusStyle.SMALL, false);
        category.setForeground(CampusStyle.FOREST);
        category.setFont(category.getFont().deriveFont(Font.BOLD));
        headline.add(category, BorderLayout.NORTH);
        headline.add(title, BorderLayout.CENTER);
        return headline;
    }

    private static JPanel metadata(EventRow row) {
        final JPanel meta = CampusStyle.panel(CampusStyle.WHITE, 0);
        meta.setOpaque(false);
        final JLabel host = CampusStyle.label(row.getCreatorDisplayName(), CampusStyle.SMALL, false);
        if (!row.getCreatorDisplayName().isBlank()) {
            host.setIcon(new AvatarIcon(row.getCreatorDisplayName()));
        }
        meta.add(host, BorderLayout.CENTER);
        final JLabel seats = CampusStyle.label(availability(row), CampusStyle.SMALL, false);
        seats.setForeground(CampusStyle.FOREST);
        meta.add(seats, BorderLayout.EAST);
        return meta;
    }

    private void updateAppearance() {
        Color edge = CampusStyle.LINE;
        Color surface = CampusStyle.WHITE;
        if (getModel().isRollover() || isFocusOwner()) {
            edge = CampusStyle.FOREST;
            surface = HOVER;
        }
        setBorder(BorderFactory.createLineBorder(edge));
        copy.setBackground(surface);
    }

    private static String availability(EventRow row) {
        String label = (row.getCapacity() - row.getJoinedCount()) + " seats open";
        if (row.isCancelled()) {
            label = "Cancelled";
        }
        else if (row.isJoinedByCurrentUser()) {
            label = "You're going";
        }
        else if (!row.isOpenForJoin()) {
            label = "Already started";
        }
        else if (row.isFull()) {
            label = "Full";
        }
        else if (row.getCapacity() - row.getJoinedCount() == 1) {
            label = "1 seat open";
        }
        return label;
    }
}
