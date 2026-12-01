package use_case.recommend_communities;

/** A browsable community with its verified interest and priority matches. */
public final class CommunitySuggestion {
    private final String id;
    private final String name;
    private final boolean interest;
    private final boolean focus;

    CommunitySuggestion(String id, String name, boolean interest, boolean focus) {
        this.id = id;
        this.name = name;
        this.interest = interest;
        this.focus = focus;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isInterest() {
        return interest;
    }

    /**
     * Reports whether this community verifies the student's most recent explicit survey priority.
     * @return true for a declared topic when the focus is interests
     */
    public boolean matchesFocus() {
        return focus;
    }
}
