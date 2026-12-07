package data_access.social;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import entity.Event;

/** Samples upcoming public activities so a community name alone cannot produce a semantic rating. */
public final class CommunityActivityEvidence implements Supplier<Map<String, String>> {
    private static final int SAMPLE_SIZE = 3;
    private final Supplier<List<Event>> catalog;
    private final Clock clock;

    public CommunityActivityEvidence(Supplier<List<Event>> catalog, Clock clock) {
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    public Map<String, String> get() {
        final Instant now = clock.instant();
        return catalog.get().stream().filter(event -> event.isOpenAt(now))
                .sorted(Comparator.comparing(Event::getStartsAt).thenComparing(Event::getEventId))
                .collect(Collectors.groupingBy(Event::getCommunityId, Collectors.collectingAndThen(Collectors.toList(),
                        events -> {
                            return events.stream().limit(SAMPLE_SIZE)
                                .map(event -> event.getTitle() + " - " + event.getDescription())
                                .collect(Collectors.joining("\n"));
                        })));
    }
}
