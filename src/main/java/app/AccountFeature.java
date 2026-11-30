package app;

import javax.swing.JPanel;

import entity.CommonUserFactory;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import interface_adapter.account.AccountViewModel;
import interface_adapter.account.LoginController;
import interface_adapter.account.LoginPresenter;
import interface_adapter.account.LogoutController;
import interface_adapter.account.LogoutPresenter;
import interface_adapter.account.SignupController;
import interface_adapter.account.SignupPresenter;
import use_case.login.LoginInteractor;
import use_case.logout.LogoutInteractor;
import use_case.signup.SignupInteractor;
import view.AccountView;
import view.MainShellView;

/** Assembles the Account screen and its use cases. */
final class AccountFeature {
    private final AccountViewModel accountViewModel;
    private final AccountView accountView;

    AccountFeature(JPanel rootCardPanel) {
        accountViewModel = new AccountViewModel();
        accountView = new AccountView(accountViewModel);
        rootCardPanel.add(accountView, accountView.getViewName());
    }

    void wire(DataAccessBundle dataAccessBundle, SessionViewModel sessionViewModel,
            ViewManagerModel viewManagerModel, MainShellView mainShellView) {
        final var signupPresenter = new SignupPresenter(accountViewModel, sessionViewModel, viewManagerModel);
        final var signupInteractor = new SignupInteractor(
                dataAccessBundle.signupDataAccess(),
                signupPresenter,
                new CommonUserFactory(),
                dataAccessBundle.passwordHasher());
        accountView.setSignupController(new SignupController(signupInteractor));
        final var loginPresenter = new LoginPresenter(accountViewModel, sessionViewModel, viewManagerModel);
        final var loginInteractor = new LoginInteractor(
                dataAccessBundle.loginDataAccess(),
                loginPresenter,
                dataAccessBundle.passwordHasher());
        accountView.setLoginController(new LoginController(loginInteractor));
        final var logoutPresenter = new LogoutPresenter(accountViewModel, sessionViewModel, viewManagerModel);
        final var logoutInteractor = new LogoutInteractor(logoutPresenter);
        mainShellView.setLogoutController(new LogoutController(logoutInteractor));
    }
}
