package data_access.social;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;
import use_case.recommendation_history.BehaviorHistoryGateway;
import use_case.recommendation_history.QualifiedViewGateway;

/** Reads an account's activity snapshot and records qualified visits atomically. */
public final class BehaviorHistoryStore implements BehaviorHistoryGateway, QualifiedViewGateway {
    private final SocialTransactions transactions;

    public BehaviorHistoryStore(SocialTransactions transactions) {
        this.transactions = Objects.requireNonNull(transactions);
    }

    @Override
    public List<ActivityEvidence> history(String actor, Instant asOf) {
        return transactions.transact(false, rows -> rows.activityHistory(actor, asOf));
    }

    @Override
    public void recordView(String actor, ActivityEvidence view) {
        final Kind kind = view.getKind();
        if (kind != Kind.EVENT_VIEW && kind != Kind.COMMUNITY_VIEW) {
            throw new IllegalArgumentException("Only qualified event and community views can be recorded.");
        }
        final LocalDate day = view.getTorontoDate();
        transactions.transact(true, rows -> {
            rows.recordView(actor, view, day);
            return null;
        });
    }
}
