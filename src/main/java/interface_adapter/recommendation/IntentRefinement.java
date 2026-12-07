package interface_adapter.recommendation;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

import interface_adapter.SessionViewModel;
import use_case.intent_ranking.IntentOption;
import use_case.intent_ranking.TwoStageRanking;
import use_case.intent_ranking.TwoStageRanking.Surface;

/** Runs the optional second stage after local delivery and discards superseded session intents. */
public final class IntentRefinement {
    private final SessionViewModel session;
    private final TwoStageRanking ranking;
    private final Executor worker;
    private final Executor display;

    public IntentRefinement(SessionViewModel session, TwoStageRanking ranking, Executor worker, Executor display) {
        this.session = session;
        this.ranking = ranking;
        this.worker = worker;
        this.display = display;
    }

    /**
     * Delivers a successful refinement on the UI executor for the same signed-in session and intent.
     * @param <T> local row type
     * @param actor owner of the first-stage result
     * @param surface recommendation list
     * @param candidates rule-sorted eligible snapshot
     * @param receive UI callback for the originating request
     */
    public <T> void submit(String actor, Surface surface, Supplier<List<IntentOption<T>>> candidates,
            Consumer<List<IntentOption<T>>> receive) {
        submit(actor, (policy, intent) -> policy.refine(surface, intent, candidates.get()), receive);
    }

    /**
     * Runs a refinement with any final data recheck before UI delivery.
     * @param <T> result type
     * @param actor signed-in owner
     * @param task worker operation
     * @param receive UI callback
     */
    public <T> void submit(String actor, BiFunction<TwoStageRanking, String, Optional<T>> task, Consumer<T> receive) {
        final long revision = session.getIntentRevision();
        final String intent = session.intentFor(actor);
        if (!intent.isBlank()) {
            CompletableFuture.supplyAsync(() -> {
                Optional<T> result = Optional.empty();
                if (session.getIntentRevision() == revision) {
                    result = task.apply(ranking, intent);
                }
                return result;
            }, worker)
                    .thenAcceptAsync(result -> {
                        if (session.getIntentRevision() == revision && session.intentFor(actor).equals(intent)) {
                            result.ifPresent(receive);
                        }
                    }, display);
        }
    }
}
