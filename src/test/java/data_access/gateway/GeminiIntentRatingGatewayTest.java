package data_access.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import okhttp3.OkHttpClient;
import use_case.intent_ranking.TwoStageRanking.Surface;

/** Exercises the rating contract over HTTP with synthetic public text. */
class GeminiIntentRatingGatewayTest {
    private static final int UNAVAILABLE = 503;
    private final AtomicReference<String> answer = new AtomicReference<>();
    private final AtomicReference<JSONObject> received = new AtomicReference<>();
    private final AtomicInteger outages = new AtomicInteger();
    private final List<String> descriptions = List.of("Weekly practice", "Drop-in games");
    private HttpServer server;
    private GeminiIntentRatingGateway gateway;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/generateContent", this::respond);
        server.start();
        final String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/generateContent";
        gateway = new GeminiIntentRatingGateway(new GeminiJsonClient("test-key", endpoint, new OkHttpClient()));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsOnlyIntentSurfaceAndPublicSlotTextAndChecksGrounding() {
        final var first = row(0, 5, "Weekly practice", "Matches the requested frequency.");
        final var second = row(1, 4, "invented evidence", "Unavailable.");
        answer.set(new JSONArray(List.of(second, first)).toString());
        final var ratings = gateway.rate(Surface.PEOPLE, "weekly practice", descriptions);
        assertEquals(Set.of(0), ratings.keySet());
        assertEquals(5, ratings.get(0).getValue());
        assertTrue(ratings.get(0).getReason().contains("Weekly practice"));
        final var content = received.get().getJSONArray("contents").getJSONObject(0);
        final var part = content.getJSONArray("parts").getJSONObject(0);
        final var payload = new JSONArray(part.getString("text")).getJSONObject(0);
        assertEquals(Set.of("intent", "surface", "candidates"), payload.keySet());
        assertEquals("PEOPLE", payload.getString("surface"));
        assertEquals("weekly practice", payload.getString("intent"));
        assertEquals(Set.of("slot", "description"), payload.getJSONArray("candidates").getJSONObject(0).keySet());
    }

    @Test
    void declinesMalformedResultsAndSupportsAnExplicitAbstention() {
        final JSONObject entry = row(0, 1, "Weekly", "Timing conflicts.");
        final JSONObject abstain = row(1, 0, "", "");
        final JSONArray valid = new JSONArray(List.of(entry, abstain));
        answer.set(valid.toString());
        assertEquals(Set.of(0), gateway.rate(Surface.EVENT, "single visit", descriptions).keySet());
        for (String invalid : List.of("[]", "{}", valid + " extra", new JSONArray(List.of(entry, entry)).toString(),
                new JSONArray(List.of(entry, row(2, 4, "games", "Fits"))).toString(),
                new JSONArray(List.of(entry, row(1, 6, "games", "Fits"))).toString(),
                new JSONArray(List.of(entry, row(1, 1, "games", "Fits").put("rating", "1"))).toString())) {
            answer.set(invalid);
            assertTrue(gateway.rate(Surface.COMMUNITY, "single visit", descriptions).isEmpty(), invalid);
        }
        final var offlineClient = new GeminiJsonClient("", "http://localhost", new OkHttpClient());
        final var offline = new GeminiIntentRatingGateway(offlineClient);
        assertTrue(offline.rate(Surface.EVENT, "practice", descriptions).isEmpty());
    }

    @Test
    void retriesOnceWhenUnavailableThenKeepsTheLocalOrder() {
        answer.set(new JSONArray(List.of(row(0, 5, "Weekly practice", "Matches."), row(1, 0, "", ""))).toString());
        outages.set(1);
        assertEquals(Set.of(0), gateway.rate(Surface.EVENT, "weekly practice", descriptions).keySet());
        assertEquals(0, outages.get());
        outages.set(2);
        assertTrue(gateway.rate(Surface.EVENT, "weekly practice", descriptions).isEmpty());
        assertEquals(0, outages.get());
    }

    private static JSONObject row(int slot, int rating, String quote, String reason) {
        return new JSONObject().put("slot", slot).put("rating", rating).put("quote", quote).put("reason", reason);
    }

    private void respond(HttpExchange exchange) throws IOException {
        received.set(new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
        if (outages.getAndUpdate(left -> Math.max(0, left - 1)) > 0) {
            exchange.sendResponseHeaders(UNAVAILABLE, -1);
            exchange.close();
        }
        else {
            final var parts = new JSONArray().put(new JSONObject().put("text", answer.get()));
            final var item = new JSONObject().put("content", new JSONObject().put("parts", parts)).put("finishReason",
                    "STOP");
            final byte[] body = new JSONObject().put("candidates", new JSONArray().put(item)).toString()
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var response = exchange.getResponseBody()) {
                response.write(body);
            }
        }
    }
}
