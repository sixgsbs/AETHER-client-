package dev.aether.client.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Asynchronous client for the optional self-hosted Aether Social Server.
 * Never call this from the render thread and block waiting for a response.
 */
public final class AetherSocialClient {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    private static volatile String baseUrl = "http://127.0.0.1:8765";
    private static volatile String token;
    private static volatile String username;

    private AetherSocialClient() {}

    public static void setBaseUrl(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Server address is required");
        String normalized = value.trim().replaceAll("/+$", "");
        URI uri = URI.create(normalized);
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Use a valid http:// or https:// server URL");
        }
        boolean localHttp = "http".equalsIgnoreCase(uri.getScheme())
                && (uri.getHost().equalsIgnoreCase("localhost")
                || uri.getHost().equals("127.0.0.1") || uri.getHost().equals("::1"));
        if ("http".equalsIgnoreCase(uri.getScheme()) && !localHttp) {
            throw new IllegalArgumentException("Remote Aether servers must use HTTPS to protect your password and session token");
        }
        if (!normalized.equals(baseUrl)) {
            baseUrl = normalized;
            token = null;
            username = null;
        }
    }

    public static String getBaseUrl() { return baseUrl; }
    public static boolean isLoggedIn() { return token != null; }
    public static String getUsername() { return username == null ? "" : username; }
    public static void logout() {
        if (token != null) send("POST", "/logout", new JsonObject(), true);
        token = null;
        username = null;
    }

    public static CompletableFuture<JsonObject> register(String name, String password) {
        return authenticate("/register", name, password);
    }

    public static CompletableFuture<JsonObject> login(String name, String password) {
        return authenticate("/login", name, password);
    }

    private static CompletableFuture<JsonObject> authenticate(String route, String name, String password) {
        JsonObject body = new JsonObject();
        body.addProperty("username", name);
        body.addProperty("password", password);
        return send("POST", route, body, false).thenApply(response -> {
            String newToken = response.has("token") ? response.get("token").getAsString() : null;
            if (newToken == null || newToken.isBlank()) throw new CompletionException(new IllegalStateException("Server returned no session token"));
            token = newToken;
            username = response.has("username") ? response.get("username").getAsString() : name;
            return response;
        });
    }

    public static CompletableFuture<JsonObject> friends() { return send("GET", "/friends", null, true); }

    public static CompletableFuture<JsonObject> requestFriend(String name) {
        JsonObject b = new JsonObject(); b.addProperty("username", name);
        return send("POST", "/friends/request", b, true);
    }

    public static CompletableFuture<JsonObject> acceptFriend(String name) {
        JsonObject b = new JsonObject(); b.addProperty("username", name);
        return send("POST", "/friends/accept", b, true);
    }

    public static CompletableFuture<JsonObject> removeFriend(String name) {
        return send("DELETE", "/friends/" + encodePath(name), null, true);
    }

    public static CompletableFuture<JsonObject> updatePresence(String serverName, boolean visible) {
        JsonObject b = new JsonObject(); b.addProperty("server", serverName == null ? "" : serverName);
        b.addProperty("visible", visible);
        return send("POST", "/presence", b, true);
    }

    public static CompletableFuture<JsonArray> messages(String friend) {
        return send("GET", "/messages?with=" + encodeQuery(friend), null, true)
                .thenApply(response -> response.has("messages") ? response.getAsJsonArray("messages") : new JsonArray());
    }

    public static CompletableFuture<JsonObject> sendMessage(String friend, String message) {
        JsonObject b = new JsonObject(); b.addProperty("to", friend); b.addProperty("message", message);
        return send("POST", "/messages", b, true);
    }

    public static CompletableFuture<JsonArray> waypoints() {
        return send("GET", "/waypoints", null, true)
                .thenApply(response -> response.has("waypoints") ? response.getAsJsonArray("waypoints") : new JsonArray());
    }

    public static CompletableFuture<JsonObject> addWaypoint(String label, String dimension, int x, int y, int z) {
        JsonObject b = new JsonObject();
        b.addProperty("label", label); b.addProperty("dimension", dimension);
        b.addProperty("x", x); b.addProperty("y", y); b.addProperty("z", z);
        return send("POST", "/waypoints", b, true);
    }

    public static CompletableFuture<JsonObject> shareWaypoint(String id, String friend) {
        JsonObject b = new JsonObject(); b.addProperty("id", id); b.addProperty("to", friend);
        return send("POST", "/waypoints/share", b, true);
    }

    public static CompletableFuture<JsonObject> deleteWaypoint(String id) {
        return send("DELETE", "/waypoints/" + encodePath(id), null, true);
    }

    private static CompletableFuture<JsonObject> send(String method, String route, JsonObject body, boolean authenticated) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "/api" + route))
                    .timeout(Duration.ofSeconds(12))
                    .header("Accept", "application/json");
            if (body != null) builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body.toString()));
            else builder.method(method, HttpRequest.BodyPublishers.noBody());
            if (authenticated) {
                String currentToken = token;
                if (currentToken == null) return CompletableFuture.failedFuture(
                        new IllegalStateException("Log in to your Aether Social Server first"));
                builder.header("Authorization", "Bearer " + currentToken);
            }
            HttpRequest request = builder.build();
            return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> {
                        JsonObject json;
                        try {
                            json = response.body().isBlank() ? new JsonObject()
                                    : JsonParser.parseString(response.body()).getAsJsonObject();
                        } catch (RuntimeException malformed) {
                            throw new CompletionException(new IllegalStateException("Social server returned invalid JSON"));
                        }
                        if (response.statusCode() < 200 || response.statusCode() >= 300) {
                            String message = json.has("error") ? json.get("error").getAsString()
                                    : "Social server returned HTTP " + response.statusCode();
                            throw new CompletionException(new IllegalStateException(message));
                        }
                        return json;
                    });
        } catch (RuntimeException error) {
            return CompletableFuture.failedFuture(error);
        }
    }

    private static String encodeQuery(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String encodePath(String value) {
        return encodeQuery(value).replace("+", "%20");
    }
}
