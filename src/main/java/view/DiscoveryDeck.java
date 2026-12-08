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
    private static final int PHOTO_GAP = CampusStyle.PAD + 6;
    private final SocialController controller;
    private final Deque<String> remaining = new ArrayDeque<>();
    private final JLabel photo = new Portrait();
    private final JLabel position = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JLabel name = CampusStyle.label("", CampusStyle.LARGE + 2, true);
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
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD + 2);
        ((BorderLayout) card.getLayout()).setHgap(PHOTO_GAP);
        photo.setPreferredSize(new Dimension(PHOTO_EDGE, PHOTO_EDGE));
        card.add(photo, BorderLayout.WEST);
        final JPanel information = new JPanel(new BorderLayout(CampusStyle.GAP, CampusStyle.GAP));
        information.setOpaque(false);
        information.setBorder(javax.swing.BorderFactory.createEmptyBorder(CampusStyle.TIGHT, 0, 2, 0));
        information.add(summary(), BorderLayout.NORTH);
        information.add(footer(), BorderLayout.SOUTH);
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

    private JPanel footer() {
        final JPanel footer = new JPanel(new BorderLayout(0, CampusStyle.GAP));
        footer.setOpaque(false);
        status.putClientProperty("html.disable", true);
        status.setFont(CampusStyle.medium(CampusStyle.SMALL));
        status.setForeground(CampusStyle.FOREST);
        footer.add(status, BorderLayout.NORTH);
        CampusStyle.select(pass, false);
        pass.setIcon(new CampusIcon(CampusIcon.Shape.CLOSE, CampusStyle.BODY));
        CampusStyle.tonal(full);
        full.setIcon(new CampusIcon(CampusIcon.Shape.USER, CampusStyle.BODY));
        CampusStyle.select(like, true);
        like.setIcon(new CampusIcon(CampusIcon.Shape.HEART, CampusStyle.BODY));
        CampusStyle.select(retry, false);
        final JLabel tip = CampusStyle.caption("Tip: the left and right arrow keys pass or like.");
        tip.setForeground(CampusStyle.FAINT);
        final JPanel controls = new JPanel(new Stack(CampusStyle.GAP));
        controls.setOpaque(false);
        controls.add(opener);
        controls.add(AgendaCards.actions(pass, full, like, retry));
        controls.add(tip);
        footer.add(controls, BorderLayout.CENTER);
        return footer;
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
        position.setFont(CampusStyle.medium(CampusStyle.SMALL));
        position.setForeground(CampusStyle.FOREST);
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
        photo.setIcon(ProfilePhotos.icon(card.getPhotos().get(0), PHOTO_EDGE * 2));
        visibleId = card.getId();
        if (!card.getSharedPreference().isEmpty()) {
            status.setText("You both selected " + card.getSharedPreference() + ".");
        }
        exposure.refresh();
    }

    /** The current student's photo inside a soft rounded frame. */
    private static final class Portrait extends JLabel {
        private static final int ROUND = 28;

        Portrait() {
            super("", SwingConstants.CENTER);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            final java.awt.Graphics2D pen = (java.awt.Graphics2D) graphics.create();
            pen.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            final java.awt.Shape frame = new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                    ROUND, ROUND);
            pen.setColor(CampusStyle.MINT);
            pen.fill(frame);
            pen.clip(frame);
            if (getIcon() instanceof javax.swing.ImageIcon) {
                // Fill the frame and crop the overflow so every photo reads as a full portrait.
                final java.awt.Image image = ((javax.swing.ImageIcon) getIcon()).getImage();
                final double scale = Math.max((double) getWidth() / getIcon().getIconWidth(),
                        (double) getHeight() / getIcon().getIconHeight());
                final int width = (int) Math.ceil(getIcon().getIconWidth() * scale);
                final int height = (int) Math.ceil(getIcon().getIconHeight() * scale);
                pen.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                pen.drawImage(image, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, this);
            }
            else {
                super.paintComponent(pen);
            }
            pen.dispose();
        }
    }
}
