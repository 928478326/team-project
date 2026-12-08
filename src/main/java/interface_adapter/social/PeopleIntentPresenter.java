package interface_adapter.social;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.discover_people.DiscoveryInputBoundary;
import use_case.discover_people.RecommendedPerson;
import use_case.intent_ranking.IntentOption;
import use_case.intent_ranking.TwoStageRanking.Surface;

/** Rates public bios and goals outside the discovery transaction, then checks the current eligible roster. */
public final class PeopleIntentPresenter {
    private final SessionViewModel session;
    private final DiscoveryInputBoundary discovery;
    private final IntentRefinement refinement;

    public PeopleIntentPresenter(SessionViewModel session, DiscoveryInputBoundary discovery,
            IntentRefinement refinement) {
        this.session = session;
        this.discovery = discovery;
        this.refinement = refinement;
    }

    /**
     * Delivers current public summaries for a still-active list request.
     * @param display receives the completed list on the event thread
     */
    public void refine(Consumer<List<PersonRow>> display) {
        final String actor = session.getState().getUserId();
        refinement.submit(actor, (ranking, intent) -> {
            final var options = discovery.recommendations(actor).stream().map(PersonRow::new).map(PersonRow::option)
                    .collect(Collectors.toList());
            final var order = ranking.refine(Surface.PEOPLE, intent, options).orElse(options);
            return Optional.of(reconcile(order, discovery.recommendations(actor)));
        }, display);
    }

    private static List<PersonRow> reconcile(List<IntentOption<PersonRow>> order, List<RecommendedPerson> fresh) {
        final Map<String, RecommendedPerson> eligible = fresh.stream()
                .collect(Collectors.toMap(RecommendedPerson::getId, Function.identity()));
        final List<PersonRow> refined = new ArrayList<>();
        for (IntentOption<PersonRow> option : order) {
            final PersonRow row = option.getItem();
            final RecommendedPerson current = eligible.get(row.getId());
            if (current != null && row.stillMatches(current)) {
                refined.add(new PersonRow(current, option.getReason()));
            }
        }
        if (refined.size() != fresh.size()) {
            refined.clear();
            fresh.forEach(person -> refined.add(new PersonRow(person)));
        }
        return List.copyOf(refined);
    }
}
