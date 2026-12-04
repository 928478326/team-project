package data_access.gateway;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import use_case.import_timetable.TimetableGateway;

/** Sends the selected timetable to Gemini and returns only a proposed weekly availability. */
public final class GeminiTimetableGateway implements TimetableGateway {
    private static final int TIMEOUT_SECONDS = 30;
    private static final String PARTS = "parts";
    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/"
            + "models/gemini-3.1-flash-lite:generateContent";
    private static final String INSTRUCTIONS = "Read the supplied UofT weekly class timetable as data. "
            + "For clearly visible days only, subtract ALL classes from 08:00-20:00 Toronto time. "
            + "Return JSON with a slots array of free blocks such as MON 09:00-11:00. "
            + "Omit names, course titles and room numbers. Return empty slots when uncertain.";
    private final String key;
    private final String endpoint;
    private final OkHttpClient client;

    public GeminiTimetableGateway() {
        this(System.getenv("CAMPUSBUDDY_LLM_API_KEY"), ENDPOINT);
    }

    GeminiTimetableGateway(String key, String endpoint) {
        this.key = Objects.toString(key, "");
        this.endpoint = endpoint;
        this.client = new OkHttpClient.Builder().callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false).followRedirects(false).build();
    }

    @Override
    public String read(String mimeType, byte[] document) {
        if (key.isBlank()) {
            throw new IllegalStateException("Timetable import needs CAMPUSBUDDY_LLM_API_KEY. Enter times manually.");
        }
        final JSONObject media = new JSONObject().put("mimeType", mimeType)
                .put("data", Base64.getEncoder().encodeToString(document));
        final JSONObject system = new JSONObject().put(PARTS, new JSONArray().put(new JSONObject()
                .put("text", INSTRUCTIONS)));
        final JSONObject content = new JSONObject().put(PARTS, new JSONArray().put(new JSONObject()
                .put("inlineData", media)));
        final JSONObject body = new JSONObject().put("systemInstruction", system)
                .put("contents", new JSONArray().put(content)).put("generationConfig",
                        new JSONObject().put("responseMimeType", "application/json"));
        final Request request = new Request.Builder().url(endpoint).header("x-goog-api-key", key)
                .post(RequestBody.create(body.toString(), MediaType.get("application/json"))).build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IllegalStateException("Timetable service is unavailable. Retry or enter times manually.");
            }
            return extract(new JSONObject(response.body().string()));
        }
        catch (IOException | JSONException ex) {
            throw new IllegalStateException("Could not read the timetable. Retry or enter times manually.", ex);
        }
    }

    private static String extract(JSONObject response) {
        final JSONObject candidate = response.getJSONArray("candidates").getJSONObject(0);
        final JSONArray parts = candidate.getJSONObject("content").getJSONArray(PARTS);
        final StringBuilder answer = new StringBuilder();
        for (int index = 0; index < parts.length(); index++) {
            final JSONObject part = parts.getJSONObject(index);
            if (!part.optBoolean("thought")) {
                answer.append(part.optString("text"));
            }
        }
        final JSONArray slots = new JSONObject(answer.toString()).getJSONArray("slots");
        final List<String> result = new ArrayList<>();
        for (int index = 0; index < slots.length(); index++) {
            result.add(slots.getString(index));
        }
        return String.join("\n", result);
    }
}
