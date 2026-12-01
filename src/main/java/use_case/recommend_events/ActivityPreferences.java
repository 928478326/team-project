package use_case.recommend_events;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import entity.DiscoveryPreferences;
import entity.MeetupFeedback.Focus;
import entity.WeeklyTimes;

/** The current student's declared topics, weekly free time and latest explicit survey priority. */
public final class ActivityPreferences {
    private final Set<String> interests;
    private final String weeklyTimes;
    private final Focus focus;
    private final DiscoveryPreferences learned;

    public ActivityPreferences(Set<String> interests, String weeklyTimes, Focus focus, Map<String, Integer> weights) {
        learned = new DiscoveryPreferences(weights);
        this.interests = Set.copyOf(interests);
        this.weeklyTimes = weeklyTimes;
        this.focus = focus;
    }

    /**
     * Verifies the two attributes an event actually publishes.
     * @param community event's topic
     * @param start event's start instant
     * @return match facts suitable for ranking and display
     */
    public Match match(String community, Instant start) {
        final boolean topic = interests.contains(community);
        final boolean time = WeeklyTimes.bonus(weeklyTimes, start) > 0;
        return new Match(topic, time, focus == Focus.INTERESTS && topic || focus == Focus.AVAILABILITY && time,
                learned.score(Set.of(), Set.of(community)));
    }

    /** Match facts for one event. The student's schedule and survey answers stay private. */
    public static final class Match {
        private final boolean interest;
        private final boolean availability;
        private final boolean priority;
        private final int learnedPreference;

        private Match(boolean interest, boolean availability, boolean priority, int learnedPreference) {
            this.learnedPreference = learnedPreference;
            this.interest = interest;
            this.availability = availability;
            this.priority = priority;
        }

        public int getLearnedPreference() {
            return learnedPreference;
        }

        /**
         * Indicates whether the event belongs to a declared interest.
         * @return true for a verified match
         */
        public boolean matchesInterest() {
            return interest;
        }

        /**
         * Indicates whether the event starts within a stated weekly free interval.
         * @return true for a verified match
         */
        public boolean matchesAvailability() {
            return availability;
        }

        /**
         * Indicates whether a verified match supports the latest priority.
         * @return true for a verified match
         */
        public boolean matchesPriority() {
            return priority;
        }
    }
}
