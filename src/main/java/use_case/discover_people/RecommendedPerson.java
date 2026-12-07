package use_case.discover_people;

/** Public summary of an eligible person in recommendation order. */
public final class RecommendedPerson {
    private final String id;
    private final String name;
    private final String bio;
    private final String sharedInterest;

    public RecommendedPerson(String id, String name, String bio, String sharedInterest) {
        this.id = id;
        this.name = name;
        this.bio = bio;
        this.sharedInterest = sharedInterest;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBio() {
        return bio;
    }

    public String getSharedInterest() {
        return sharedInterest;
    }
}
