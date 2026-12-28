package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Liest unter Windows den Fenstertitel der Spotify-App ("Interpret - Lied").
 * Kein Login, kein Passwort, keine Verbindung ins Internet.
 */
public final class Spotify {
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    private static Process process;
    private static volatile String title = "";
    private static long lastStart;

    public static void tick() {
        if (!FreezeBeds.config.showSpotify) {
            stop();
        } else if (WINDOWS && (process == null || !process.isAlive())
                && System.currentTimeMillis() - lastStart > 10_000) {
            start();
        }
    }

    private static void start() {
        lastStart = System.currentTimeMillis();
        // Endet von selbst, sobald Minecraft nicht mehr läuft
        String script = "[Console]::OutputEncoding=[Text.Encoding]::UTF8; "
                + "while(Get-Process -Id " + ProcessHandle.current().pid() + " -ErrorAction SilentlyContinue){ "
                + "$p=Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object {$_.MainWindowTitle} "
                + "| Select-Object -First 1; "
                + "if($p){[Console]::WriteLine($p.MainWindowTitle)}else{[Console]::WriteLine('')}; "
                + "Start-Sleep -Seconds 2 }";
        try {
            Process started = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", script)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            process = started;
            Thread reader = new Thread(() -> {
                try (BufferedReader in = new BufferedReader(
                        new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = in.readLine()) != null) title = line.replace("\uFEFF", "").trim();
                } catch (IOException ignored) {
                    // Prozess wurde beendet
                }
            }, "FreezeTweaks-Spotify");
            reader.setDaemon(true);
            reader.start();
        } catch (IOException e) {
            System.err.println("[FreezeTweaks] Spotify-Anzeige nicht möglich: " + e);
        }
    }

    private static void stop() {
        if (process != null) {
            process.destroy();
            process = null;
            title = "";
            lastStart = 0;
        }
    }

    /** {Lied, Interpret bzw. Hinweis} */
    public static String[] now() {
        if (!WINDOWS) return new String[]{"Spotify", "Nur unter Windows"};
        String t = title;
        int dash = t.indexOf(" - ");
        if (dash > 0) return new String[]{t.substring(dash + 3), t.substring(0, dash)};
        if (t.startsWith("Spotify")) return new String[]{"Spotify", "Pausiert"};
        if (t.isEmpty()) return new String[]{"Spotify", "Nicht gefunden"};
        return new String[]{t, "Spotify"};
    }

    /** Kleine Karte oben rechts. */
    public static void render(DrawContext ctx, MinecraftClient mc) {
        String[] now = now();
        String song = mc.textRenderer.trimToWidth(now[0], 140);
        String artist = mc.textRenderer.trimToWidth(now[1], 140);
        int w = Math.max(mc.textRenderer.getWidth(song), mc.textRenderer.getWidth(artist)) + 30;
        int x = ctx.getScaledWindowWidth() - w - 4;
        // Unter die Trank-Symbole rutschen, wenn welche da sind
        int y = mc.player != null && !mc.player.getStatusEffects().isEmpty() ? 56 : 4;
        Ice.round(ctx, x, y, w, 26, 9, 0xD0102A20, 0xD0081410, 0xFF1ED760);
        ctx.drawTextWithShadow(mc.textRenderer, "♪", x + 8, y + 9, 0xFF1ED760);
        ctx.drawTextWithShadow(mc.textRenderer, song, x + 22, y + 4, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, artist, x + 22, y + 15, 0xFF9FB8AE);
    }
}
