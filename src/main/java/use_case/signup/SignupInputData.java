package use_case.signup;

import java.util.Objects;

/**
 * Immutable input data for the Signup use case.
 */
public final class SignupInputData {

    private final String username;
    private final String password;
    private final String confirmPassword;

    public SignupInputData(String username, String password, String confirmPassword) {
        this.username = Objects.toString(username, "");
        this.password = Objects.toString(password, "");
        this.confirmPassword = Objects.toString(confirmPassword, "");
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }
}
