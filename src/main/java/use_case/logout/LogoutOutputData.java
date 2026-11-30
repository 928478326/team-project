package use_case.logout;

import java.util.Objects;

/**
 * Immutable output data for the Logout use case.
 */
public final class LogoutOutputData {

    private final String loggedOutUsername;

    public LogoutOutputData(String loggedOutUsername) {
        this.loggedOutUsername = Objects.toString(loggedOutUsername, "");
    }

    public String getLoggedOutUsername() {
        return loggedOutUsername;
    }
}
