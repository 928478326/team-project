package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.KeyboardFocusManager;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.LogoutController;

/** Routes shared and contextual navigation to the same feature panel and refresh callback. */
public final class MainShellView extends JPanel implements PropertyChangeListener {
    private static final String PREVIOUS_FOCUS = "previousFocus";
    private final SessionViewModel session;
    private final CardLayout layout = new CardLayout();
    private final JPanel content = new JPanel(layout);
    private final Map<String, Runnable> callbacks = new LinkedHashMap<>();
    private final CampusNavigation navigation;
    private final RecommendationIntentBar intentBar;
    private final JPanel todayNotice = new JPanel(new BorderLayout());
    private final Deque<JPanel> details = new ArrayDeque<>();
    private LogoutController logout;
    private String active;
    private String owner = "";
    private JPanel registration;

    public MainShellView(SessionViewModel sessionViewModel) {
        super(new BorderLayout());
        session = Objects.requireNonNull(sessionViewModel);
        navigation = new CampusNavigation(this::showTab, () -> {
            if (logout != null) {
                logout.execute(session.getState().getUsername());
            }
        });
        final JPanel header = new JPanel(new BorderLayout());
        header.add(navigation.contextLinks(), BorderLayout.NORTH);
        intentBar = new RecommendationIntentBar(session, () -> showTab(active));
        header.add(intentBar, BorderLayout.CENTER);
        intentBar.setVisible(false);
        header.add(todayNotice, BorderLayout.SOUTH);
        todayNotice.setVisible(false);
        todayNotice.setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAGE, 0,
                CampusStyle.PAGE));
        final JPanel main = new JPanel(new BorderLayout());
        main.add(header, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(navigation, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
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
     * Uses a feature's header button to open its registered destination.
     * @param key route key
     * @param button header action for the route
     */
    public void addHeaderAction(String key, JButton button) {
        navigation.registerHeaderAction(key, button);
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
            clearDetails();
            updateNavigation();
            if (session.getState().isLoggedIn()) {
                callbacks.get(active).run();
            }
        }
    }

    static MainShellView containing(Component component) {
        return (MainShellView) SwingUtilities.getAncestorOfClass(MainShellView.class, component);
    }

    void showDetail(JPanel page, String backLabel) {
        showDetail(page, backLabel, () -> { });
    }

    void showDetail(JPanel page, String backLabel, Runnable restored) {
        if (registration == null && active != null && session.getState().isLoggedIn()) {
            final JPanel screen = CampusStyle.page();
            ((BorderLayout) screen.getLayout()).setVgap(CampusStyle.GAP + 2);
            final var back = CampusStyle.ghost(backLabel, () -> {
                back();
                restored.run();
            });
            back.setIcon(new CampusIcon(CampusIcon.Shape.ARROW_LEFT, CampusStyle.BODY + 2));
            final JPanel leave = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            leave.setOpaque(false);
            leave.setBorder(BorderFactory.createEmptyBorder(0, -CampusStyle.GAP, 0, 0));
            leave.add(back);
            screen.add(leave, BorderLayout.NORTH);
            screen.add(page, BorderLayout.CENTER);
            screen.putClientProperty(PREVIOUS_FOCUS, KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .getFocusOwner());
            details.push(screen);
            content.add(screen, detailKey());
            layout.show(content, detailKey());
            updateNotice();
            back.requestFocusInWindow();
        }
    }

    void back() {
        if (!details.isEmpty()) {
            final JPanel previous = details.pop();
            String next = active;
            if (!details.isEmpty()) {
                next = detailKey();
            }
            layout.show(content, next);
            content.remove(previous);
            updateNotice();
            final Component focus = (Component) previous.getClientProperty(PREVIOUS_FOCUS);
            if (focus != null && focus.isShowing()) {
                focus.requestFocusInWindow();
            }
            content.revalidate();
            content.repaint();
        }
    }

    private String detailKey() {
        return "detail-" + details.size();
    }

    private void clearDetails() {
        while (!details.isEmpty()) {
            content.remove(details.pop());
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
            clearDetails();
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
        if (SwingUtilities.isEventDispatchThread()) {
            refreshSession();
        }
        else {
            SwingUtilities.invokeLater(this::refreshSession);
        }
    }

    private void refreshSession() {
        final String userId = session.getState().getUserId();
        if (owner.equals(userId)) {
            updateNavigation();
        }
        else {
            owner = userId;
            intentBar.clear();
            clearDetails();
            if (callbacks.containsKey(CampusRoute.TODAY.key())) {
                active = CampusRoute.TODAY.key();
            }
            if (active != null) {
                showTab(active);
            }
        }
    }

    void setTodayNotice(JPanel notice) {
        todayNotice.removeAll();
        if (notice != null) {
            todayNotice.add(notice);
        }
        updateNotice();
        todayNotice.revalidate();
        todayNotice.repaint();
    }

    private void updateNotice() {
        final boolean recommend = CampusRoute.TODAY.key().equals(active) || CampusRoute.EVENTS.key().equals(active)
                || CampusRoute.ADD_PEOPLE.key().equals(active);
        intentBar.setVisible(recommend && session.getState().isLoggedIn() && registration == null && details.isEmpty());
        todayNotice.setVisible(CampusRoute.TODAY.key().equals(active) && registration == null
                && details.isEmpty() && todayNotice.getComponentCount() > 0);
    }

    private void updateNavigation() {
        updateNotice();
        navigation.update(active, session.getState().getDisplayName(), registration != null);
    }
}
