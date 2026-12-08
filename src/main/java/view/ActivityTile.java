package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import interface_adapter.community.CommunityEventsState.EventRow;

/** One keyboard-accessible activity: cover, invitation, time, organizer and availability. */
final class ActivityTile extends JButton {
    private static final int COVER_HEIGHT = 178;
    private static final int SHORT_COVER = 148;
    private static final int TITLE_SIZE = 17;
    private static final int PADDING = 16;
    private static final int FACE = 24;
    private static final int LINE_GAP = 5;
    private static final Color HOVER = new Color(0x9CC4AF);

    ActivityTile(EventRow row, boolean compact, Runnable open) {
        setLayout(new BorderLayout());
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(BorderFactory.createEmptyBorder(1, 1, 1 + CampusCard.SHADOW, 1));
        setBorderPainted(false);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        int height = COVER_HEIGHT;
        if (compact) {
            height = SHORT_COVER;
        }
        add(new ActivityCover(row.getCommunityId(), height).rounded(CampusStyle.ARC - 1, false), BorderLayout.NORTH);
        add(words(row), BorderLayout.CENTER);
        listen(open);
        getAccessibleContext().setAccessibleName("View activity: " + row.getTitle());
        getAccessibleContext().setAccessibleDescription(row.getStartsAtDisplay() + ", " + availability(row));
    }

    private static JPanel words(EventRow row) {
        final JPanel copy = new JPanel(new Stack(LINE_GAP));
        copy.setOpaque(false);
        copy.setBorder(BorderFactory.createEmptyBorder(PADDING - 2, PADDING, PADDING - 2, PADDING));
        String categoryText = row.getCommunityName();
        if (!row.getRecommendationOwner().isEmpty()) {
            categoryText += "   /   For you";
        }
        final JLabel category = CampusStyle.label(categoryText, CampusStyle.SMALL, false);
        category.setForeground(CampusStyle.FOREST);
        category.setFont(CampusStyle.display(CampusStyle.SMALL - 1f));
        copy.add(category);
        copy.add(CampusStyle.label(row.getTitle(), TITLE_SIZE, true));
        final JLabel when = CampusStyle.label(row.getStartsAtDisplay() + " (Toronto)", CampusStyle.SMALL, false);
        when.setForeground(CampusStyle.MUTED);
        when.setIcon(new CampusIcon(CampusIcon.Shape.CLOCK, CampusStyle.BODY));
        when.setIconTextGap(CampusStyle.TIGHT);
        copy.add(when);
        copy.add(metadata(row));
        return copy;
    }

    private void listen(Runnable open) {
        getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                repaint();
                scrollRectToVisible(new Rectangle(getSize()));
            }

            @Override
            public void focusLost(FocusEvent event) {
                repaint();
            }
        });
        setRolloverEnabled(true);
        getModel().addChangeListener(event -> repaint());
        addActionListener(event -> open.run());
    }

    private static JPanel metadata(EventRow row) {
        final JPanel meta = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        meta.setOpaque(false);
        meta.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP - 2, 0, 0, 0));
        final JLabel host = CampusStyle.label(row.getCreatorDisplayName(), CampusStyle.SMALL, false);
        host.setForeground(CampusStyle.MUTED);
        if (!row.getCreatorDisplayName().isBlank()) {
            host.setIcon(new AvatarIcon(row.getCreatorDisplayName(), FACE));
            host.setIconTextGap(CampusStyle.GAP - 2);
        }
        meta.add(host, BorderLayout.CENTER);
        final Tag seats;
        if (row.isCancelled()) {
            seats = Tag.quiet(availability(row));
        }
        else if (row.isJoinedByCurrentUser()) {
            seats = new Tag(availability(row), CampusStyle.FOREST, CampusStyle.WHITE);
        }
        else if (!row.isOpenForJoin() || row.isFull()) {
            seats = Tag.quiet(availability(row));
        }
        else {
            seats = Tag.fresh(availability(row));
        }
        final JPanel pill = new JPanel(new java.awt.GridBagLayout());
        pill.setOpaque(false);
        pill.add(seats);
        meta.add(pill, BorderLayout.EAST);
        return meta;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D pen = (Graphics2D) graphics.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Color edge = null;
        if (getModel().isRollover() || isFocusOwner()) {
            edge = HOVER;
        }
        CampusCard.paintSurface(pen, CampusStyle.WHITE, edge, getWidth(), getHeight(), CampusStyle.ARC);
        if (isFocusOwner()) {
            pen.setColor(CampusStyle.FOREST);
            pen.setStroke(new java.awt.BasicStroke(2f));
            pen.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2f, getHeight() - CampusCard.SHADOW - 2f,
                    CampusStyle.ARC, CampusStyle.ARC));
        }
        pen.dispose();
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
