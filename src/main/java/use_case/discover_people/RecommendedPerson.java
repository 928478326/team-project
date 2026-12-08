package use_case.discover_people;

/** Public summary of an eligible person in recommendation order. */
public final class RecommendedPerson {
    private final String id;
    private final String name;
    private final String bio;
    private final String sharedInterest;

    private final String goals;
    private final double points;

    public RecommendedPerson(String id, String name, String bio, String sharedInterest, String goals, double points) {
        this.goals = goals;
        this.points = points;
        this.id = id;
        this.name = name;
        this.bio = bio;
        this.sharedInterest = sharedInterest;
    }

    public String getEvidence() {
        return (goals + "\n" + bio).strip();
    }

    public double getPoints() {
        return points;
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
