package use_case.recommendation_history;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import entity.TopicAffinity;

/** Loads history once and ranks the eligible pool with no dependency on its screen or storage technology. */
public final class RankCandidatesInteractor implements RankCandidatesInputBoundary {
    private final BehaviorHistoryGateway store;
    private final Clock clock;
    private final RankCandidatesOutputBoundary output;

    public RankCandidatesInteractor(BehaviorHistoryGateway store, Clock clock, RankCandidatesOutputBoundary output) {
        this.store = store;
        this.clock = clock;
        this.output = output;
    }

    @Override
    public void execute(String actor, Map<String, CandidateInput> eligible) {
        if (actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("Sign in to rank personal recommendations.");
        }
        final Instant now = clock.instant();
        final TopicAffinity affinity = new TopicAffinity(store.history(actor, now), now);
        final List<RankedCandidate> result = new ArrayList<>();
        eligible.forEach((id, input) -> {
            final double history = affinity.historyPoints(input.getTopics());
            result.add(new RankedCandidate(id, input.getFactors().withHistory(history),
                    history > TopicAffinity.NEUTRAL_POINTS));
        });
        result.sort(Comparator.comparingDouble(RankedCandidate::getPoints).reversed()
                .thenComparing(RankedCandidate::getId));
        output.present(List.copyOf(result));
    }
}
