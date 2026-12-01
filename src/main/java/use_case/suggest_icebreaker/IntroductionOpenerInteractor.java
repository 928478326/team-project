package use_case.suggest_icebreaker;

import java.util.List;

/** Only delivers questions based on evidence that is still current after the provider responds. */
public final class IntroductionOpenerInteractor implements IntroductionOpenerInputBoundary {
    private final OfferedCardTopics topics;
    private final IcebreakerInputBoundary questions;

    public IntroductionOpenerInteractor(OfferedCardTopics topics, IcebreakerInputBoundary questions) {
        this.topics = topics;
        this.questions = questions;
    }

    @Override
    public String suggest(String actor, String peer) {
        final List<String> before = topics.read(actor, peer);
        final String question = questions.suggest(before);
        if (!before.equals(topics.read(actor, peer))) {
            throw new IllegalArgumentException("This introduction has changed.");
        }
        return question;
    }
}
