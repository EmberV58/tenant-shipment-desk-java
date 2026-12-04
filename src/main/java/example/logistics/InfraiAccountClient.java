package example.logistics;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiAccountClient {
    private static final String BASE_URL = "https://api.infrai.cc/v1";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String key;

    public InfraiAccountClient(String key) { this.key = key; }

    public String createUser(String email, String name, String requestId) throws Exception {
        return post("/auth/user/create", "{\"email\":\"" + quote(email) + "\",\"name\":\"" + quote(name) + "\",\"idempotency_key\":\"" + quote(requestId) + "\"}");
    }

    public String createKey(String name, String requestId) throws Exception {
        return post("/account/keys/create", "{\"name\":\"" + quote(name) + "\",\"scopes\":[\"account.keys.revoke\"],\"idempotency_key\":\"" + quote(requestId) + "\"}");
    }

    public String keyId(String envelope) throws IOException {
        Matcher matcher = Pattern.compile("\\\"(?:id|user_id|key_id)\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(envelope);
        if (!matcher.find()) throw new IOException("The key response did not include its id");
        return matcher.group(1);
    }

    public String rotateKey(String id, int graceHours, String requestId) throws Exception {
        return post("/account/keys/rotate/" + quotePath(id), "{\"grace_hours\":" + graceHours + ",\"idempotency_key\":\"" + quote(requestId) + "\"}");
    }

    public String revokeKey(String id) throws Exception {
        return request("DELETE", "/account/keys/revoke/" + quotePath(id), "");
    }

    public String deleteUser(String id) throws Exception {
        return request("DELETE", "/auth/user/delete/" + quotePath(id), "");
    }

    private String post(String path, String body) throws Exception { return request("POST", path, body); }

    private String request(String method, String path, String body) throws Exception {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (!isOk(envelope)) throw new IOException("Infrai request rejected: " + error(envelope));
            if (response.statusCode() == 429 && attempt < 3) {
                long seconds = retryAfter(response); Thread.sleep(seconds * 1000L); continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport status " + response.statusCode());
            return envelope;
        }
        throw new IOException("Infrai retry budget exhausted");
    }

    private static boolean isOk(String body) { return body.matches("(?s).*\\\"ok\\\"\\s*:\\s*true.*"); }
    private static String error(String body) { Matcher m = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)").matcher(body); return m.find() ? m.group(1) : body; }
    private static long retryAfter(HttpResponse<String> response) { return response.headers().firstValue("Retry-After").map(v -> Long.parseLong(v)).orElse(1L << 1); }
    private static String quote(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String quotePath(String s) { return s.replaceAll("[^a-zA-Z0-9_-]", ""); }
}
