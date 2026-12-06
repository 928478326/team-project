package data_access.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/** Verifies a synthetic document request and a Gemini response over a local HTTP connection. */
class GeminiTimetableGatewayTest {
    @Test
    void selectedFileIsSentInlineAndOnlyFreeTimeIsReturned() throws Exception {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final AtomicReference<JSONObject> request = new AtomicReference<>();
        final JSONObject result = new JSONObject().put("slots", new JSONArray().put("MON 13:00-15:00"));
        final JSONObject content = new JSONObject().put("parts", new JSONArray()
                .put(new JSONObject().put("text", result.toString())));
        final byte[] response = new JSONObject().put("candidates", new JSONArray()
                .put(new JSONObject().put("content", content))).toString().getBytes(StandardCharsets.UTF_8);
        server.createContext("/", exchange -> {
            request.set(new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            final String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            final var gateway = new GeminiTimetableGateway("test-only", endpoint);
            assertEquals("MON 13:00-15:00", gateway.read("application/pdf", new byte[] {1, 2, 3}));
            final JSONObject file = request.get().getJSONArray("contents").getJSONObject(0)
                    .getJSONArray("parts").getJSONObject(0).getJSONObject("inlineData");
            assertEquals("application/pdf", file.getString("mimeType"));
            assertEquals("AQID", file.getString("data"));
            assertThrows(IllegalStateException.class, () -> {
                new GeminiTimetableGateway("", endpoint).read("image/png", new byte[] {1});
            });
        }
        finally {
            server.stop(0);
        }
    }
}
