package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.social.SocialController;

/** Readable detail pane shared by the directory and links from the user's agenda. */
final class ActivityDetails extends JPanel {
    private static final int IMAGE_HEIGHT = 188;
    private static final int READING_WIDTH = 840;
    private final JPanel cover = CampusStyle.panel(CampusStyle.PAPER, 0);
    private final JLabel community = CampusStyle.label("Activity details", CampusStyle.SMALL, false);
    private final JTextArea title = AgendaCards.copy("", CampusStyle.LARGE, CampusStyle.INK);
    private final JTextArea description = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.MUTED);
    private final JLabel time = CampusStyle.label("", CampusStyle.BODY, false);
    private final JLabel host = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JLabel feedback = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JScrollPane scroll;
    private final JButton plans = new JButton("View in My plans");
    private final JButton organizer = new JButton("Organizer profile");
    private final ActivityAttendance attendance;
    private EventRow shown;
    private Consumer<EventRow> shownListener;

    ActivityDetails(JButton back, JButton join) {
        super(new BorderLayout(0, CampusStyle.GAP));
        attendance = new ActivityAttendance(join, plans, organizer);
        add(AgendaCards.actions(back), BorderLayout.NORTH);
        final JPanel content = CampusStyle.panel(CampusStyle.WHITE, 0);
        content.setBorder(BorderFactory.createLineBorder(CampusStyle.LINE));
        content.add(cover, BorderLayout.NORTH);
        content.add(buildCard());
        final JPanel page = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                // Let the viewport supply the width and the wrapped text determine the height.
                return new Dimension(1, super.getPreferredSize().height);
            }
        };
        page.add(content, BorderLayout.NORTH);
        scroll = new JScrollPane(page, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        add(scroll);
    }

    @Override
    public Insets getInsets() {
        final int margin = Math.max(0, (getWidth() - READING_WIDTH) / 2);
        return new Insets(0, margin, 0, margin);
    }

    private JPanel buildCard() {
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        final JPanel heading = CampusStyle.panel(CampusStyle.WHITE, 0);
        heading.add(community, BorderLayout.NORTH);
        title.setFont(CampusStyle.label("", CampusStyle.LARGE, true).getFont());
        heading.add(title, BorderLayout.CENTER);
        heading.add(time, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        final JPanel body = CampusStyle.panel(CampusStyle.WHITE, 0);
        body.add(host, BorderLayout.NORTH);
        body.add(description, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        final JPanel footer = CampusStyle.panel(CampusStyle.WHITE, 0);
        footer.add(attendance, BorderLayout.NORTH);
        feedback.setVisible(false);
        footer.add(feedback, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    void showFeedback(String message, boolean error) {
        feedback.setText(message);
        feedback.setForeground(CampusStyle.FOREST);
        if (error) {
            feedback.setForeground(CampusStyle.ERROR);
        }
        feedback.setVisible(message != null && !message.isBlank());
    }

    void enableCancellation(Runnable cancel, Predicate<EventRow> hosted) {
        attendance.enableCancellation(cancel, hosted);
    }

    /**
     * Adds buttons to the attendance actions and reports every activity shown from now on.
     * Each call adds to the buttons and listeners from earlier calls.
     *
     * @param onShown called with the activity shown, or {@code null} when none is
     * @param actions buttons placed after the attendance actions
     */
    void setEventActions(Consumer<EventRow> onShown, JButton... actions) {
        for (JButton action : actions) {
            CampusButtonStyle.install(action);
            attendance.add(action);
        }
        if (shownListener == null) {
            shownListener = onShown;
        }
        else {
            shownListener = shownListener.andThen(onShown);
        }
        onShown.accept(shown);
    }

    void resetScroll() {
        scroll.getVerticalScrollBar().setValue(0);
    }

    void enablePlans(Consumer<EventRow> open) {
        plans.addActionListener(event -> open.accept(shown));
    }

    void enablePublicCards(SocialController social) {
        organizer.addActionListener(event -> {
            PublicProfilePage.open(this, social, shown.getCreatorId(), "Back to activity");
        });
    }

    void focusAction() {
        attendance.focusAction();
    }

    void showChecking(boolean checking) {
        attendance.display(shown, checking);
    }

    void showRow(EventRow row, EventRow pendingJoin) {
        shown = row;
        showChecking(row != null && pendingJoin != null && pendingJoin.getEventId().equals(row.getEventId()));
        cover.removeAll();
        cover.setVisible(row != null);
        if (row == null) {
            community.setText("Activity details");
            title.setText("Select an activity");
            time.setText("");
            host.setText("");
            description.setText("");
        }
        else {
            cover.add(new ActivityCover(row.getCommunityId(), IMAGE_HEIGHT));
            community.setText(row.getCommunityName());
            title.setText(row.getTitle());
            time.setText(row.getStartsAtDisplay() + " (Toronto)");
            host.setText("Hosted by " + row.getCreatorDisplayName() + "    /    " + row.getJoinedCount()
                    + " of " + row.getCapacity() + " going");
            String text = row.getDescription();
            if (!row.getExplanation().isEmpty()) {
                text = text + "\n\n" + row.getExplanation();
            }
            description.setText(text);
        }
        cover.revalidate();
        cover.repaint();
        if (shownListener != null) {
            shownListener.accept(row);
        }
    }
}
