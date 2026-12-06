package interface_adapter.class_times;

/** User-owned timetable and latest validation status. */
public final class ClassTimesState {
    private final String userId;
    private final String text;
    private final String message;
    private final boolean error;

    public ClassTimesState(String userId, String text, String message, boolean error) {
        this.userId = userId;
        this.text = text;
        this.message = message;
        this.error = error;
    }

    public String getUserId() {
        return userId;
    }

    public String getText() {
        return text;
    }

    public String getMessage() {
        return message;
    }

    public boolean isError() {
        return error;
    }
}
