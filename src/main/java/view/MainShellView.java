package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.LogoutController;

/** Routes shared and contextual navigation to the same feature panel and refresh callback. */
public final class MainShellView extends JPanel implements PropertyChangeListener {
    private final SessionViewModel session;
    private final CardLayout layout = new CardLayout();
    private final JPanel content = new JPanel(layout);
    private final Map<String, Runnable> callbacks = new LinkedHashMap<>();
    private final CampusNavigation navigation;
    private LogoutController logout;
    private String active;
    private JPanel registration;

    public MainShellView(SessionViewModel sessionViewModel) {
        super(new BorderLayout());
        session = Objects.requireNonNull(sessionViewModel);
        navigation = new CampusNavigation(this::showTab, () -> {
            if (logout != null) {
                logout.execute(session.getState().getUsername());
            }
        });
        add(navigation, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        session.addPropertyChangeListener(this);
    }

    public String getViewName() {
        return ViewManagerModel.MAIN_SHELL_VIEW;
    }

    public void setLogoutController(LogoutController controller) {
        logout = controller;
    }

    /**
     * Registers one screen reachable through navigation.
     * @param key route key
     * @param label accessible name
     * @param panel feature view
     * @param refresh reload action on entry
     */
    public void addFeatureTab(String key, String label, JPanel panel, Runnable refresh) {
        panel.getAccessibleContext().setAccessibleName(label);
        content.add(panel, key);
        callbacks.put(key, Objects.requireNonNullElse(refresh, () -> { }));
        navigation.register(key, label);
        if (active == null || CampusRoute.TODAY.key().equals(key)) {
            active = key;
            layout.show(content, key);
        }
        updateNavigation();
    }

    /**
     * Shows an available destination and refreshes it for the current account.
     * @param key route key
     */
    public void showTab(String key) {
        if (registration == null && callbacks.containsKey(key)) {
            active = key;
            layout.show(content, active);
            updateNavigation();
            if (session.getState().isLoggedIn()) {
                callbacks.get(active).run();
            }
        }
    }

    /**
     * Locks navigation during required registration.
     * @param form active form or null when registration is complete
     */
    public void setRegistration(JPanel form) {
        final boolean completing = registration != null;
        if (completing) {
            content.remove(registration);
        }
        registration = form;
        if (form != null) {
            content.add(form, "registration");
            layout.show(content, "registration");
        }
        else if (active != null) {
            layout.show(content, active);
            if (completing && session.getState().isLoggedIn()) {
                callbacks.get(active).run();
            }
        }
        updateNavigation();
        content.revalidate();
        content.repaint();
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        final Runnable refresh = () -> {
            if (callbacks.containsKey(CampusRoute.TODAY.key())) {
                active = CampusRoute.TODAY.key();
            }
            if (active != null) {
                showTab(active);
            }
        };
        SwingUtilities.invokeLater(refresh);
    }

    private void updateNavigation() {
        navigation.update(active, session.getState().getDisplayName(), registration != null);
    }
}
