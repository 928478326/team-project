package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import interface_adapter.account.AccountState;
import interface_adapter.account.AccountViewModel;
import interface_adapter.account.LoginController;
import interface_adapter.account.SignupController;

/**
 * Login &amp; Registration Swing view.
 *
 * <p><b>Owner: Track A (Data Platform &amp; Auth Lead)</b>
 */
public final class AccountView extends JPanel implements PropertyChangeListener {

    private static final int SECTION_GAP = 12;
    private static final int OUTER_MARGIN = 24;
    private static final int FIELD_PADDING = 6;
    private static final String EMPTY_FEEDBACK = " ";
    private static final Color SUCCESS_COLOR = new Color(0, 120, 0);

    private final AccountViewModel viewModel;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextField loginUsernameField = new JTextField(18);
    private final JPasswordField loginPasswordField = new JPasswordField(18);
    private final JTextField signupUsernameField = new JTextField(18);
    private final JPasswordField signupPasswordField = new JPasswordField(18);
    private final JPasswordField signupConfirmField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Log In");
    private final JButton signupButton = new JButton("Create Account");
    private final JLabel feedbackLabel = new JLabel(EMPTY_FEEDBACK);

    private int submittedTab;
    private LoginController loginController;
    private SignupController signupController;

    public AccountView(AccountViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.viewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(SECTION_GAP, SECTION_GAP));
        setBorder(BorderFactory.createEmptyBorder(OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN));

        final JLabel title = new JLabel("CampusBuddy - UofT Student Buddy Finder", JLabel.CENTER);
        title.setText("CampusBuddy");
        title.setIcon(new CampusMark());
        title.setIconTextGap(CampusStyle.GAP);
        title.setForeground(CampusStyle.INK);
        title.setFont(CampusStyle.label("CampusBuddy", CampusStyle.LARGE, true).getFont());
        CampusStyle.select(loginButton, true);
        CampusStyle.select(signupButton, true);
        add(title, BorderLayout.NORTH);

        tabs.addTab("Login", buildLoginPanel());
        tabs.addTab("Sign Up", buildSignupPanel());
        tabs.addChangeListener(event -> feedbackLabel.setText(EMPTY_FEEDBACK));
        add(tabs, BorderLayout.CENTER);

        feedbackLabel.setHorizontalAlignment(JLabel.CENTER);
        add(feedbackLabel, BorderLayout.SOUTH);
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    public void setLoginController(LoginController loginController) {
        this.loginController = loginController;
    }

    public void setSignupController(SignupController signupController) {
        this.signupController = signupController;
    }

    private JPanel buildLoginPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(FIELD_PADDING, FIELD_PADDING, FIELD_PADDING, FIELD_PADDING);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        panel.add(loginUsernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(loginPasswordField, gbc);

        loginButton.addActionListener(
                event -> {
                    if (loginController != null) {
                        final String username = loginUsernameField.getText();
                        final String password = new String(loginPasswordField.getPassword());
                        submit(() -> loginController.execute(username, password));
                    }
                });
        gbc.gridx = 1;
        gbc.gridy = 2;
        panel.add(loginButton, gbc);
        return panel;
    }

    private JPanel buildSignupPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(FIELD_PADDING, FIELD_PADDING, FIELD_PADDING, FIELD_PADDING);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        panel.add(signupUsernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(signupPasswordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Confirm Password:"), gbc);
        gbc.gridx = 1;
        panel.add(signupConfirmField, gbc);

        signupButton.addActionListener(
                event -> {
                    if (signupController != null) {
                        final String username = signupUsernameField.getText();
                        final String password = new String(signupPasswordField.getPassword());
                        final String confirmation = new String(signupConfirmField.getPassword());
                        submit(() -> signupController.execute(username, password, confirmation));
                    }
                });
        gbc.gridx = 1;
        gbc.gridy++;
        panel.add(signupButton, gbc);
        return panel;
    }

    private void submit(Runnable request) {
        submittedTab = tabs.getSelectedIndex();
        loginButton.setEnabled(false);
        signupButton.setEnabled(false);
        CompletableFuture.runAsync(request).whenComplete((unused, error) -> {
            SwingUtilities.invokeLater(() -> {
                loginButton.setEnabled(true);
                signupButton.setEnabled(true);
                if (error != null) {
                    showFormError("Could not complete the request. Please try again.");
                }
            });
        });
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (AccountViewModel.STATE_PROPERTY.equals(evt.getPropertyName())) {
            final AccountState state = (AccountState) evt.getNewValue();
            if (SwingUtilities.isEventDispatchThread()) {
                showFeedback(state);
            }
            else {
                SwingUtilities.invokeLater(() -> showFeedback(state));
            }
        }
    }

    private void showFeedback(AccountState state) {
        if (!state.getErrorMessage().isBlank()) {
            showFormError(state.getErrorMessage());
        }
        else {
            tabs.setSelectedIndex(0);
            loginUsernameField.setText("");
            signupUsernameField.setText("");
            loginPasswordField.setText("");
            signupPasswordField.setText("");
            signupConfirmField.setText("");
            feedbackLabel.setForeground(SUCCESS_COLOR);
            if (state.getStatusMessage().isEmpty()) {
                feedbackLabel.setText(EMPTY_FEEDBACK);
            }
            else {
                feedbackLabel.setText(state.getStatusMessage());
            }
        }
    }

    private void showFormError(String message) {
        if (tabs.getSelectedIndex() == submittedTab) {
            feedbackLabel.setForeground(Color.RED);
            feedbackLabel.setText(message);
        }
    }
}
