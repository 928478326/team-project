package use_case.recommendation_history;

import java.util.Set;

import entity.MatchFactors;

/** Verified topics and feature values for one candidate already eligible for this particular surface. */
public final class CandidateInput {
    private final Set<String> topics;
    private final MatchFactors factors;

    public CandidateInput(Set<String> topics, double interests, double courses, double availability, double style,
            boolean matchesPriority) {
        this(topics, new MatchFactors(interests, courses, availability, style, matchesPriority));
    }

    public CandidateInput(Set<String> topics, MatchFactors factors) {
        this.topics = Set.copyOf(topics);
        this.factors = factors;
    }

    Set<String> getTopics() {
        return topics;
    }

    MatchFactors getFactors() {
        return factors;
    }
}
