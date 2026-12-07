package data_access.gateway;

import java.util.List;
import java.util.Optional;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import use_case.discover_people.IcebreakerGateway;

/** Lets Gemini select one eligible opener without receiving profile text or identifiers. */
public final class GeminiIcebreakerGateway implements IcebreakerGateway {
    private static final String INSTRUCTIONS = "Choose one topic for starting a friendly conversation between "
            + "students based on the supplied match reasons. Prefer a specific shared topic when appropriate. "
            + "GENERAL is a neutral introduction. Return only the selected topic as a JSON string.";
    private final GeminiJsonClient client;

    public GeminiIcebreakerGateway() {
        client = new GeminiJsonClient();
    }

    GeminiIcebreakerGateway(String key, String endpoint, OkHttpClient http) {
        client = new GeminiJsonClient(key, endpoint, http);
    }

    @Override
    public Optional<Topic> select(List<Topic> eligible) {
        final JSONArray topics = new JSONArray();
        eligible.forEach(topic -> topics.put(topic.name()));
        final JSONObject schema = new JSONObject().put("type", "string").put("enum", topics);
        Optional<Topic> selected = Optional.empty();
        if (!eligible.isEmpty()) {
            selected = client.generate(INSTRUCTIONS, topics, schema).flatMap(json -> {
                return eligible.stream().filter(topic -> JSONObject.quote(topic.name()).equals(json)).findFirst();
            });
        }
        return selected;
    }
}
