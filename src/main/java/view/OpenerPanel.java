package view;

import java.awt.BorderLayout;
import java.awt.event.HierarchyEvent;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import interface_adapter.social.IcebreakerController;

/** Displays an optional suggestion only while the requesting introduction is still on screen. */
final class OpenerPanel extends JPanel {
    private static final int QUESTION_COLUMNS = 36;
    private static final int RETRY_INTERVAL_MS = 125;
    private static final int MAX_BUSY_RETRIES = 40;
    private static final String ACTION = "Suggest an opener";
    private final JButton suggest = new JButton(ACTION);
    private final JTextField text = new JTextField(QUESTION_COLUMNS);
    private final IcebreakerController controller;
    private final String viewer;
    private final Runnable refresh;
    private final Executor worker;
    private String peer;
    private long revision;
    private boolean pending;

    OpenerPanel(IcebreakerController controller, String viewer, Runnable refresh, Executor worker) {
        super(new BorderLayout(0, CampusStyle.TIGHT));
        this.controller = controller;
        this.viewer = viewer;
        this.refresh = refresh;
        this.worker = worker;
        text.setName("icebreaker");
        text.setEditable(false);
        text.getAccessibleContext().setAccessibleName("Suggested opening question");
        text.setToolTipText("Select and copy this question to use in Messages.");
        suggest.setToolTipText("Suggest a question to use if you both match.");
        suggest.addActionListener(event -> request());
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                showFor(null);
            }
        });
        setOpaque(false);
        CampusStyle.tonal(suggest);
        suggest.setIcon(new CampusIcon(CampusIcon.Shape.SPARK, CampusStyle.BODY));
        // The question keeps the full row so it stays readable; the button sits on its own line below.
        add(text, BorderLayout.CENTER);
        final JPanel action = new JPanel(new BorderLayout());
        action.setOpaque(false);
        action.add(suggest, BorderLayout.WEST);
        add(action, BorderLayout.SOUTH);
    }

    void showFor(String currentPeer) {
        if (!pending || currentPeer == null || !currentPeer.equals(peer)) {
            revision++;
            pending = false;
            peer = currentPeer;
            text.setText("");
            suggest.setText(ACTION);
            suggest.setEnabled(peer != null);
        }
    }

    private void request() {
        pending = true;
        final long requested = revision;
        final String selected = peer;
        suggest.setEnabled(false);
        suggest.setText("Finding a question...");
        CompletableFuture.supplyAsync(() -> controller.prepare(viewer, selected), worker)
                .whenCompleteAsync((answer, error) -> prepared(requested, answer, error), SwingUtilities::invokeLater);
    }

    private void prepared(long requested, Supplier<Optional<String>> answer, Throwable error) {
        if (error == null) {
            display(answer, requested, MAX_BUSY_RETRIES);
        }
        else if (isShowing() && requested == revision) {
            if (error.getCause() instanceof IllegalArgumentException) {
                pending = false;
                refresh.run();
            }
            else {
                retry();
            }
        }
    }

    private void display(Supplier<Optional<String>> answer, long requested, int retriesLeft) {
        if (isShowing() && requested == revision) {
            try {
                final Optional<String> question = answer.get();
                if (question.isPresent()) {
                    text.setText(question.get());
                    text.setCaretPosition(0);
                    pending = false;
                    suggest.setText(ACTION);
                }
                else if (retriesLeft > 0) {
                    final Timer retryRead = new Timer(RETRY_INTERVAL_MS,
                            event -> display(answer, requested, retriesLeft - 1));
                    retryRead.setRepeats(false);
                    retryRead.start();
                }
                else {
                    retry();
                }
            }
            catch (IllegalArgumentException ex) {
                pending = false;
                refresh.run();
            }
            catch (IllegalStateException ex) {
                retry();
            }
        }
    }

    private void retry() {
        pending = false;
        suggest.setText(ACTION);
        text.setText("Could not load a question. Please try again.");
        suggest.setEnabled(true);
    }
}
