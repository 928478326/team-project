package view;

import java.util.concurrent.CompletableFuture;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import interface_adapter.social.IcebreakerController;

/** Displays a question only while the original card is still on screen. */
final class IntroductionOpener extends JButton {
    private static final String PROMPT = "Suggest an opener";
    private final IcebreakerController controller;
    private String peer = "";
    private long version;

    IntroductionOpener(IcebreakerController controller) {
        super(PROMPT);
        this.controller = controller;
        addActionListener(event -> request());
    }

    void showPeer(String id) {
        version++;
        peer = id;
        setText(PROMPT);
        setEnabled(!id.isEmpty());
    }

    private void request() {
        final long request = version;
        setEnabled(false);
        CompletableFuture.supplyAsync(controller.forPeer(peer)).whenCompleteAsync((question, failure) -> {
            finish(request, question, failure);
        }, SwingUtilities::invokeLater);
    }

    private void finish(long request, String question, Throwable failure) {
        if (version == request && isShowing()) {
            String label = question;
            if (failure != null) {
                label = "Opener unavailable. Try again";
            }
            setText(label);
            setEnabled(true);
        }
    }
}
