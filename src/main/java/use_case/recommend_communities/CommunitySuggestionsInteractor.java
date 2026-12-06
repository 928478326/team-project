package use_case.recommend_communities;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import entity.Community;
import entity.MeetupFeedback.Focus;

/** Projects the accessible directory onto the factors a community's topic can establish. */
public final class CommunitySuggestionsInteractor implements CommunitySuggestionsInputBoundary {
    private final CommunityCatalogGateway store;
    private final Clock clock;

    public CommunitySuggestionsInteractor(CommunityCatalogGateway store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    @Override
    public List<CommunitySuggestion> load(String actor) {
        if (actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("Sign in to find communities.");
        }
        final CommunityCatalog catalog = store.read(actor, clock.instant());
        final List<CommunitySuggestion> suggestions = new ArrayList<>();
        for (Community community : catalog.getAccessible()) {
            final String id = community.getCommunityId();
            final boolean interest = catalog.getInterests().contains(id);
            suggestions.add(new CommunitySuggestion(id, community.getName(), interest,
                    interest && catalog.getFocus() == Focus.INTERESTS));
        }
        return List.copyOf(suggestions);
    }
}
