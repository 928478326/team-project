package interface_adapter;

/**
 * Shared observable ViewModel holding the currently authenticated user's session metadata.
 */
public final class SessionViewModel extends ViewModel<SessionState> {

    public static final String SESSION_VIEW_NAME = "session";

    public static final int INTENT_LIMIT = 300;
    private String intent = "";
    private long intentRevision;

    public SessionViewModel() {
        super(SESSION_VIEW_NAME);
        setState(SessionState.loggedOut());
    }

    @Override
    public synchronized void setState(SessionState state) {
        if (getState() == null || !getState().getUserId().equals(state.getUserId())) {
            intent = "";
            intentRevision++;
        }
        super.setState(state);
    }

    /**
     * Applies a goal to the current sign-in.
     * @param value optional free-text goal
     * @throws IllegalArgumentException if the submitted goal exceeds the display limit
     */
    public synchronized void setRecommendationIntent(String value) {
        final String text = value.strip();
        if (text.length() > INTENT_LIMIT) {
            throw new IllegalArgumentException("Use at most " + INTENT_LIMIT + " characters.");
        }
        if (getState().isLoggedIn()) {
            intent = text;
            intentRevision++;
        }
    }

    /**
     * Reads the goal only for the active account.
     * @param actor account that owns the recommendation request
     * @return submitted goal for this session
     */
    public synchronized String intentFor(String actor) {
        String value = "";
        if (getState().getUserId().equals(actor)) {
            value = intent;
        }
        return value;
    }

    public synchronized long getIntentRevision() {
        return intentRevision;
    }
}
