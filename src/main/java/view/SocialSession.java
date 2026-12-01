package view;

import java.awt.BorderLayout;
import java.awt.event.HierarchyEvent;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.SocialController;

/** Coordinates required registration and one introduction popup per eligible sign-in. */
public final class SocialSession {
    private final MainShellView shell;
    private final SessionViewModel session;
    private final SocialController controller;
    private final JPanel messages = new JPanel(new BorderLayout());
    private final JButton resume = new JButton("Continue introductions");
    private final JLabel introStatus = CampusStyle.label("", CampusStyle.BODY, false);
    private String owner = "";
    private List<String> pending = List.of();
    private DiscoveryDialog popup;

    public SocialSession(MainShellView shell, SessionViewModel session, SocialController controller,
            DiscoveryPresenter presenter) {
        this.shell = shell;
        this.session = session;
        this.controller = controller;
        shell.addFeatureTab("messages", "Messages", messages, null);
        final JPanel introPage = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.PAD);
        introPage.add(CampusStyle.label("Introductions", CampusStyle.LARGE, true), BorderLayout.NORTH);
        final JPanel card = AgendaCards.section("Your introductions", introStatus);
        resume.addActionListener(event -> showPending());
        card.add(AgendaCards.actions(resume,
                CampusStyle.button("Open messages", () -> shell.showTab(CampusRoute.MESSAGES.key()), false)),
                BorderLayout.SOUTH);
        final JPanel body = CampusStyle.panel(CampusStyle.PAPER, 0);
        body.add(card, BorderLayout.NORTH);
        introPage.add(body, BorderLayout.CENTER);
        shell.addFeatureTab(CampusRoute.INTRO.key(), "Introductions", introPage, this::updateIntroductions);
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
                shell.setRegistration(new QuestionnairePanel(controller, this::finishRegistration));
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

    private void updateIntroductions() {
        resume.setEnabled(!pending.isEmpty());
        if (pending.isEmpty()) {
            introStatus.setText("No introductions waiting. New eligible cards appear at sign-in when matching is on.");
        }
        else {
            introStatus.setText(pending.size() + " introductions left in this round.");
        }
    }

    private void showPending() {
        if (!pending.isEmpty() && shell.isShowing() && owner.equals(session.getState().getUserId())) {
            final String batchOwner = owner;
            final List<String> batch = pending;
            pending = List.of();
            final DiscoveryDialog dialog = new DiscoveryDialog(SwingUtilities.getWindowAncestor(shell), controller);
            popup = dialog;
            try {
                dialog.showBatch(batch);
            }
            finally {
                dialog.dispose();
                if (popup == dialog) {
                    if (batchOwner.equals(session.getState().getUserId())) {
                        pending = dialog.remainingCards();
                    }
                    popup = null;
                }
            }
        }
        updateIntroductions();
    }
}
