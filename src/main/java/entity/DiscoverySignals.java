package entity;

import java.util.Collections;
import java.util.Set;

import entity.MeetupFeedback.Focus;

/** Explicit categories and private meeting constraints used for a pairwise comparison. */
public final class DiscoverySignals {
    private static final int COMPATIBILITY_DIMENSIONS = 4;
    private final Set<String> interests;
    private final Set<String> goals;
    private final Set<String> formats;
    private final Set<String> courses;
    private final String times;
    private final String place;

    public DiscoverySignals(Set<String> categories, String times, String place) {
        this(categories, Set.of(), Set.of(), Set.of(), times, place);
    }

    public DiscoverySignals(Set<String> interests, Set<String> goals, Set<String> formats, Set<String> courses,
            String times, String place) {
        this.interests = Set.copyOf(interests);
        this.goals = Set.copyOf(goals);
        this.formats = Set.copyOf(formats);
        this.courses = Set.copyOf(courses);
        this.times = times;
        this.place = place;
    }

    /**
     * Measures the share of the viewer's declared interests covered by this candidate.
     * @param other candidate profile
     * @return normalized directional overlap
     */
    public double interestCoverage(DiscoverySignals other) {
        return coverage(interests, other.interests);
    }

    /**
     * Measures shared coursework relative to the viewer's verified enrollments.
     * @param other candidate profile
     * @return normalized directional course overlap
     */
    public double courseCoverage(DiscoverySignals other) {
        return coverage(courses, other.courses);
    }

    private static double coverage(Set<String> declared, Set<String> candidate) {
        return (double) declared.stream().filter(candidate::contains).count() / Math.max(1, declared.size());
    }

    /**
     * Combines preferred formats, goals, location and the viewer's own experience with this buddy.
     * @param other candidate profile
     * @param positive time-decayed strength of the viewer's own positive answer
     * @return normalized meeting compatibility
     */
    public double compatibility(DiscoverySignals other, double positive) {
        double sum = coverage(formats, other.formats) + coverage(goals, other.goals);
        if (!place.isBlank() && place.equalsIgnoreCase(other.place)) {
            sum++;
        }
        return (sum + positive) / COMPATIBILITY_DIMENSIONS;
    }

    /**
     * Supplies this viewer's verified evidence to the common recommendation score.
     * @param other candidate's current signals
     * @param focus viewer's latest explicit matching priority
     * @param positive viewer's own positive prior experience with this person
     * @return normalized factors for this direction of the introduction
     */
    public MatchFactors match(DiscoverySignals other, Focus focus, double positive) {
        double availability = 0;
        if (matchesFocus(other, Focus.AVAILABILITY)) {
            availability = 1;
        }
        return new MatchFactors(interestCoverage(other), courseCoverage(other), availability,
                compatibility(other, positive), matchesFocus(other, focus));
    }

    public Set<String> getInterests() {
        return interests;
    }

    /**
     * Checks the chosen focus against the two current profiles.
     * @param other candidate profile
     * @param focus most recently selected structured priority
     * @return whether the pair has evidence for that dimension
     */
    public boolean matchesFocus(DiscoverySignals other, Focus focus) {
        boolean shared = false;
        if (focus == Focus.INTERESTS) {
            shared = !Collections.disjoint(interests, other.interests);
        }
        else if (focus == Focus.AVAILABILITY) {
            shared = WeeklyTimes.overlap(times, other.times);
        }
        else if (focus == Focus.ACTIVITY_STYLE) {
            shared = !Collections.disjoint(formats, other.formats);
        }
        else if (focus == Focus.MAJOR_OR_COURSES) {
            shared = !Collections.disjoint(courses, other.courses);
        }
        return shared;
    }
}
