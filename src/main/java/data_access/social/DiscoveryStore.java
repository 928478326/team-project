package data_access.social;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntBiFunction;

import org.json.JSONArray;
import org.json.JSONObject;

import entity.DiscoveryMatch;
import entity.DiscoveryPreferences;
import entity.DiscoverySignals;
import entity.MeetupHistory;
import entity.WeeklyTimes;
import use_case.discover_people.DiscoveryDataAccessInterface;

/** Atomically reserves previously unseen people and learns from the exact categories shown. */
public final class DiscoveryStore implements DiscoveryDataAccessInterface {
    private static final String TIMES = "times";
    private static final String SEEN = "shown";
    private static final String ROUND = "round";
    private static final String START = "start";
    private static final String LIKES = "likes";
    private static final String CATEGORIES = "categories";
    private static final String REASONS = "reasons";
    private static final String ROSTER = "roster";
    private final SocialTransactions transactions;
    private final int focusBonus;

    public DiscoveryStore(SocialTransactions transactions) {
        this(transactions, MeetupHistory.DEFAULT_FOCUS_BONUS);
    }

    public DiscoveryStore(SocialTransactions transactions, int focusBonus) {
        this.transactions = transactions;
        this.focusBonus = focusBonus;
    }

    @Override
    public List<String> claim(String actor, Instant now, Instant cutoff, int limit) {
        return transactions.transact(true, rows -> reserve(rows, actor, now, cutoff, limit));
    }

    private List<String> reserve(SocialRows rows, String actor, Instant now, Instant cutoff, int limit) {
        final String previous = rows.entries(ROUND, actor).get(START);
        List<String> batch = List.of();
        if (CardStore.matching(rows, actor) && (previous == null || !Instant.parse(previous).isAfter(cutoff))) {
            final Map<String, DiscoveryMatch> available = candidates(rows, actor);
            batch = rank(available, limit);
            rows.put(ROUND, actor, START, now.toString());
            for (String peer : batch) {
                final JSONObject snapshot = new JSONObject().put(START, now.toString())
                        .put(CATEGORIES, new JSONArray(available.get(peer).getCategories()))
                        .put(REASONS, new JSONArray(available.get(peer).getReasons()));
                rows.put(SEEN, actor, peer, snapshot.toString());
            }
        }
        return batch;
    }

    private Map<String, DiscoveryMatch> candidates(SocialRows rows, String actor) {
        final Map<String, DiscoveryMatch> result = new HashMap<>();
        final Set<String> shown = rows.entries(SEEN, actor).keySet();
        final MeetupHistory history = history(rows, actor);
        final DiscoverySignals own = CardStore.signals(rows, actor);
        final DiscoveryPreferences model = new DiscoveryPreferences(CardStore.weights(rows, actor));
        rows.entries(ROSTER, "").forEach((peer, eligible) -> {
            if (Boolean.parseBoolean(eligible) && !actor.equals(peer) && !shown.contains(peer)
                    && !history.excludes(peer)) {
                result.put(peer, own.assess(peer, CardStore.signals(rows, peer), model, history));
            }
        });
        return result;
    }

    private MeetupHistory history(SocialRows rows, String actor) {
        return new MeetupHistory(actor, rows.meetupSignals(actor), focusBonus);
    }

    private static List<String> rank(Map<String, DiscoveryMatch> available, int limit) {
        final List<String> ids = new ArrayList<>(available.keySet());
        ids.sort(Comparator.<String>comparingInt(peer -> available.get(peer).getScore()).reversed()
                .thenComparing(Comparator.naturalOrder()));
        return List.copyOf(ids.subList(0, Math.min(ids.size(), limit)));
    }

    @Override
    public boolean canIntroduce(String actor, String peer) {
        return transactions.transact(false, rows -> activeCard(rows, actor, peer, history(rows, actor)) != null);
    }

    @Override
    public List<String> reasons(String actor, String peer) {
        return transactions.transact(false, rows -> reasons(rows, actor, peer));
    }

    private List<String> reasons(SocialRows rows, String actor, String peer) {
        final MeetupHistory history = history(rows, actor);
        final JSONObject card = activeCard(rows, actor, peer, history);
        List<String> result = List.of();
        if (card != null && card.has(REASONS)) {
            final List<String> saved = CardStore.list(card.optJSONArray(REASONS));
            final DiscoverySignals own = CardStore.signals(rows, actor);
            saved.retainAll(own.reasons(peer, CardStore.signals(rows, peer), history));
            result = List.copyOf(saved);
        }
        return result;
    }

    private static JSONObject activeCard(SocialRows rows, String actor, String peer, MeetupHistory history) {
        final String shown = rows.entries(SEEN, actor).get(peer);
        JSONObject result = null;
        if (shown != null && CardStore.matching(rows, actor)
                && Boolean.parseBoolean(rows.entries(ROSTER, "").get(peer)) && !history.excludes(peer)
                && !rows.entries(LIKES, actor).containsKey(peer)) {
            final JSONObject card = new JSONObject(shown);
            if (card.getString(START).equals(rows.entries(ROUND, actor).get(START))) {
                result = card;
            }
        }
        return result;
    }

    @Override
    public void choose(String actor, String peer, boolean like, Instant now) {
        transactions.transact(true, rows -> choose(rows, actor, peer, like, now));
    }

    private Void choose(SocialRows rows, String actor, String peer, boolean like, Instant now) {
        final JSONObject card = activeCard(rows, actor, peer, history(rows, actor));
        if (card == null) {
            throw new IllegalArgumentException("This card is no longer available.");
        }
        final Set<String> categories = Set.copyOf(CardStore.list(card.getJSONArray(CATEGORIES)));
        final DiscoveryPreferences model = new DiscoveryPreferences(CardStore.weights(rows, actor));
        model.learn(categories, like).forEach((tag, score) -> rows.put("weights", actor, tag, score.toString()));
        rows.put(LIKES, actor, peer, Boolean.toString(like));
        if (like && Boolean.parseBoolean(rows.entries(LIKES, peer).get(actor))) {
            rows.put("matches", actor, peer, now.toString());
            rows.put("matches", peer, actor, now.toString());
        }
        return null;
    }

    /**
     * Returns a fixed event scorer for a single feed refresh.
     * @param actor signed-in student ID
     * @return a function for ranking event categories and times
     */
    public ToIntBiFunction<String, Instant> eventScorer(String actor) {
        return transactions.transact(false, rows -> {
            final Set<String> interests = rows.interests(actor);
            final DiscoveryPreferences model = new DiscoveryPreferences(CardStore.weights(rows, actor));
            final String times = CardStore.metadata(rows, actor).optString(TIMES);
            return (category, starts) -> model.score(interests, Set.of(category)) + WeeklyTimes.bonus(times, starts);
        });
    }
}
