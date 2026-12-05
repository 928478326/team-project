package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Container;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.AccountViewModel;
import interface_adapter.account.LogoutPresenter;
import interface_adapter.account.SignupController;
import interface_adapter.account.SignupPresenter;
import use_case.logout.LogoutOutputData;

class AccountViewTest {
    private final AccountViewModel model = new AccountViewModel();
    private AccountView view;
    private JTabbedPane tabs;
    private JLabel feedback;

    @BeforeEach
    void openAccountView() throws Exception {
        onEdt(() -> {
            view = new AccountView(model);
            tabs = find(view, JTabbedPane.class, pane -> true);
            feedback = find(view, JLabel.class, label -> label.getText().isBlank());
            return null;
        });
    }

    @Test
    void logoutReturnsToLoginWithBothUsernamesCleared() throws Exception {
        final JTextField login = onEdt(() -> enterUsername("Login", "maple"));
        final JTextField signup = onEdt(() -> enterUsername("Sign Up", "Maple"));
        final LogoutPresenter logout = new LogoutPresenter(model, new SessionViewModel(), new ViewManagerModel());
        onEdt(() -> {
            logout.prepareSuccessView(new LogoutOutputData("maple"));
            assertEquals(tabs.indexOfTab("Login"), tabs.getSelectedIndex());
            assertTrue(login.getText().isEmpty());
            assertTrue(signup.getText().isEmpty());
            assertEquals("Logged out from maple.", feedback.getText());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void signupErrorStaysOffLoginWhenSwitchingBeforeOrAfterTheResponse(boolean switchBeforeResponse)
            throws Exception {
        final SignupPresenter presenter = new SignupPresenter(model, new SessionViewModel(), new ViewManagerModel());
        final String error = "The passwords do not match.";
        final JButton submit = onEdt(() -> {
            tabs.setSelectedIndex(tabs.indexOfTab("Sign Up"));
            view.setSignupController(new SignupController(input -> presenter.prepareFailView(error)));
            final JButton button = find(view, JButton.class, item -> "Create Account".equals(item.getText()));
            button.doClick();
            if (switchBeforeResponse) {
                tabs.setSelectedIndex(tabs.indexOfTab("Login"));
            }
            return button;
        });
        awaitControl(submit::isEnabled);
        onEdt(() -> {
            if (!switchBeforeResponse) {
                assertEquals(error, feedback.getText());
                tabs.setSelectedIndex(tabs.indexOfTab("Login"));
            }
            assertTrue(feedback.getText().isBlank(), "Login still displays the signup error");
            return null;
        });
    }

    private JTextField enterUsername(String tab, String username) {
        tabs.setSelectedIndex(tabs.indexOfTab(tab));
        final Container form = (Container) tabs.getSelectedComponent();
        final JTextField field = find(form, JTextField.class, item -> !(item instanceof JPasswordField));
        field.setText(username);
        return field;
    }
}
