package view;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

import interface_adapter.social.SocialController;

/** Session-only deck with equivalent arrow keys and clickable controls. */
final class DiscoveryPanel extends JPanel {
    private static final int PHOTO_EDGE = 290;
    private final SocialController controller;
    private final Deque<String> remaining = new ArrayDeque<>();
    private final JLabel photo = new JLabel("", SwingConstants.CENTER);
    private final JButton full = new JButton("View profile");
    private final JButton pass = new JButton("Left / Pass");
    private final JButton like = new JButton("Right / Like");
    private final JLabel status = new JLabel(" ");

    DiscoveryPanel(SocialController controller) {
        super(new BorderLayout());
        this.controller = controller;
        photo.putClientProperty("html.disable", true);
        final JPanel actions = new JPanel();
        actions.add(pass);
        actions.add(full);
        actions.add(like);
        add(photo, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        add(status, BorderLayout.NORTH);
        full.addActionListener(event -> PublicCardDialog.show(this, controller, remaining.getFirst()));
        bind("LEFT", pass, false);
        bind("RIGHT", like, true);
    }

    void display(List<String> batch) {
        remaining.clear();
        remaining.addAll(batch);
        status.setText(" ");
        render();
    }

    private void bind(String key, JButton button, boolean positive) {
        button.addActionListener(event -> decide(positive));
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (isShowing() && button.isEnabled()) {
                    decide(positive);
                }
            }
        });
    }

    private void decide(boolean positive) {
        final String peer = remaining.peekFirst();
        if (peer != null) {
            try {
                controller.choose(peer, positive);
                remaining.removeFirst();
                status.setText("Choice saved.");
                if (positive && controller.inbox().containsKey(peer)) {
                    status.setText("You both liked each other. Open Messages to say hello.");
                }
            }
            catch (IllegalArgumentException ex) {
                remaining.removeFirst();
                status.setText(ex.getMessage());
            }
            catch (IllegalStateException ex) {
                status.setText(ex.getMessage());
            }
            render();
        }
    }

    private void render() {
        photo.setIcon(null);
        photo.setText("No more introductions this visit. New rounds open on entry after 3.5 hours.");
        boolean available = false;
        while (!remaining.isEmpty() && !available) {
            try {
                final var card = controller.introduction(remaining.getFirst());
                if (card.getPhotos().isEmpty()) {
                    remaining.removeFirst();
                }
                else {
                    photo.setText(card.getName() + " / " + String.join(", ", card.getInterests()));
                    photo.setHorizontalTextPosition(SwingConstants.CENTER);
                    photo.setVerticalTextPosition(SwingConstants.BOTTOM);
                    photo.setIcon(ProfilePhotos.icon(card.getPhotos().get(0), PHOTO_EDGE));
                    available = true;
                }
            }
            catch (IllegalArgumentException ex) {
                remaining.removeFirst();
            }
        }
        pass.setEnabled(available);
        like.setEnabled(available);
        full.setEnabled(available);
    }
}
