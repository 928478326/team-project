package use_case.discover_people;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import use_case.discover_people.IcebreakerGateway.Topic;

/** Selects a question outside the storage transaction and validates it again before display. */
public final class IcebreakerInteractor implements IcebreakerInputBoundary {
    private final IcebreakerGateway gateway;
    private final BiFunction<String, String, List<Topic>> topicsForOffer;

    public IcebreakerInteractor(IcebreakerGateway gateway, BiFunction<String, String, List<Topic>> topicsForOffer) {
        this.gateway = gateway;
        this.topicsForOffer = topicsForOffer;
    }

    @Override
    public Supplier<String> prepare(String viewer, String peer) {
        final List<Topic> topics = List.copyOf(topicsForOffer.apply(viewer, peer));
        Topic selected = Topic.GENERAL;
        if (!topics.isEmpty()) {
            final List<Topic> options = new ArrayList<>(topics);
            options.add(Topic.GENERAL);
            selected = gateway.select(List.copyOf(options)).filter(options::contains).orElse(topics.get(0));
        }
        final String question = selected.question();
        return () -> {
            if (!topics.equals(topicsForOffer.apply(viewer, peer))) {
                throw new IllegalArgumentException("This introduction has changed.");
            }
            return question;
        };
    }
}
