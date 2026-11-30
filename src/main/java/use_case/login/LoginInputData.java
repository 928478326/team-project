package use_case.login;

import java.util.Objects;

/**
 * Immutable input data for the Login use case.
 */
public final class LoginInputData {

    private final String username;
    private final String password;

    public LoginInputData(String username, String password) {
        this.username = Objects.toString(username, "");
        this.password = Objects.toString(password, "");
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
