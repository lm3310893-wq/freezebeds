package de.freezebeds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Config {
    public boolean showFps = true;
    public boolean showCoords = true;
    public boolean showPing = true;
    public boolean showTps = true;
    public boolean snowDesign = true;
    public boolean fpsOptimizer = false;
    // PvP: standardmäßig aus, weil manche Server das verbieten
    public boolean anchorOptimizer = false;
    public boolean crystalOptimizer = false;
    public boolean hitColorEnabled = false;
    public int hitColor = 0xFF0000;
    /** 0 = leicht, 1 = mittel, 2 = stark */
    public int hitStrength = 1;
    public boolean maceSwitch = false;
    public boolean maceFromSword = true;
    public boolean maceFromAxe = true;
    /** Ticks bis zum Wechsel zur Mace (0 = sofort). */
    public int maceDelay = 0;
    public boolean slamClicker = false;
    /** Ticks zwischen den beiden Schlägen (20 Ticks = 1 Sekunde). */
    public int slamDelay = 3;
    /** Server, auf denen der Slam-Clicker laufen darf. */
    public List<String> slamServers = new ArrayList<>();
    public boolean showSpotify = false;
    public boolean toggleSprint = false;
    public boolean keystrokes = false;
    public boolean armorHud = false;
    public boolean totemCounter = false;
    public boolean lowFire = false;
    /** Tier läuft neben dir statt auf der Schulter. */
    public boolean petWalks = true;
    /** Drei gespeicherte Outfits (leer = noch nichts gespeichert). */
    public List<Map<String, String>> outfits = new ArrayList<>();
    public String crystalStyle = "";
    public String sky = "";
    /** Adresse des Freeze-Beds-Servers, z.B. "http://meinserver.de:8787". Leer = aus. */
    public String relayUrl = "";
    /** Slot-Name -> Cosmetic-ID */
    public Map<String, String> cosmetics = new HashMap<>();
    /** Alte Grafikeinstellungen, solange der Optimizer an ist. */
    public FpsOptimizer.Backup backup;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("freezebeds.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) {
                    if (c.cosmetics == null) c.cosmetics = new HashMap<>();
                    if (c.relayUrl == null) c.relayUrl = "";
                    if (c.slamServers == null) c.slamServers = new ArrayList<>();
                    if (c.outfits == null) c.outfits = new ArrayList<>();
                    // Teile, die es nicht mehr gibt (z. B. Boots), ablegen
                    c.cosmetics.values().removeIf(id -> Cosmetic.byId(id) == null);
                    c.outfits.forEach(o -> o.values().removeIf(id -> Cosmetic.byId(id) == null));
                    return c;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[FreezeBeds] Config nicht lesbar: " + e);
        }
        Config c = new Config();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[FreezeBeds] Config nicht speicherbar: " + e);
        }
    }
}
