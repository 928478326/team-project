package data_access.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.Event;
import entity.MeetupFeedback.Focus;
import okhttp3.OkHttpClient;
import use_case.recommend_events.ActivityPreferences;
import use_case.recommend_events.RankedActivity;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Exercises activity selection over HTTP using only synthetic match data. */
class GeminiActivityRankingTest {
    private final AtomicReference<String> answer = new AtomicReference<>("[1,0]");
    private final AtomicReference<JSONObject> received = new AtomicReference<>();
    private final List<RankedActivity> eligible = List.of(pick("study"), pick("food"), pick("gaming"));
    private HttpServer server;
    private GeminiActivityRanking gateway;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/generateContent", this::respond);
        server.start();
        final String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/generateContent";
        gateway = new GeminiActivityRanking(new GeminiJsonClient("test-key", endpoint, new OkHttpClient()));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void usesReturnedOrderAndOnlySendsMatchSignals() {
        assertEquals(List.of(eligible.get(1), eligible.get(0)), gateway.select(eligible, 2).orElseThrow());
        final var contents = received.get().getJSONArray("contents").getJSONObject(0);
        final var part = contents.getJSONArray("parts").getJSONObject(0);
        final JSONArray candidates = new JSONArray(part.getString("text"));
        assertEquals(Set.of("category", "slot", "timeMatch", "interestMatch", "priorityMatch", "historyMatch"),
                candidates.getJSONObject(0).keySet());
        assertTrue(candidates.getJSONObject(0).getBoolean("interestMatch"));
        assertFalse(candidates.getJSONObject(1).getBoolean("interestMatch"));
        assertFalse(received.get().toString().contains("Private"));
    }

    @Test
    void rejectsIncompleteOrInvalidSelections() {
        for (String invalid : List.of("[2,2]", "[0,3]", "[0]", "[0,1] trailing", "[0,\"1\"]", "{}")) {
            answer.set(invalid);
            assertTrue(gateway.select(eligible, 2).isEmpty(), invalid);
        }
    }

    private static RankedActivity pick(String topic) {
        final Event event = new Event("Private-" + topic, topic, "Private host", "Private title", "",
                4, Instant.EPOCH);
        final var profile = new ActivityPreferences(Set.of("study"), "", Focus.NO_PREFERENCE);
        return new RankedActivity(new EventItem(event, topic, "Private name", 1), profile.match(topic, Instant.EPOCH),
                false, 0);
    }

    private void respond(HttpExchange exchange) throws IOException {
        received.set(new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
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
