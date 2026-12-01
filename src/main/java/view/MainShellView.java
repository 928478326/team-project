package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.LogoutController;

/**
 * Shared post-login navigation shell hosting all feature tabs in a central {@link CardLayout}.
 *
 * <p>Open/Closed by design: feature tabs register via
 * {@link #addFeatureTab(String, String, JPanel, Runnable)} so adding or modifying a feature view
 * does not require editing this shell.
 */
public final class MainShellView extends JPanel implements PropertyChangeListener {
    private static final int GAP = 8;
    private static final int PADDING = 12;
    private static final float TITLE_SIZE = 16f;

    private final SessionViewModel sessionViewModel;
    private final JPanel tabButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 4));
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);
    private final JLabel userLabel = new JLabel("Not signed in");
    private final JButton logoutButton = new JButton("Logout");
    private final Map<String, Runnable> tabRefreshCallbacks = new LinkedHashMap<>();

    private LogoutController logoutController;
    private String activeTabKey;
    private JPanel registration;

    public MainShellView(SessionViewModel sessionViewModel) {
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel, "sessionViewModel must not be null");
        this.sessionViewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout());

        final JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(GAP, PADDING, GAP, PADDING));

        final JLabel titleLabel = new JLabel("CampusBuddy");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, TITLE_SIZE));

        final JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, PADDING, 0));
        leftHeader.add(titleLabel);

        final JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        rightHeader.add(userLabel);
        rightHeader.add(logoutButton);

        headerPanel.add(leftHeader, BorderLayout.CENTER);
        headerPanel.add(rightHeader, BorderLayout.EAST);
        // The tab buttons get a full-width row of their own. Sharing a FlowLayout row with the title
        // made them wrap onto a second line that the header's one-row height then cut off.
        headerPanel.add(tabButtonsPanel, BorderLayout.SOUTH);

        logoutButton.addActionListener(
                event -> {
                    if (logoutController != null) {
                        logoutController.execute(sessionViewModel.getState().getUsername());
                    }
                });

        add(headerPanel, BorderLayout.NORTH);
        add(contentPanel, BorderLayout.CENTER);

        refreshSessionHeader(sessionViewModel.getState());
    }

    public String getViewName() {
        return ViewManagerModel.MAIN_SHELL_VIEW;
    }

    public void setLogoutController(LogoutController logoutController) {
        this.logoutController = logoutController;
    }

    /**
     * Registers a feature panel as a top-level navigation tab (OCP).
     *
     * @param tabKey unique card key
     * @param tabLabel button caption in the navigation bar
     * @param panel feature Swing panel
     * @param onActivated callback invoked when the user switches to this tab (may be null)
     */
    public void addFeatureTab(
            String tabKey, String tabLabel, JPanel panel, Runnable onActivated) {
        Objects.requireNonNull(tabKey, "tabKey must not be null");
        Objects.requireNonNull(tabLabel, "tabLabel must not be null");
        Objects.requireNonNull(panel, "panel must not be null");

        contentPanel.add(panel, tabKey);
        tabRefreshCallbacks.put(tabKey, Objects.requireNonNullElse(onActivated, () -> { }));

        final JButton tabButton = new JButton(tabLabel);
        tabButton.addActionListener(event -> showTab(tabKey));
        tabButtonsPanel.add(tabButton);

        if (activeTabKey == null) {
            activeTabKey = tabKey;
            contentLayout.show(contentPanel, tabKey);
        }
        revalidate();
        repaint();
    }

    /**
     * Activates a registered tab and invokes its refresh callback if signed in.
     *
     * @param tabKey registered tab key
     */
    public void showTab(String tabKey) {
        if (registration == null && tabRefreshCallbacks.containsKey(tabKey)) {
            activeTabKey = tabKey;
            contentLayout.show(contentPanel, tabKey);
            if (sessionViewModel.getState().isLoggedIn()) {
                tabRefreshCallbacks.get(tabKey).run();
            }
        }
    }

    /**
     * Temporarily replaces the active tab while a student completes registration.
     * @param form required form, or null to return to the previously selected tab
     */
    public void setRegistration(JPanel form) {
        if (registration != null) {
            contentPanel.remove(registration);
        }
        registration = form;
        tabButtonsPanel.setVisible(form == null);
        if (form != null) {
            contentPanel.add(form, "registration");
            contentLayout.show(contentPanel, "registration");
        }
        else if (activeTabKey != null) {
            contentLayout.show(contentPanel, activeTabKey);
        }
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (SessionViewModel.STATE_PROPERTY.equals(evt.getPropertyName())) {
            final SessionState sessionState = (SessionState) evt.getNewValue();
            final Runnable updateTask =
                    () -> {
                        refreshSessionHeader(sessionState);
                        if (sessionState != null && sessionState.isLoggedIn() && activeTabKey != null) {
                            tabRefreshCallbacks.get(activeTabKey).run();
                        }
                    };
            if (SwingUtilities.isEventDispatchThread()) {
                updateTask.run();
            }
            else {
                SwingUtilities.invokeLater(updateTask);
            }
        }
    }

    private void refreshSessionHeader(SessionState state) {
        if (state != null && state.isLoggedIn()) {
            userLabel.setText("Logged in: " + state.getDisplayName());
            logoutButton.setEnabled(true);
        }
        else {
            userLabel.setText("Not signed in");
            logoutButton.setEnabled(false);
        }
    }
}
