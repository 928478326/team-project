package entity;

import java.util.Collections;
import java.util.Set;

import entity.MeetupFeedback.Focus;

/** Explicit categories and private meeting constraints used for a pairwise comparison. */
public final class DiscoverySignals {
    private final Set<String> interests;
    private final Set<String> formats;
    private final Set<String> courses;
    private final String times;

    public DiscoverySignals(Set<String> interests, Set<String> formats, Set<String> courses, String times) {
        this.interests = Set.copyOf(interests);
        this.formats = Set.copyOf(formats);
        this.courses = Set.copyOf(courses);
        this.times = times;
    }

    int sharedInterests(DiscoverySignals other) {
        return (int) interests.stream().filter(other.interests::contains).count();
    }

    boolean matchesFocus(DiscoverySignals other, Focus focus) {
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
