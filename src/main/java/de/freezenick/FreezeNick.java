package de.freezenick;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public final class FreezeNick extends JavaPlugin implements Listener {
    NickManager nicks;
    /** Spieler, die gerade etwas in den Chat schreiben sollen (fürs Menü). */
    private final Map<UUID, Consumer<String>> waiting = new ConcurrentHashMap<>();
    private final Set<UUID> loading = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadRanks();
        nicks = new NickManager(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getOnlinePlayers().forEach(nicks::apply);
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
            nicks.hide(p);
        }
    }

    private void loadRanks() {
        for (Rank rank : Rank.values()) {
            String path = "raenge." + rank.key() + ".";
            rank.label = getConfig().getString(path + "anzeige", rank.label);
            rank.prefix = MiniMessage.miniMessage().deserialize(getConfig().getString(path + "prefix", ""));
            NamedTextColor color = NamedTextColor.NAMES.value(getConfig().getString(path + "farbe", "gray"));
            rank.color = color != null ? color : NamedTextColor.GRAY;
        }
    }

    void tell(Player p, String text, TextColor color) {
        p.sendMessage(Component.text("❄ Freeze Nick » ", TextColor.color(0x7FE7FF)).append(Component.text(text, color)));
    }

    String randomSkinOwner() {
        List<String> skins = getConfig().getStringList("skins");
        return skins.isEmpty() ? "Steve" : skins.get(ThreadLocalRandom.current().nextInt(skins.size()));
    }

    Rank randomRank() {
        List<String> ranks = getConfig().getStringList("zufalls-raenge");
        return ranks.isEmpty() ? Rank.DEFAULT : Rank.of(ranks.get(ThreadLocalRandom.current().nextInt(ranks.size())));
    }

    /** Lädt einen Skin im Hintergrund und ruft danach "done" auf dem Server-Thread auf. */
    void loadSkin(Player p, String owner, Consumer<Skin> done) {
        if (!owner.matches("[A-Za-z0-9_]{1,16}")) {
            done.accept(null);
            return;
        }
        if (!loading.add(p.getUniqueId())) {
            tell(p, "Einen Moment, ich lade noch.", NamedTextColor.GRAY);
            return;
        }
        Skin.load(owner).thenAccept(skin -> Bukkit.getScheduler().runTask(this, () -> {
            loading.remove(p.getUniqueId());
            if (p.isOnline()) done.accept(skin);
        }));
    }

    void activate(Player p, String name, Rank rank, Skin skin) {
        nicks.set(p, name, rank, skin);
        p.sendMessage(Component.text("❄ Freeze Nick » ", TextColor.color(0x7FE7FF))
                .append(Component.text("Du bist jetzt ", NamedTextColor.GRAY))
                .append(rank.prefix).append(Component.text(name, rank.color))
                .append(Component.text(". Zurück mit /unnick", NamedTextColor.GRAY)));
    }

    void unnick(Player p) {
        if (nicks.get(p.getUniqueId()) == null) {
            tell(p, "Du bist gar nicht genickt.", NamedTextColor.GRAY);
            return;
        }
        nicks.reset(p);
        tell(p, "Nick entfernt. Du bist wieder du selbst.", NamedTextColor.GREEN);
    }

    void ask(Player p, Menu menu, String question, Consumer<String> answer) {
        p.closeInventory();
        waiting.put(p.getUniqueId(), answer);
        tell(p, question + " (\"abbrechen\" = zurück)", NamedTextColor.YELLOW);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        // Die Liste geht auch in der Konsole.
        if (!sender.hasPermission("freezenick.use") && !(sender instanceof Player p && nicks.get(p.getUniqueId()) != null
                && (command.getName().equals("unnick") || sub.equals("reset")))) {
            sender.sendMessage(Component.text("Das darf nur das Team.", NamedTextColor.RED));
            return true;
        }
        if (sub.equals("liste")) {
            if (nicks.all().isEmpty()) sender.sendMessage("Niemand ist genickt.");
            nicks.all().values().forEach(n -> sender.sendMessage(n.name() + " = " + n.real() + " (" + n.rank().label + ")"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur im Spiel. In der Konsole geht: nick liste");
            return true;
        }
        if (command.getName().equals("unnick")) {
            unnick(player);
            return true;
        }
        switch (sub) {
            case "" -> {
                String name = nicks.randomName(player);
                Rank rank = randomRank();
                tell(player, "Nick wird erstellt …", NamedTextColor.GRAY);
                loadSkin(player, randomSkinOwner(), skin -> {
                    if (skin == null) tell(player, "Skin nicht geladen, du behältst deinen.", NamedTextColor.YELLOW);
                    if (nicks.problem(player, name) == null) activate(player, name, rank, skin);
                });
            }
            case "menu", "menü" -> new Menu(this, player).open();
            case "reset", "off", "aus" -> unnick(player);
            default -> tell(player, "/nick, /nick menu, /nick liste, /unnick", NamedTextColor.GRAY);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equals("nick") || args.length != 1 || !sender.hasPermission("freezenick.use")) return List.of();
        return java.util.stream.Stream.of("menu", "reset", "liste")
                .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (!(event.getWhoClicked() instanceof Player p) || !p.hasPermission("freezenick.use")) return;
        int slot = event.getSlot();
        boolean right = event.isRightClick();
        // Menü erst im nächsten Tick ändern oder schließen, nicht mitten im Klick.
        Bukkit.getScheduler().runTask(this, () -> {
            if (p.getOpenInventory().getTopInventory().getHolder() == menu) menu.click(slot, right);
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onAnswer(AsyncChatEvent event) {
        Consumer<String> answer = waiting.remove(event.getPlayer().getUniqueId());
        if (answer == null) return;
        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(this, () -> {
            if (!event.getPlayer().isOnline()) return;
            if (text.equalsIgnoreCase("abbrechen")) tell(event.getPlayer(), "Abgebrochen.", NamedTextColor.GRAY);
            else answer.accept(text);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        NickManager.Nick nick = nicks.get(event.getPlayer().getUniqueId());
        if (nick == null) return;
        Component who = nick.rank().prefix.append(Component.text(nick.name(), nick.rank().color));
        event.renderer((source, displayName, message, viewer) ->
                who.append(Component.text(": ", NamedTextColor.GRAY)).append(message.colorIfAbsent(NamedTextColor.WHITE)));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        if (nicks.get(p.getUniqueId()) == null) return;
        nicks.apply(p);
        event.joinMessage(Component.translatable("multiplayer.player.joined", NamedTextColor.YELLOW, p.displayName()));
        // Falls ein anderes Plugin beim Joinen die Tabliste überschreibt.
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) nicks.applyNames(p);
        }, 20L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        waiting.remove(p.getUniqueId());
        loading.remove(p.getUniqueId());
        if (nicks.get(p.getUniqueId()) == null) return;
        event.quitMessage(Component.translatable("multiplayer.player.left", NamedTextColor.YELLOW, p.displayName()));
        nicks.forget(p);
    }
}
