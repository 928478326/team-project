package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executor;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.PublicCardState;
import interface_adapter.social.SocialController;

/** Keeps the current introduction and its decisions together inside the main window. */
final class DiscoveryDeck extends JPanel {
    private static final int PHOTO_EDGE = 290;
    private final SocialController controller;
    private final Deque<String> remaining = new ArrayDeque<>();
    private final JLabel photo = new JLabel("", SwingConstants.CENTER);
    private final JLabel position = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JLabel name = CampusStyle.label("", CampusStyle.LARGE, true);
    private final JTextArea interests = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.MUTED);
    private final JTextArea bio = AgendaCards.copy("", CampusStyle.BODY, CampusStyle.INK);
    private final JLabel status = new JLabel(" ");
    private final JButton full = new JButton("View profile");
    private final JButton pass = new JButton("Left / Pass");
    private final JButton like = new JButton("Right / Like");
    private final JButton retry = new JButton("Retry");
    private final OpenerPanel opener;
    private final Runnable changed;
    private final int total;
    private final RecommendationExposure exposure;
    private String visibleId = "";

    DiscoveryDeck(SocialController controller, List<String> batch, Runnable changed, SessionViewModel session,
            VisibleImpressionController impressions, IcebreakerController openers, Executor worker) {
        super(new BorderLayout());
        this.controller = controller;
        this.changed = changed;
        opener = new OpenerPanel(openers, session.getState().getUserId(), this::render, worker);
        status.setName("matchReason");
        remaining.addAll(batch);
        total = batch.size();
        exposure = new RecommendationExposure(photo, session, impressions, this::visibleCard);
        exposure.delivered(session.getState().getUserId());
        setOpaque(false);
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        photo.setPreferredSize(new Dimension(PHOTO_EDGE, PHOTO_EDGE));
        photo.setOpaque(true);
        photo.setBackground(CampusStyle.MINT);
        card.add(photo, BorderLayout.WEST);
        final JPanel information = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP);
        information.add(summary(), BorderLayout.NORTH);
        final JPanel footer = CampusStyle.panel(CampusStyle.WHITE, 0);
        footer.add(status, BorderLayout.NORTH);
        CampusStyle.select(like, true);
        footer.add(opener, BorderLayout.CENTER);
        footer.add(AgendaCards.actions(pass, full, like, retry), BorderLayout.SOUTH);
        information.add(footer, BorderLayout.SOUTH);
        card.add(information);
        add(card, BorderLayout.NORTH);
        full.addActionListener(event -> {
            final String id = remaining.getFirst();
            PublicProfilePage.open(this, () -> controller.introduction(id), "Back to introduction", this::render);
        });
        bind("LEFT", pass, false);
        bind("RIGHT", like, true);
        retry.addActionListener(event -> render());
    }

    private List<String> visibleCard() {
        List<String> ids = List.of();
        if (!visibleId.isEmpty()) {
            ids = List.of(visibleId);
        }
        return ids;
    }

    private JPanel summary() {
        final JPanel words = AgendaCards.column();
        words.add(position);
        words.add(Box.createVerticalStrut(CampusStyle.GAP));
        words.add(name);
        words.add(Box.createVerticalStrut(CampusStyle.GAP));
        bio.setAlignmentX(LEFT_ALIGNMENT);
        words.add(bio);
        words.add(Box.createVerticalStrut(CampusStyle.GAP));
        interests.setAlignmentX(LEFT_ALIGNMENT);
        words.add(interests);
        return words;
    }

    int remainingCount() {
        return remaining.size();
    }

    private void bind(String key, JButton button, boolean positive) {
        button.addActionListener(event -> decide(positive));
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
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
        try {
            controller.choose(remaining.getFirst(), positive);
            remaining.removeFirst();
            render();
        }
        catch (IllegalArgumentException ex) {
            remaining.removeFirst();
            render();
        }
        catch (IllegalStateException ex) {
            status.setText(ex.getMessage());
        }
    }

    void render() {
        visibleId = "";
        status.setText(" ");
        photo.setIcon(null);
        name.setText("");
        bio.setText("");
        interests.setText("");
        boolean loaded = false;
        boolean retryable = false;
        while (!remaining.isEmpty() && !loaded && !retryable) {
            position.setText("Introduction " + (total - remaining.size() + 1) + " of " + total);
            try {
                showCard(controller.introduction(remaining.getFirst()));
                loaded = true;
            }
            catch (IllegalArgumentException ex) {
                remaining.removeFirst();
            }
            catch (IllegalStateException ex) {
                status.setText(ex.getMessage());
                retryable = true;
            }
        }
        opener.showFor(visibleCard().stream().findFirst().orElse(null));
        retry.setVisible(retryable);
        like.setEnabled(loaded);
        pass.setEnabled(loaded);
        full.setEnabled(loaded);
        changed.run();
        if (remaining.isEmpty()) {
            MainShellView.containing(this).back();
        }
        else if (loaded) {
            pass.requestFocusInWindow();
        }
    }

    private void showCard(PublicCardState card) {
        name.setText(card.getName());
        bio.setText(card.getBio());
        interests.setText(String.join(", ", card.getInterests()));
        photo.setIcon(ProfilePhotos.icon(card.getPhotos().get(0), PHOTO_EDGE));
        visibleId = card.getId();
        if (!card.getSharedPreference().isEmpty()) {
            status.setText("You both selected " + card.getSharedPreference() + ".");
        }
        exposure.refresh();
    }
}
