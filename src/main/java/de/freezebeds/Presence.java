package de.freezebeds;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tauscht über den Freeze-Beds-Server aus, wer die Mod nutzt und was er trägt. */
public final class Presence {
    /** Markierung in der Liste: "mein Tier läuft neben mir". */
    public static final String WALK = "opt_petwalk";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final Gson GSON = new Gson();
    private static volatile Map<UUID, List<String>> peers = new ConcurrentHashMap<>();
    private static int ticks;

    public static boolean isUser(UUID id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return (mc.player != null && mc.player.getUuid().equals(id)) || peers.containsKey(id);
    }

    public static List<String> cosmeticsOf(UUID id) {
        return peers.getOrDefault(id, List.of());
    }

    public static void reset() {
        peers = new ConcurrentHashMap<>();
        ticks = 0;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.getCurrentServerEntry() == null) return;
        String url = FreezeBeds.config.relayUrl.trim();
        if (url.isEmpty() || ticks++ % 200 != 0) return; // alle 10 Sekunden

        JsonObject body = new JsonObject();
        body.addProperty("room", sha256(mc.getCurrentServerEntry().address.toLowerCase()));
        body.addProperty("uuid", mc.player.getUuid().toString());
        List<String> mine = new ArrayList<>(FreezeBeds.config.cosmetics.values());
        if (FreezeBeds.config.petWalks) mine.add(WALK);
        body.add("cosmetics", GSON.toJsonTree(mine));
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.replaceAll("/+$", "") + "/sync"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
                if (response.statusCode() != 200) return;
                Map<UUID, List<String>> next = new ConcurrentHashMap<>();
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                    List<String> ids = new ArrayList<>();
                    e.getValue().getAsJsonArray().forEach(x -> ids.add(x.getAsString()));
                    next.put(UUID.fromString(e.getKey()), ids);
                }
                peers = next;
            }).exceptionally(t -> null);
        } catch (IllegalArgumentException e) {
            System.err.println("[FreezeBeds] Ungültige relayUrl: " + url);
        }
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
