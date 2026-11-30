package view;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.SocialController;

/** Hosts onboarding, photo introductions and messages inside the signed-in shell. */
public final class PeopleView extends JPanel {
    public static final String KEY = "people";
    private final MainShellView shell;
    private final SessionViewModel session;
    private final SocialController controller;
    private String owner = "";
    private DiscoveryPanel discovery;

    public PeopleView(MainShellView shell, SessionViewModel session, SocialController controller,
            DiscoveryPresenter presenter) {
        super(new BorderLayout());
        this.shell = shell;
        this.session = session;
        this.controller = controller;
        presenter.addPropertyChangeListener(event -> discovery.display(presenter.getState()));
        shell.addFeatureTab(KEY, "People & Messages", this, () -> { });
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
        final var user = session.getState();
        if (!user.isLoggedIn()) {
            owner = "";
            removeAll();
            discovery = null;
            shell.restrictTo(null);
        }
        else if (!owner.equals(user.getUserId())) {
            owner = user.getUserId();
            enterOrRegister();
        }
    }

    private void enterOrRegister() {
        try {
            if (controller.mine().getVisibility().isEmpty()) {
                shell.restrictTo(KEY);
                showForm(true);
            }
            else {
                startRound();
            }
        }
        catch (IllegalStateException ex) {
            shell.restrictTo(KEY);
            removeAll();
            add(new JLabel(ex.getMessage()), BorderLayout.CENTER);
            final JButton retry = new JButton("Retry loading profile");
            retry.addActionListener(event -> enterOrRegister());
            add(retry, BorderLayout.SOUTH);
            redraw();
        }
    }

    private void showForm(boolean required) {
        removeAll();
        add(new QuestionnairePanel(controller, () -> saved(required)));
        redraw();
    }

    private void saved(boolean required) {
        if (required) {
            startRound();
        }
        else {
            if (!controller.mine().isMatching()) {
                discovery.display(List.of());
            }
            showHome();
        }
    }

    private void startRound() {
        discovery = new DiscoveryPanel(controller);
        final List<String> batch = controller.enter();
        showHome();
        shell.restrictTo(null);
        if (!batch.isEmpty()) {
            shell.showTab(KEY);
        }
    }

    private void showHome() {
        removeAll();
        final JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Introductions", discovery);
        tabs.addTab("Messages", new InboxPanel(controller));
        add(tabs);
        final JButton edit = new JButton("Edit matching profile");
        edit.addActionListener(event -> showForm(false));
        add(edit, BorderLayout.NORTH);
        redraw();
    }

    private void redraw() {
        revalidate();
        repaint();
    }
}
