package view;

import java.awt.BorderLayout;
import java.awt.event.HierarchyEvent;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.SocialController;

/** Coordinates required registration and one introduction popup per eligible sign-in. */
public final class SocialSession {
    private final MainShellView shell;
    private final SessionViewModel session;
    private final SocialController controller;
    private final IcebreakerController openers;
    private final VisibleImpressionController impressions;
    private final JPanel messages = new JPanel(new BorderLayout());
    private String owner = "";
    private List<String> pending = List.of();
    private DiscoveryDialog popup;

    public SocialSession(MainShellView shell, SessionViewModel session, SocialController controller,
            DiscoveryPresenter presenter, VisibleImpressionController impressions, IcebreakerController openers) {
        this.openers = openers;
        this.impressions = impressions;
        this.shell = shell;
        this.session = session;
        this.controller = controller;
        shell.addFeatureTab("messages", "Messages", messages, null);
        presenter.addPropertyChangeListener(event -> {
            pending = presenter.getState();
            SwingUtilities.invokeLater(this::showPending);
        });
        shell.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && shell.isShowing()) {
                SwingUtilities.invokeLater(this::showPending);
            }
        });
        session.addPropertyChangeListener(event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                sessionChanged();
            }
            else {
                SwingUtilities.invokeLater(this::sessionChanged);
            }
        });
    }

    private void sessionChanged() {
        final String id = session.getState().getUserId();
        if (!owner.equals(id)) {
            owner = id;
            pending = List.of();
            if (popup != null) {
                popup.dispose();
            }
            messages.removeAll();
            shell.setRegistration(null);
            if (session.getState().isLoggedIn()) {
                messages.add(new InboxPanel(controller));
                enterOrRegister();
            }
            messages.revalidate();
            messages.repaint();
        }
    }

    private void enterOrRegister() {
        try {
            if (controller.mine().getVisibility().isEmpty()) {
                shell.setRegistration(new QuestionnairePanel(controller, form -> finishRegistration()));
            }
            else {
                finishRegistration();
            }
        }
        catch (IllegalStateException ex) {
            final JPanel error = new JPanel();
            error.add(new JLabel(ex.getMessage()));
            final JButton retry = new JButton("Retry loading profile");
            retry.addActionListener(event -> enterOrRegister());
            error.add(retry);
            shell.setRegistration(error);
        }
    }

    private void finishRegistration() {
        controller.enter();
        shell.setRegistration(null);
    }

    private void showPending() {
        if (!pending.isEmpty() && shell.isShowing() && owner.equals(session.getState().getUserId())) {
            final List<String> batch = pending;
            pending = List.of();
            final DiscoveryDialog dialog = new DiscoveryDialog(SwingUtilities.getWindowAncestor(shell), controller,
                    session, impressions, openers);
            popup = dialog;
            try {
                dialog.showBatch(batch);
            }
            finally {
                dialog.dispose();
                if (popup == dialog) {
                    popup = null;
                }
            }
        }
    }
}
