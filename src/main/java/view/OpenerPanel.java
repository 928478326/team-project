package view;

import java.awt.BorderLayout;
import java.awt.event.HierarchyEvent;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import interface_adapter.social.IcebreakerController;

/** Displays an optional suggestion only while the requesting introduction is still on screen. */
final class OpenerPanel extends JPanel {
    private static final int QUESTION_COLUMNS = 36;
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
        super(new BorderLayout());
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
        add(text, BorderLayout.CENTER);
        final JPanel action = new JPanel();
        action.add(suggest);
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
                .whenCompleteAsync((answer, error) -> {
                    if (isShowing() && requested == revision) {
                        pending = false;
                        display(answer, error);
                    }
                }, SwingUtilities::invokeLater);
    }

    private void display(Supplier<String> answer, Throwable error) {
        suggest.setText(ACTION);
        if (error != null && error.getCause() instanceof IllegalArgumentException) {
            refresh.run();
        }
        else if (error != null) {
            retry();
        }
        else {
            try {
                text.setText(answer.get());
                text.setCaretPosition(0);
            }
            catch (IllegalArgumentException ex) {
                refresh.run();
            }
            catch (IllegalStateException ex) {
                retry();
            }
        }
    }

    private void retry() {
        text.setText("Could not load a question. Please try again.");
        suggest.setEnabled(true);
    }
}
