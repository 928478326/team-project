package data_access.gateway;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
import use_case.suggest_icebreaker.IcebreakerGateway;

/** Lets Gemini select one eligible opener ID without receiving profile text or identifiers. */
public final class GeminiIcebreakerGateway implements IcebreakerGateway {
    private static final String DEFAULT_MODEL = "gemini-3.1-flash-lite";
    private static final String INSTRUCTIONS = "Choose one topic for starting a friendly conversation between "
            + "students based on the supplied match reasons. Prefer a specific shared topic when appropriate. "
            + "GENERAL is a neutral introduction. Return only the selected topic as a JSON string.";
    private static final String PARTS = "parts";
    private static final String TEXT = "text";
    private static final int TIMEOUT_SECONDS = 5;
    private static final int MAX_RESPONSE_BYTES = 16384;
    private static final String JSON_TYPE = "application/json";
    private final String key;
    private final String endpoint;
    private final OkHttpClient client;

    public GeminiIcebreakerGateway() {
        this(System.getenv("CAMPUSBUDDY_LLM_API_KEY"), endpoint(System.getenv("CAMPUSBUDDY_LLM_MODEL")),
                new OkHttpClient.Builder().callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .followRedirects(false).retryOnConnectionFailure(false).build());
    }

    GeminiIcebreakerGateway(String key, String endpoint, OkHttpClient client) {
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

    @Override
    public Optional<Topic> select(List<Topic> eligible) {
        Optional<Topic> selected = Optional.empty();
        if (!key.isEmpty() && !eligible.isEmpty()) {
            try {
                selected = request(eligible);
            }
            catch (IOException | JSONException | IllegalArgumentException ex) {
                // The use case supplies a local opener after transport, credential or decoding failures.
                selected = Optional.empty();
            }
        }
        return selected;
    }

    private Optional<Topic> request(List<Topic> eligible) throws IOException {
        final JSONArray topics = new JSONArray();
        eligible.forEach(topic -> topics.put(topic.name()));
        final JSONObject schema = new JSONObject().put("type", "string").put("enum", topics);
        final JSONObject config = new JSONObject().put("responseMimeType", JSON_TYPE).put("responseJsonSchema", schema);
        final JSONObject payload = new JSONObject().put("systemInstruction", content(INSTRUCTIONS))
                .put("contents", new JSONArray().put(content(topics.toString()))).put("generationConfig", config);
        final Request request = new Request.Builder().url(endpoint).header("x-goog-api-key", key)
                .post(RequestBody.create(payload.toString(), MediaType.get(JSON_TYPE))).build();
        Optional<Topic> result = Optional.empty();
        try (Response response = client.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null) {
                final byte[] bytes = response.peekBody(MAX_RESPONSE_BYTES + 1).bytes();
                if (bytes.length <= MAX_RESPONSE_BYTES) {
                    result = parse(new String(bytes, StandardCharsets.UTF_8), eligible);
                }
            }
        }
        return result;
    }

    private static JSONObject content(String text) {
        return new JSONObject().put(PARTS, new JSONArray().put(new JSONObject().put(TEXT, text)));
    }

    private static Optional<Topic> parse(String body, List<Topic> eligible) {
        final JSONTokener tokens = new JSONTokener(body);
        final JSONObject candidate = new JSONObject(tokens).getJSONArray("candidates").getJSONObject(0);
        Optional<Topic> selected = Optional.empty();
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
            selected = eligible.stream().filter(topic -> JSONObject.quote(topic.name()).equals(json)).findFirst();
        }
        return selected;
    }
}
