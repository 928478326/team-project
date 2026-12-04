package use_case.recommendation_history;

import java.time.Clock;

import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;

/** Timestamps qualified visits at the use-case clock and persists them under the signed-in account. */
public final class RecordViewInteractor implements QualifiedViewInputBoundary {
    private final QualifiedViewGateway store;
    private final Clock clock;

    public RecordViewInteractor(QualifiedViewGateway store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    @Override
    public Runnable eventVisit(String actor, String eventId, String communityId) {
        return command(actor, new ActivityEvidence(Kind.EVENT_VIEW, eventId, communityId, clock.instant()));
    }

    @Override
    public Runnable communityVisit(String actor, String communityId) {
        return command(actor, new ActivityEvidence(Kind.COMMUNITY_VIEW, communityId, communityId, clock.instant()));
    }

    private Runnable command(String actor, ActivityEvidence view) {
        if (actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("Sign in to use personal recommendation history.");
        }
        return () -> store.recordView(actor, view);
    }
}
