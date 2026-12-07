package data_access.gateway;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import use_case.recommend_events.RankedActivity;

/** Asks Gemini to select activity slots using verified match evidence and no student or event identifiers. */
public final class GeminiActivityRanking {
    private static final int SHORTLIST = 12;
    private static final String INSTRUCTION = "Choose the best activities for this student in order of fit. "
            + "Prioritize the student's meetup priority, shared interests and available time, then recent interests. "
            + "Balance close matches across categories. Input order is a local relevance ranking for tie breaking. "
            + "Return only distinct slot numbers from the input.";
    private final GeminiJsonClient client;

    public GeminiActivityRanking() {
        this(new GeminiJsonClient());
    }

    GeminiActivityRanking(GeminiJsonClient client) {
        this.client = client;
    }

    /**
     * Checks whether a credential is available before scheduling online selection.
     * @return whether online activity selection is configured
     */
    public boolean configured() {
        return client.configured();
    }

    /**
     * Selects up to the requested number of candidates in a single request.
     * @param ranked eligible activities, ordered by local match quality
     * @param limit number of featured cards
     * @return verified picks, or empty if the local ranking should be used
     */
    public Optional<List<RankedActivity>> select(List<RankedActivity> ranked, int limit) {
        final List<RankedActivity> pool = ranked.subList(0, Math.min(SHORTLIST, ranked.size()));
        final int count = Math.min(limit, pool.size());
        Optional<List<RankedActivity>> result = Optional.empty();
        if (count > 0 && pool.size() > 1) {
            result = request(pool, count);
        }
        return result;
    }

    private Optional<List<RankedActivity>> request(List<RankedActivity> pool, int count) {
        final JSONArray input = new JSONArray();
        for (RankedActivity candidate : pool) {
            final var match = candidate.getMatch();
            input.put(new JSONObject().put("slot", input.length())
                    .put("category", candidate.getEvent().getCommunityId())
                    .put("interestMatch", match.matchesInterest()).put("timeMatch", match.matchesAvailability())
                    .put("priorityMatch", match.matchesPriority()).put("historyMatch", candidate.isHistoryMatch()));
        }
        final JSONObject slots = new JSONObject().put("type", "integer").put("minimum", 0)
                .put("maximum", pool.size() - 1);
        final JSONObject schema = new JSONObject().put("type", "array").put("items", slots)
                .put("minItems", count).put("maxItems", count);
        return client.generate(INSTRUCTION, input, schema).flatMap(json -> validate(json, pool, count));
    }

    private static Optional<List<RankedActivity>> validate(String json, List<RankedActivity> pool, int count) {
        final List<RankedActivity> picks = new ArrayList<>();
        try {
            final JSONTokener tokens = new JSONTokener(json);
            final JSONArray list = new JSONArray(tokens);
            final Set<Integer> seen = new HashSet<>();
            if (list.length() == count && tokens.nextClean() == 0) {
                for (Object slot : list) {
                    if (!(slot instanceof Integer) || (int) slot < 0 || (int) slot >= pool.size()
                            || !seen.add((int) slot)) {
                        break;
                    }
                    picks.add(pool.get((int) slot));
                }
            }
        }
        catch (JSONException invalid) {
            picks.clear();
        }
        Optional<List<RankedActivity>> result = Optional.empty();
        if (picks.size() == count) {
            result = Optional.of(List.copyOf(picks));
        }
        return result;
    }
}
