package de.freezenick;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Skin eines Minecraft-Accounts (von Mojang geladen). */
public record Skin(String owner, String value, String signature) {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final Map<String, Skin> CACHE = new ConcurrentHashMap<>();

    /** Liefert null, wenn es den Account nicht gibt oder Mojang nicht antwortet. */
    static CompletableFuture<Skin> load(String owner) {
        String key = owner.toLowerCase(Locale.ROOT);
        Skin cached = CACHE.get(key);
        if (cached != null) return CompletableFuture.completedFuture(cached);
        return get("https://api.mojang.com/users/profiles/minecraft/" + owner)
                .thenCompose(user -> user == null ? CompletableFuture.completedFuture(null)
                        : get("https://sessionserver.mojang.com/session/minecraft/profile/"
                        + user.get("id").getAsString() + "?unsigned=false"))
                .thenApply(profile -> {
                    if (profile == null) return null;
                    for (var element : profile.getAsJsonArray("properties")) {
                        JsonObject p = element.getAsJsonObject();
                        if (!p.get("name").getAsString().equals("textures")) continue;
                        Skin skin = new Skin(owner, p.get("value").getAsString(), p.get("signature").getAsString());
                        CACHE.put(key, skin);
                        return skin;
                    }
                    return (Skin) null;
                })
                .exceptionally(error -> null);
    }

    private static CompletableFuture<JsonObject> get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> r.statusCode() == 200 ? JsonParser.parseString(r.body()).getAsJsonObject() : null);
    }
}
