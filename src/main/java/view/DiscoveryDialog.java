package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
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
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import interface_adapter.social.SocialController;

/** Displays each reserved introduction in the same document-modal window. */
final class DiscoveryDialog extends JDialog {
    private static final String BLANK = " ";
    private static final int PHOTO_EDGE = 290;
    private static final int PADDING = 12;
    private static final Map<String, String> REASONS = Map.of(
            "SHARED_INTERESTS", "You have an interest in common.",
            "SHARED_COURSE", "You share at least one course.",
            "SHARED_FORMAT", "You chose a meetup format in common.",
            "OVERLAPPING_TIME", "Some of your free time overlaps.");
    private final SocialController controller;
    private final Executor openerExecutor;
    private final Deque<String> remaining = new ArrayDeque<>();
    private final JLabel photo = new JLabel("", SwingConstants.CENTER);
    private final JLabel position = new JLabel();
    private final JLabel status = new JLabel(BLANK);
    private final JLabel reason = new JLabel(BLANK);
    private final JLabel opener = new JLabel(BLANK);
    private final JButton suggest = new JButton("Suggest an opener");
    private final JButton full = new JButton("View profile");
    private final JButton pass = new JButton("Left / Pass");
    private final JButton like = new JButton("Right / Like");
    private final JButton retry = new JButton("Retry");
    private int total;

    DiscoveryDialog(Window owner, SocialController controller) {
        this(owner, controller, ForkJoinPool.commonPool());
    }

    DiscoveryDialog(Window owner, SocialController controller, Executor openerExecutor) {
        super(owner, "CampusBuddy introductions", ModalityType.DOCUMENT_MODAL);
        this.controller = controller;
        this.openerExecutor = openerExecutor;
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
        full.addActionListener(event -> PublicCardDialog.show(this, controller, remaining.getFirst(), true));
        suggest.addActionListener(event -> suggestOpener());
        bind("LEFT", pass, false);
        bind("RIGHT", like, true);
        retry.addActionListener(event -> render());
    }

    private JPanel footer() {
        reason.setName("matchReason");
        opener.setName("icebreaker");
        opener.putClientProperty("html.disable", true);
        suggest.setToolTipText("When configured, Gemini chooses a question using broad match reasons.");
        final JPanel details = new JPanel(new GridLayout(0, 1));
        details.add(reason);
        details.add(opener);
        details.add(status);
        final JPanel actions = new JPanel();
        actions.add(pass);
        actions.add(full);
        actions.add(like);
        actions.add(suggest);
        actions.add(retry);
        final JPanel footer = new JPanel(new BorderLayout());
        footer.add(details, BorderLayout.NORTH);
        footer.add(actions);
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

    private void suggestOpener() {
        final String peer = remaining.getFirst();
        suggest.setEnabled(false);
        try {
            CompletableFuture.supplyAsync(controller.openerFor(peer), openerExecutor)
                    .whenCompleteAsync((question, error) -> showOpener(peer, question, error),
                            SwingUtilities::invokeLater);
        }
        catch (IllegalArgumentException | IllegalStateException ex) {
            showOpener(peer, "", ex);
        }
    }

    private void showOpener(String peer, String question, Throwable error) {
        if (isShowing() && peer.equals(remaining.peekFirst())) {
            if (error == null) {
                opener.setText(question);
            }
            else if (error instanceof IllegalArgumentException
                    || error.getCause() instanceof IllegalArgumentException) {
                render();
            }
            else {
                opener.setText("Could not load an opener. Please try again.");
                suggest.setEnabled(true);
            }
        }
    }

    private void render() {
        reason.setText(BLANK);
        opener.setText(BLANK);
        status.setText(BLANK);
        photo.setIcon(null);
        photo.setText("");
        boolean loaded = false;
        boolean retryable = false;
        while (!remaining.isEmpty() && !loaded && !retryable) {
            position.setText("Introduction " + (total - remaining.size() + 1) + " of " + total);
            try {
                final String peer = remaining.getFirst();
                final var card = controller.introduction(peer);
                reason.setText(controller.matchReasons(peer).stream()
                        .filter(REASONS::containsKey).map(REASONS::get).findFirst()
                        .orElse("You both opted in to buddy introductions."));
                photo.setText(card.getName() + " / " + String.join(", ", card.getInterests()));
                photo.setIcon(ProfilePhotos.icon(card.getPhotos().get(0), PHOTO_EDGE));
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
        retry.setVisible(retryable);
        like.setEnabled(loaded);
        pass.setEnabled(loaded);
        full.setEnabled(loaded);
        suggest.setEnabled(loaded);
        if (remaining.isEmpty()) {
            dispose();
        }
    }
}
