package use_case.suggest_icebreaker;

import java.util.List;
import java.util.Optional;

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
        SHARED_COURSE("Which topic would you like to study together?"),
        SHARED_INTERESTS("What have you been enjoying outside class lately?"),
        SHARED_FORMAT("What kind of meetup would you enjoy?"),
        OVERLAPPING_TIME("When would you like to meet up?"),
        GENERAL("What would you like to do together on campus?");

        private final String question;

        Topic(String question) {
            this.question = question;
        }

        String question() {
            return question;
        }
    }
}
