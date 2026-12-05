package data_access.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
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
import use_case.discover_people.IcebreakerGateway.Topic;
import use_case.discover_people.IcebreakerInteractor;

/** Exercises the real Gemini adapter over loopback using synthetic credentials. */
class GeminiIcebreakerGatewayTest {
    private static final String LOCAL = "Which topic would you like to study together?";
    private static final String OTHER = "What kind of meetup would you enjoy?";
    private static final List<Topic> REASONS = List.of(Topic.SHARED_COURSE, Topic.SHARED_FORMAT);
    private final AtomicReference<String> response = new AtomicReference<>(candidate("STOP", "\"SHARED_FORMAT\""));
    private final AtomicReference<JSONObject> request = new AtomicReference<>();
    private final AtomicReference<String> header = new AtomicReference<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private HttpServer server;
    private String endpoint;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/generateContent";
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsOnlyAllowlistedTopicsAndEnforcesTheSameResponseEnum() {
        assertEquals(OTHER, suggest("synthetic-key"));
        assertEquals("synthetic-key", header.get());
        final JSONObject body = request.get();
        final JSONObject part = body.getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0);
        final var allowed = List.of("SHARED_COURSE", "SHARED_FORMAT", "GENERAL");
        assertEquals(allowed, new JSONArray(part.getString("text")).toList());
        final JSONObject config = body.getJSONObject("generationConfig");
        assertEquals("application/json", config.getString("responseMimeType"));
        assertEquals(allowed, config.getJSONObject("responseJsonSchema").getJSONArray("enum").toList());
        assertEquals(Set.of("contents", "systemInstruction", "generationConfig"), body.keySet());
        for (String privateValue : List.of("POSITIVE_MEETUP", "PRIVATE-NAME", "FRI 19:00", "someone@example.com",
                "synthetic-key")) {
            assertFalse(body.toString().contains(privateValue));
        }
    }

    @Test
    void rejectsFreeTextUnknownTopicsIncompleteResponsesAndMalformedResponses() {
        for (String invalid : List.of(candidate("STOP", "SHARED_FORMAT"), candidate("STOP", "\"OVERLAPPING_TIME\""),
                candidate("STOP", "\"SHARED_FORMAT\" extra"), candidate("MAX_TOKENS", "\"SHARED_FORMAT\""),
                "{}", "{", "not json", candidate("STOP", "\"SHARED_FORMAT\"") + " trailing")) {
            response.set(invalid);
            assertEquals(LOCAL, suggest("synthetic-key"));
        }
    }

    @Test
    void missingKeyAndUnavailableServicesUseTheLocalQuestion() {
        assertEquals(LOCAL, suggest(" "));
        assertNull(request.get());
        status.set(429);
        assertEquals(LOCAL, suggest("synthetic-key"));
    }

    @Test
    void deadlineReturnsTheLocalQuestion() {
        final var client = new OkHttpClient.Builder().callTimeout(200, TimeUnit.MILLISECONDS).build();
        final var arrived = new CountDownLatch(1);
        final var release = new CompletableFuture<Void>();
        server.createContext("/generateContent/slow", exchange -> {
            arrived.countDown();
            release.completeOnTimeout(null, 5, TimeUnit.SECONDS).join();
            handle(exchange);
        });
        final var gateway = new GeminiIcebreakerGateway("synthetic-key", endpoint + "/slow", client);
        try {
            final var openers = new IcebreakerInteractor(gateway, (viewer, peer) -> REASONS);
            assertEquals(LOCAL, openers.prepare("viewer", "peer").get());
            assertEquals(0, arrived.getCount());
        }
        finally {
            release.complete(null);
        }
    }

    private String suggest(String key) {
        final var gateway = new GeminiIcebreakerGateway(key, endpoint, new OkHttpClient());
        return new IcebreakerInteractor(gateway, (viewer, peer) -> REASONS).prepare("viewer", "peer").get();
    }

    private static String candidate(String finish, String text) {
        final var parts = new JSONArray().put(new JSONObject().put("thought", true).put("text", "hidden"))
                .put(new JSONObject().put("text", text));
        final var content = new JSONObject().put("parts", parts);
        final var entry = new JSONObject().put("finishReason", finish).put("content", content);
        return new JSONObject().put("candidates", new JSONArray().put(entry)).toString();
    }

    private void handle(HttpExchange exchange) throws IOException {
        final byte[] bytes = response.get().getBytes(StandardCharsets.UTF_8);
        try {
            request.set(new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            header.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            exchange.sendResponseHeaders(status.get(), bytes.length);
            exchange.getResponseBody().write(bytes);
        }
        finally {
            exchange.close();
        }
    }
}
