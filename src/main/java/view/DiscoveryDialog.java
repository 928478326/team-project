package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.SocialController;

/** Displays each reserved introduction in the same document-modal window. */
final class DiscoveryDialog extends JDialog {
    private static final int PHOTO_EDGE = 290;
    private static final int PADDING = 12;
    private final SocialController controller;
    private final Deque<String> remaining = new ArrayDeque<>();
    private final JLabel photo = new JLabel("", SwingConstants.CENTER);
    private final JLabel position = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final RecommendationExposure exposure;
    private final OpenerPanel opener;
    private List<String> visibleIds = List.of();
    private final JButton full = new JButton("View profile");
    private final JButton pass = new JButton("Left / Pass");
    private final JButton like = new JButton("Right / Like");
    private final JButton retry = new JButton("Retry");
    private int total;

    DiscoveryDialog(Window owner, SocialController controller, SessionViewModel session,
            VisibleImpressionController impressions, IcebreakerController openers) {
        this(owner, controller, session, impressions, openers, ForkJoinPool.commonPool());
    }

    DiscoveryDialog(Window owner, SocialController controller, SessionViewModel session,
            VisibleImpressionController impressions, IcebreakerController openers, Executor worker) {
        super(owner, "CampusBuddy introductions", ModalityType.DOCUMENT_MODAL);
        this.controller = controller;
        opener = new OpenerPanel(openers, session.getState().getUserId(), this::render, worker);
        status.setName("matchReason");
        exposure = new RecommendationExposure(photo, session, impressions, () -> visibleIds);
        exposure.delivered(session.getState().getUserId());
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        final JPanel content = new JPanel(new BorderLayout(PADDING, PADDING));
        content.setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
        photo.setPreferredSize(new Dimension(PHOTO_EDGE, PHOTO_EDGE + PADDING * 2));
        photo.putClientProperty("html.disable", true);
        photo.setHorizontalTextPosition(SwingConstants.CENTER);
        photo.setVerticalTextPosition(SwingConstants.BOTTOM);
        content.add(position, BorderLayout.NORTH);
        content.add(photo);
        content.add(footer(), BorderLayout.SOUTH);
        setContentPane(content);
        full.addActionListener(event -> {
            PublicCardDialog.show(this, () -> controller.introduction(remaining.getFirst()));
            render();
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent event) {
                render();
            }
        });
        bind("LEFT", pass, false);
        bind("RIGHT", like, true);
        retry.addActionListener(event -> render());
    }

    private JPanel footer() {
        final JPanel actions = new JPanel();
        actions.add(pass);
        actions.add(full);
        actions.add(like);
        actions.add(retry);
        final JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.NORTH);
        footer.add(opener, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);
        return footer;
    }

    void showBatch(List<String> batch) {
        remaining.addAll(batch);
        total = batch.size();
        render();
        if (!remaining.isEmpty()) {
            pack();
            setLocationRelativeTo(getOwner());
            setVisible(true);
        }
    }

    private void bind(String key, JButton button, boolean positive) {
        button.addActionListener(event -> decide(positive));
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getRootPane().getActionMap().put(key, new AbstractAction() {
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

    private void render() {
        visibleIds = List.of();
        status.setText(" ");
        photo.setIcon(null);
        photo.setText("");
        boolean loaded = false;
        boolean retryable = false;
        while (!remaining.isEmpty() && !loaded && !retryable) {
            position.setText("Introduction " + (total - remaining.size() + 1) + " of " + total);
            try {
                final var card = controller.introduction(remaining.getFirst());
                photo.setText(card.getName() + " / " + String.join(", ", card.getInterests()));
                photo.setIcon(ProfilePhotos.icon(card.getPhotos().get(0), PHOTO_EDGE));
                if (!card.getSharedPreference().isEmpty()) {
                    status.setText("You both selected " + card.getSharedPreference() + ".");
                }
                visibleIds = List.of(card.getId());
                exposure.refresh();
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
        opener.showFor(visibleIds.stream().findFirst().orElse(null));
        retry.setVisible(retryable);
        like.setEnabled(loaded);
        pass.setEnabled(loaded);
        full.setEnabled(loaded);
        if (remaining.isEmpty()) {
            dispose();
        }
    }
}
