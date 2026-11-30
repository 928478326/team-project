package use_case.logout;

import java.util.Objects;

/**
 * Immutable input data for the Logout use case.
 */
public final class LogoutInputData {

    private final String username;

    public LogoutInputData(String username) {
        this.username = Objects.toString(username, "");
    }

    public String getUsername() {
        return username;
    }
}
