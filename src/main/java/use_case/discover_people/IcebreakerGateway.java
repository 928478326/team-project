package use_case.discover_people;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import entity.DiscoverySignals;
import entity.MeetupFeedback.Focus;

/** Selects among a fixed vocabulary of public conversation topics. */
public interface IcebreakerGateway {
    /**
     * Chooses one topic for the current introduction.
     * @param eligible public topic identifiers supported by this card
     * @return selected topic, or empty when the service is unavailable
     */
    Optional<Topic> select(List<Topic> eligible);

    /** Allowlisted external identifiers with their local, student-facing questions. */
    enum Topic {
        SHARED_COURSE(Focus.MAJOR_OR_COURSES, "Which topic would you like to study together?"),
        SHARED_INTERESTS(Focus.INTERESTS, "What have you been enjoying outside class lately?"),
        SHARED_FORMAT(Focus.ACTIVITY_STYLE, "What kind of meetup would you enjoy?"),
        OVERLAPPING_TIME(Focus.AVAILABILITY, "When would you like to meet up?"),
        GENERAL(Focus.NO_PREFERENCE, "What would you like to do together on campus?");

        private final Focus focus;
        private final String question;

        Topic(Focus focus, String question) {
            this.focus = focus;
            this.question = question;
        }

        /**
         * Returns verified topic categories for the two current profiles.
         * @param viewer requesting student's signals
         * @param peer other student's signals
         * @return public topic identifiers in stable fallback order
         */
        public static List<Topic> shared(DiscoverySignals viewer, DiscoverySignals peer) {
            return Arrays.stream(values()).filter(topic -> viewer.matchesFocus(peer, topic.focus))
                    .collect(Collectors.toUnmodifiableList());
        }

        String question() {
            return question;
        }
    }
}
