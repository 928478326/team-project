package use_case.recommendation_history;

/** Ranking output for a single eligible ID. Behavior records stay inside the use case. */
public final class RankedCandidate {
    private final String id;
    private final double points;

    RankedCandidate(String id, double points) {
        this.id = id;
        this.points = points;
    }

    public String getId() {
        return id;
    }

    public double getPoints() {
        return points;
    }
}
