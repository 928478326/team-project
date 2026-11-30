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

import entity.DiscoveryPreferences;
import entity.DiscoverySignals;
import entity.WeeklyTimes;
import use_case.discover_people.DiscoveryDataAccessInterface;

/** Atomically reserves previously unseen people and learns from the exact categories shown. */
public final class DiscoveryStore implements DiscoveryDataAccessInterface {
    private static final String TIMES = "times";
    private static final String SEEN = "shown";
    private static final String ROUND = "round";
    private static final String START = "start";
    private static final String LIKES = "likes";
    private final SocialTransactions transactions;

    public DiscoveryStore(SocialTransactions transactions) {
        this.transactions = transactions;
    }

    @Override
    public List<String> claim(String actor, Instant now, Instant cutoff, int limit) {
        return transactions.transact(true, rows -> reserve(rows, actor, now, cutoff, limit));
    }

    private static List<String> reserve(SocialRows rows, String actor, Instant now, Instant cutoff, int limit) {
        final String previous = rows.entries(ROUND, actor).get(START);
        List<String> batch = List.of();
        if (CardStore.matching(rows, actor) && (previous == null || !Instant.parse(previous).isAfter(cutoff))) {
            final Map<String, DiscoverySignals> available = candidates(rows, actor);
            batch = rank(rows, actor, available, limit);
            rows.put(ROUND, actor, START, now.toString());
            for (String peer : batch) {
                final JSONObject snapshot = new JSONObject().put(START, now.toString())
                        .put("categories", new JSONArray(available.get(peer).getCategories()));
                rows.put(SEEN, actor, peer, snapshot.toString());
            }
        }
        return batch;
    }

    private static Map<String, DiscoverySignals> candidates(SocialRows rows, String actor) {
        final Map<String, DiscoverySignals> result = new HashMap<>();
        final Set<String> shown = rows.entries(SEEN, actor).keySet();
        rows.entries("roster", "").forEach((peer, eligible) -> {
            if (Boolean.parseBoolean(eligible) && !actor.equals(peer) && !shown.contains(peer)) {
                result.put(peer, CardStore.signals(rows, peer));
            }
        });
        return result;
    }

    private static List<String> rank(SocialRows rows, String actor,
            Map<String, DiscoverySignals> available, int limit) {
        final var own = CardStore.signals(rows, actor);
        final DiscoveryPreferences model = new DiscoveryPreferences(CardStore.weights(rows, actor));
        final List<String> ids = new ArrayList<>(available.keySet());
        final Map<String, Integer> scores = new HashMap<>();
        available.forEach((peer, signals) -> scores.put(peer, own.relevance(signals, model)));
        ids.sort(Comparator.<String>comparingInt(scores::get).reversed()
                .thenComparing(Comparator.naturalOrder()));
        return List.copyOf(ids.subList(0, Math.min(ids.size(), limit)));
    }

    @Override
    public void choose(String actor, String peer, boolean like, Instant now) {
        transactions.transact(true, rows -> choose(rows, actor, peer, like, now));
    }

    private static Void choose(SocialRows rows, String actor, String peer, boolean like, Instant now) {
        final String shown = rows.entries(SEEN, actor).get(peer);
        final String start = rows.entries(ROUND, actor).get(START);
        if (shown == null || !CardStore.matching(rows, actor)
                || !Boolean.parseBoolean(rows.entries("roster", "").get(peer))) {
            throw new IllegalArgumentException("This card is no longer available.");
        }
        final JSONObject card = new JSONObject(shown);
        if (!card.getString(START).equals(start) || rows.entries(LIKES, actor).containsKey(peer)) {
            throw new IllegalArgumentException("This card has already closed.");
        }
        final Set<String> categories = Set.copyOf(CardStore.list(card.getJSONArray("categories")));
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
