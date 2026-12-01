package use_case.recommendation_history;

/** Ranking output for a single eligible ID. Behavior records stay inside the use case. */
public final class RankedCandidate {
    private final String id;
    private final double points;
    private final boolean matchesActivityHistory;

    RankedCandidate(String id, double points, boolean matchesActivityHistory) {
        this.id = id;
        this.points = points;
        this.matchesActivityHistory = matchesActivityHistory;
    }

    public String getId() {
        return id;
    }

    public double getPoints() {
        return points;
    }

    /**
     * Indicates whether the student's activity contributed points above the cold-start baseline.
     * @return a reason the presenter may explain to that student
     */
    public boolean matchesActivityHistory() {
        return matchesActivityHistory;
    }
}
