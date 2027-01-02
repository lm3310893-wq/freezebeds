package de.freezenick;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** Setzt Nicks und nimmt sie wieder zurück. Gespeichert in data.yml. */
final class NickManager {
    record Nick(String real, String name, Rank rank, Skin skin) {}

    private record Original(PlayerProfile profile, Component display, Component list) {}

    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final String[] START = {"Frost", "Snow", "Ice", "Pixel", "Shadow", "Nova", "Luca", "Nico", "Tim",
            "Jonas", "Mika", "Leo", "Sky", "Night", "Toxic", "Crystal", "Lucky", "Silent", "Turbo", "Mystic"};
    private static final String[] END = {"Wolf", "Fox", "Craft", "Gamer", "Byte", "Storm", "Blade", "PvP", "Panda",
            "Ninja", "HD", "LP", "Miner", "Bear", "Flash", "King", "Cat", "Rex", "Falke", "Drache"};

    private final FreezeNick plugin;
    private final File file;
    private final Map<UUID, Nick> nicks = new HashMap<>();
    private final Map<UUID, Original> originals = new HashMap<>();

    NickManager(FreezeNick plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    Nick get(UUID id) {
        return nicks.get(id);
    }

    Map<UUID, Nick> all() {
        return nicks;
    }

    String realName(Player p) {
        Nick nick = nicks.get(p.getUniqueId());
        return nick != null ? nick.real() : p.getName();
    }

    /** null = Name ist ok, sonst der Grund, warum nicht. */
    String problem(Player p, String name) {
        if (!VALID.matcher(name).matches()) return "3 bis 16 Zeichen: nur A-Z, 0-9 und _";
        if (name.equalsIgnoreCase(realName(p))) return "Das ist dein echter Name.";
        for (Map.Entry<UUID, Nick> e : nicks.entrySet()) {
            if (e.getKey().equals(p.getUniqueId())) continue;
            if (e.getValue().name().equalsIgnoreCase(name) || e.getValue().real().equalsIgnoreCase(name))
                return "Der Name ist schon vergeben.";
        }
        Nick own = nicks.get(p.getUniqueId());
        if (own != null && own.name().equalsIgnoreCase(name)) return null;
        // Niemand soll sich als echter Spieler dieses Servers ausgeben können.
        if (Bukkit.getPlayerExact(name) != null || Bukkit.getOfflinePlayerIfCached(name) != null)
            return "So heißt schon ein Spieler auf diesem Server.";
        return null;
    }

    String randomName(Player p) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 100; i++) {
            String name = START[r.nextInt(START.length)] + (r.nextBoolean() ? "_" : "")
                    + END[r.nextInt(END.length)] + (r.nextBoolean() ? String.valueOf(r.nextInt(10, 100)) : "");
            if (problem(p, name) == null) return name;
        }
        return "Nick" + r.nextInt(100000, 999999);
    }

    void set(Player p, String name, Rank rank, Skin skin) {
        Nick old = nicks.get(p.getUniqueId());
        Nick nick = new Nick(realName(p), name, rank, skin);
        if (old != null) removeTeam(p);
        nicks.put(p.getUniqueId(), nick);
        save();
        apply(p);
        plugin.getLogger().info(nick.real() + " ist jetzt genickt als " + name + " (" + rank.label + ")");
    }

    /** Zeigt den gespeicherten Nick an (auch nach dem Neu-Joinen). */
    void apply(Player p) {
        Nick nick = nicks.get(p.getUniqueId());
        if (nick == null) return;
        Original original = originals.computeIfAbsent(p.getUniqueId(),
                id -> new Original(p.getPlayerProfile(), p.displayName(), p.playerListName()));

        PlayerProfile profile = Bukkit.createProfileExact(p.getUniqueId(), nick.name());
        if (nick.skin() != null) {
            profile.setProperty(new ProfileProperty("textures", nick.skin().value(), nick.skin().signature()));
        } else {
            for (ProfileProperty property : original.profile().getProperties()) profile.setProperty(property);
        }
        p.setPlayerProfile(profile);
        applyNames(p);
    }

    /** Rang und Name in Tabliste, Chat und über dem Kopf. */
    void applyNames(Player p) {
        Nick nick = nicks.get(p.getUniqueId());
        if (nick == null) return;
        Rank rank = nick.rank();
        Component name = Component.text(nick.name(), rank.color);
        p.displayName(name);
        p.playerListName(rank.prefix.append(name));

        var board = Bukkit.getScoreboardManager().getMainScoreboard();
        Team team = board.getTeam(teamName(p));
        if (team == null) team = board.registerNewTeam(teamName(p));
        team.prefix(rank.prefix);
        team.color(rank.color);
        team.addEntry(nick.name());
    }

    void reset(Player p) {
        if (nicks.get(p.getUniqueId()) == null) return;
        hide(p);
        Nick nick = nicks.remove(p.getUniqueId());
        save();
        plugin.getLogger().info(nick.real() + " ist nicht mehr genickt.");
    }

    /** Stellt das echte Aussehen wieder her, ohne den gespeicherten Nick zu löschen. */
    void hide(Player p) {
        removeTeam(p);
        Original original = originals.remove(p.getUniqueId());
        if (original == null) return;
        p.setPlayerProfile(original.profile());
        String real = original.profile().getName();
        p.displayName(original.display());
        boolean standard = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(original.list()).equals(real);
        p.playerListName(standard ? null : original.list());
    }

    /** Beim Verlassen: Team aufräumen, Nick bleibt gespeichert. */
    void forget(Player p) {
        removeTeam(p);
        originals.remove(p.getUniqueId());
    }

    private void removeTeam(Player p) {
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(teamName(p));
        if (team != null) team.unregister();
    }

    private static String teamName(Player p) {
        return "fn" + p.getUniqueId().toString().replace("-", "").substring(0, 14);
    }

    private void load() {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            ConfigurationSection s = yml.getConfigurationSection(key);
            if (s == null) continue;
            Skin skin = s.contains("skin.value")
                    ? new Skin(s.getString("skin.owner"), s.getString("skin.value"), s.getString("skin.signature")) : null;
            nicks.put(UUID.fromString(key), new Nick(s.getString("real"), s.getString("name"), Rank.of(s.getString("rank")), skin));
        }
    }

    private void save() {
        YamlConfiguration yml = new YamlConfiguration();
        nicks.forEach((id, n) -> {
            yml.set(id + ".real", n.real());
            yml.set(id + ".name", n.name());
            yml.set(id + ".rank", n.rank().key());
            if (n.skin() != null) {
                yml.set(id + ".skin.owner", n.skin().owner());
                yml.set(id + ".skin.value", n.skin().value());
                yml.set(id + ".skin.signature", n.skin().signature());
            }
        });
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("data.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
