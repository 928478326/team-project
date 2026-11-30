package interface_adapter.account;

import java.util.Objects;

/**
 * Mutable UI state for the Account (Login / Signup) screen.
 *
 * <p><b>Owner: Track A (Data Platform &amp; Auth Lead)</b>
 */
public final class AccountState {

    private String loginUsername = "";
    private String signupUsername = "";
    private String statusMessage = "";
    private String errorMessage = "";

    public String getLoginUsername() {
        return loginUsername;
    }

    public void setLoginUsername(String loginUsername) {
        this.loginUsername = Objects.toString(loginUsername, "");
    }

    public String getSignupUsername() {
        return signupUsername;
    }

    public void setSignupUsername(String signupUsername) {
        this.signupUsername = Objects.toString(signupUsername, "");
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = Objects.toString(statusMessage, "");
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = Objects.toString(errorMessage, "");
    }
}
