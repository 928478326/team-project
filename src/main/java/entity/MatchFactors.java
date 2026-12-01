package entity;

/** Converts normalized profile overlap, survey focus and personal history into a score out of 100. */
public final class MatchFactors {
    private static final double FEATURE_WEIGHT = 20;
    private static final double STYLE_WEIGHT = 10;
    private static final double PRIORITY_WEIGHT = 10;
    private final double profilePoints;

    public MatchFactors(double interests, double courses, double availability, double style, boolean matchesPriority) {
        double points = FEATURE_WEIGHT * (bounded(interests, 1) + bounded(courses, 1) + bounded(availability, 1))
                + STYLE_WEIGHT * bounded(style, 1);
        if (matchesPriority) {
            points += PRIORITY_WEIGHT;
        }
        profilePoints = points;
    }

    /**
     * Combines the current profile and survey evidence with the candidate's history component.
     * @param historyPoints bounded score for the viewer's own history
     * @return points out of 100
     */
    public double withHistory(double historyPoints) {
        return profilePoints + bounded(historyPoints, FEATURE_WEIGHT);
    }

    private static double bounded(double value, double maximum) {
        if (!Double.isFinite(value) || value < 0 || value > maximum) {
            throw new IllegalArgumentException("Recommendation evidence is outside its score range.");
        }
        return value;
    }
}
