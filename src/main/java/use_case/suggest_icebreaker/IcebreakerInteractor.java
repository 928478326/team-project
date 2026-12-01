package use_case.suggest_icebreaker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import use_case.suggest_icebreaker.IcebreakerGateway.Topic;

/** Restricts the selector to relevant public topics and supplies an offline question. */
public final class IcebreakerInteractor implements IcebreakerInputBoundary {
    private static final Map<String, Topic> PUBLIC_TOPICS = Arrays.stream(Topic.values())
            .filter(topic -> topic != Topic.GENERAL).collect(Collectors.toUnmodifiableMap(Topic::name,
                    Function.identity()));
    private final IcebreakerGateway gateway;

    public IcebreakerInteractor(IcebreakerGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String suggest(List<String> reasonCodes) {
        final List<Topic> eligible = reasonCodes.stream().filter(Objects::nonNull).map(PUBLIC_TOPICS::get)
                .filter(Objects::nonNull).distinct().collect(Collectors.toCollection(ArrayList::new));
        Topic selected = Topic.GENERAL;
        if (!eligible.isEmpty()) {
            eligible.add(Topic.GENERAL);
            selected = gateway.select(List.copyOf(eligible)).filter(eligible::contains).orElse(eligible.get(0));
        }
        return selected.question();
    }
}
