package data_access.social;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.json.JSONObject;

import entity.DiscoverySignals;
import entity.MeetupFeedback.Focus;
import entity.MeetupRanking;
import use_case.discover_people.DiscoveryDataAccessInterface;
import use_case.discover_people.IcebreakerGateway.Topic;
import use_case.discover_people.RecommendedPerson;
import use_case.recommendation_history.BehaviorHistoryGateway;
import use_case.recommendation_history.CandidateInput;
import use_case.recommendation_history.RankedCandidate;

/** Reserves eligible introductions and records mutual decisions in one transaction. */
public final class IntroductionStore implements DiscoveryDataAccessInterface {
    private static final String ROSTER = "roster";
    private static final String SEEN = "shown";
    private static final String ROUND = "round";
    private static final String START = "start";
    private static final String LIKES = "likes";
    private final SocialTransactions transactions;
    private final BuddyRanking ranker;

    public IntroductionStore(SocialTransactions transactions, BuddyRanking ranker) {
        this.ranker = ranker;
        this.transactions = transactions;
    }

    @Override
    public List<RecommendedPerson> recommendations(String actor, Instant now) {
        return transactions.transact(false, rows -> {
            List<RecommendedPerson> result = List.of();
            if (CardStore.matching(rows, actor)) {
                final Set<String> interests = rows.interests(actor);
                result = ranked(rows, actor, now, Set.of()).stream().map(peer -> summary(rows, peer, interests))
                        .collect(Collectors.toUnmodifiableList());
            }
            return result;
        });
    }

    private static RecommendedPerson summary(SocialRows rows, RankedCandidate candidate, Set<String> interests) {
        final String peer = candidate.getId();
        final String shared = rows.interests(peer).stream().filter(interests::contains).sorted().findFirst().orElse("");
        final String goals = String.join(", ", CardStore.list(CardStore.metadata(rows, peer).optJSONArray("goals")));
        return new RecommendedPerson(peer, rows.name(peer), rows.bio(peer), shared, goals, candidate.getPoints());
    }

    @Override
    public List<String> claim(String actor, Instant now, int limit) {
        return transactions.transact(true, rows -> reserve(rows, actor, now, limit));
    }

    private List<String> reserve(SocialRows rows, String actor, Instant now, int limit) {
        List<String> batch = List.of();
        if (CardStore.matching(rows, actor)) {
            final Map<String, Instant> lastShown = new HashMap<>();
            rows.entries(SEEN, actor).forEach((peer, snapshot) -> {
                lastShown.put(peer, Instant.parse(new JSONObject(snapshot).getString(START)));
            });
            batch = ranked(rows, actor, now, rows.entries(LIKES, actor).keySet()).stream()
                    .map(RankedCandidate::getId)
                    .sorted(Comparator.comparing(peer -> lastShown.getOrDefault(peer, Instant.MIN)))
                    .limit(limit).collect(Collectors.toUnmodifiableList());
            final String previous = rows.entry(ROUND, actor, START);
            Instant start = now;
            if (previous != null && !now.isAfter(Instant.parse(previous))) {
                start = Instant.parse(previous).plusNanos(1);
            }
            rows.put(ROUND, actor, START, start.toString());
            final JSONObject snapshot = new JSONObject().put(START, start.toString());
            for (String peer : batch) {
                rows.put(SEEN, actor, peer, snapshot.toString());
            }
        }
        return batch;
    }

    private List<RankedCandidate> ranked(SocialRows rows, String actor, Instant now, Set<String> excluded) {
        final var signals = rows.meetupSignals(actor);
        final var history = new MeetupRanking(actor, signals, now);
        final Focus focus = MeetupRanking.latestFocus(actor, signals, now);
        final var own = CardStore.signals(rows, actor);
        final Map<String, CandidateInput> inputs = new HashMap<>();
        candidates(rows, actor, history, excluded).forEach((peer, other) -> {
            final var factors = own.match(other, focus, history.positiveExperience(peer));
            inputs.put(peer, new CandidateInput(other.getInterests(), factors));
        });
        return ranker.order(actor, now, rows::activityHistory, inputs);
    }

    private static Map<String, DiscoverySignals> candidates(SocialRows rows, String actor, MeetupRanking history,
            Set<String> excluded) {
        final Map<String, DiscoverySignals> result = new HashMap<>();
        rows.entries(ROSTER, "").forEach((peer, eligible) -> {
            if (Boolean.parseBoolean(eligible) && !actor.equals(peer) && !excluded.contains(peer)
                    && permitsPair(rows, actor, peer, history)) {
                result.put(peer, CardStore.signals(rows, peer));
            }
        });
        return result;
    }

    static boolean permitsPair(SocialRows rows, String actor, String peer, MeetupRanking history) {
        return CardStore.matching(rows, actor) && CardStore.matching(rows, peer) && history.allowsIntroduction(peer)
                && !"false".equals(rows.entry(LIKES, peer, actor))
                && !"false".equals(rows.entry(LIKES, actor, peer));
    }

    static void requireEligible(SocialRows rows, String actor, String peer, Instant now) {
        if (actor.equals(peer) || !Boolean.parseBoolean(rows.entry(ROSTER, "", peer))
                || !permitsPair(rows, actor, peer, new MeetupRanking(actor, rows.meetupSignals(actor), now))) {
            throw new IllegalArgumentException("This introduction is no longer available.");
        }
    }

    static JSONObject activeCard(SocialRows rows, String actor, String peer, Instant now) {
        requireEligible(rows, actor, peer, now);
        final String saved = rows.entry(SEEN, actor, peer);
        if (saved == null || rows.entry(LIKES, actor, peer) != null) {
            throw new IllegalArgumentException("This introduction is no longer available.");
        }
        final JSONObject reservation = new JSONObject(saved);
        if (!reservation.getString(START).equals(rows.entry(ROUND, actor, START))) {
            throw new IllegalArgumentException("This introduction has closed.");
        }
        return reservation;
    }

    /**
     * Reads only eligible conversation categories after checking both students in the same transaction.
     * @param viewer signed-in student
     * @param peer student on the reserved card
     * @param now current instant
     * @return shared categories
     */
    public List<Topic> openerTopics(String viewer, String peer, Instant now) {
        return transactions.transact(false, rows -> eligibleTopics(rows, viewer, peer, now));
    }

    /**
     * Rechecks the current offer before showing a question, deferring display if SQLite is busy.
     * @param viewer requesting student
     * @param peer student on the offered card
     * @param now current instant
     * @return currently shared conversation categories
     */
    public List<Topic> openerTopicsForDisplay(String viewer, String peer, Instant now) {
        return transactions.readForDisplay(rows -> eligibleTopics(rows, viewer, peer, now));
    }

    private static List<Topic> eligibleTopics(SocialRows rows, String viewer, String peer, Instant now) {
        activeCard(rows, viewer, peer, now);
        return Topic.shared(CardStore.signals(rows, viewer), CardStore.signals(rows, peer));
    }

    @Override
    public void choose(String actor, String peer, boolean like, Instant now) {
        transactions.transact(true, rows -> choose(rows, actor, peer, like, now));
    }

    private static Void choose(SocialRows rows, String actor, String peer, boolean like, Instant now) {
        activeCard(rows, actor, peer, now);
        recordChoice(rows, actor, peer, like, now);
        return null;
    }

    static void recordChoice(SocialRows rows, String actor, String peer, boolean like, Instant now) {
        rows.put(LIKES, actor, peer, Boolean.toString(like));
        if (like && Boolean.parseBoolean(rows.entries(LIKES, peer).get(actor))) {
            rows.put("matches", actor, peer, now.toString());
            rows.put("matches", peer, actor, now.toString());
        }
    }

    /** Orders candidates within the same transaction and clock instant as their consent snapshot. */
    @FunctionalInterface
    public interface BuddyRanking {
        /**
         * Ranks the eligible pool with the viewer's private history.
         * @param actor signed-in student
         * @param now reservation and scoring instant
         * @param history transaction-local activity query
         * @param pool eligible candidates and their verified factors
         * @return candidate IDs in shared score order
         */
        List<RankedCandidate> order(String actor, Instant now, BehaviorHistoryGateway history,
                Map<String, CandidateInput> pool);
    }
}
