package data_access.gateway;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** Bounded Gemini generateContent request, retried once after a transient failure, returning a structured answer. */
final class GeminiJsonClient {
    private static final String DEFAULT_MODEL = "gemini-3.1-flash-lite";
    private static final String PARTS = "parts";
    private static final String TEXT = "text";
    private static final int TIMEOUT_SECONDS = 8;
    private static final int SERVER_ERROR = 500;
    private static final int MAX_RESPONSE_BYTES = 16384;
    private static final String JSON_TYPE = "application/json";
    private final String key;
    private final String endpoint;
    private final OkHttpClient client;

    GeminiJsonClient() {
        this(System.getenv("CAMPUSBUDDY_LLM_API_KEY"), endpoint(System.getenv("CAMPUSBUDDY_LLM_MODEL")),
                new OkHttpClient.Builder().callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .followRedirects(false).retryOnConnectionFailure(false).build());
    }

    GeminiJsonClient(String key, String endpoint, OkHttpClient client) {
        this.key = Objects.toString(key, "").strip();
        this.endpoint = endpoint;
        this.client = client;
    }

    private static String endpoint(String model) {
        String name = DEFAULT_MODEL;
        if (model != null && model.matches("[a-zA-Z0-9.-]+")) {
            name = model;
        }
        return "https://generativelanguage.googleapis.com/v1beta/models/" + name + ":generateContent";
    }

    boolean configured() {
        return !key.isEmpty();
    }

    Optional<String> generate(String instruction, JSONArray input, JSONObject schema) {
        Optional<String> answer = Optional.empty();
        if (configured()) {
            try {
                answer = request(instruction, input, schema);
            }
            catch (IOException | JSONException | IllegalArgumentException ex) {
                answer = Optional.empty();
            }
        }
        return answer;
    }

    private Optional<String> request(String instruction, JSONArray input, JSONObject schema) throws IOException {
        final JSONObject config = new JSONObject().put("responseMimeType", JSON_TYPE).put("responseJsonSchema", schema);
        final JSONObject payload = new JSONObject().put("systemInstruction", content(instruction))
                .put("contents", new JSONArray().put(content(input.toString()))).put("generationConfig", config);
        final Request request = new Request.Builder().url(endpoint).header("x-goog-api-key", key)
                .post(RequestBody.create(payload.toString(), MediaType.get(JSON_TYPE))).build();
        Optional<String> result;
        try {
            result = send(request);
        }
        catch (IOException unavailable) {
            result = send(request);
        }
        return result;
    }

    /**
     * Sends one attempt.
     * @param request prepared generateContent call
     * @return the completed answer, or empty when the service declined the request
     * @throws IOException when the attempt timed out, lost its connection or met a server error
     */
    private Optional<String> send(Request request) throws IOException {
        Optional<String> result = Optional.empty();
        try (Response response = client.newCall(request).execute()) {
            if (response.code() >= SERVER_ERROR) {
                throw new IOException("Gemini is temporarily unavailable: HTTP " + response.code());
            }
            if (response.isSuccessful() && response.body() != null) {
                final byte[] bytes = response.peekBody(MAX_RESPONSE_BYTES + 1).bytes();
                if (bytes.length <= MAX_RESPONSE_BYTES) {
                    result = parse(new String(bytes, StandardCharsets.UTF_8));
                }
            }
        }
        return result;
    }

    private static JSONObject content(String text) {
        return new JSONObject().put(PARTS, new JSONArray().put(new JSONObject().put(TEXT, text)));
    }

    private static Optional<String> parse(String body) {
        final JSONTokener tokens = new JSONTokener(body);
        final JSONObject candidate = new JSONObject(tokens).getJSONArray("candidates").getJSONObject(0);
        Optional<String> selected = Optional.empty();
        if (tokens.nextClean() == 0 && "STOP".equals(candidate.optString("finishReason"))) {
            final JSONArray parts = candidate.getJSONObject("content").getJSONArray(PARTS);
            final StringBuilder answer = new StringBuilder();
            for (int index = 0; index < parts.length(); index++) {
                final JSONObject part = parts.getJSONObject(index);
                if (!part.optBoolean("thought")) {
                    answer.append(part.getString(TEXT));
                }
            }
            final String json = answer.toString().strip();
            selected = Optional.of(json);
        }
        return selected;
    }
}
