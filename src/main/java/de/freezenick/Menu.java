package de.freezenick;

import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/** Das Freeze-Nick-Menü. Man stellt alles ein und drückt dann "Aktivieren". */
final class Menu implements InventoryHolder {
    private static final TextColor ICE = TextColor.color(0x7FE7FF);

    /** Auswahl im Menü, noch nicht aktiv. skin == null heißt: eigener Skin. */
    String name;
    Rank rank;
    Skin skin;

    private final FreezeNick plugin;
    private final Player player;
    private final Inventory inventory;

    Menu(FreezeNick plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        NickManager.Nick nick = plugin.nicks.get(player.getUniqueId());
        name = nick != null ? nick.name() : plugin.nicks.randomName(player);
        rank = nick != null ? nick.rank() : Rank.DEFAULT;
        skin = nick != null ? nick.skin() : null;
        inventory = Bukkit.createInventory(this, 54,
                Component.text("❄ Freeze Nick ❄", TextColor.color(0x0B6E99), TextDecoration.BOLD));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    void open() {
        draw();
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.4f);
    }

    private void draw() {
        inventory.clear();
        for (int i = 0; i < 54; i++) {
            boolean edge = i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8;
            if (edge) inventory.setItem(i, item((i % 2 == 0) ? Material.LIGHT_BLUE_STAINED_GLASS_PANE
                    : Material.WHITE_STAINED_GLASS_PANE, Component.text(" ")));
        }

        ItemStack head = item(Material.PLAYER_HEAD, title("Deine Vorschau"),
                line("Name: ").append(Component.text(name, rank.color)),
                line("Rang: ").append(Component.text(rank.label, rank.color)),
                line("Skin: ").append(Component.text(skin == null ? "dein eigener" : "von " + skin.owner(), NamedTextColor.WHITE)),
                Component.empty(),
                hint("Erst \"Aktivieren\" macht es sichtbar."));
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (skin == null) {
            meta.setPlayerProfile(player.getPlayerProfile());
        } else {
            var profile = Bukkit.createProfile(java.util.UUID.nameUUIDFromBytes(skin.value().getBytes()));
            profile.setProperty(new ProfileProperty("textures", skin.value(), skin.signature()));
            meta.setPlayerProfile(profile);
        }
        head.setItemMeta(meta);
        inventory.setItem(4, head);

        inventory.setItem(19, item(Material.NAME_TAG, title("Eigener Name"),
                line("Klick und schreib den Namen"), line("in den Chat.")));
        inventory.setItem(21, item(Material.SNOWBALL, title("Zufalls-Name"), line("Klick für einen neuen Namen.")));
        inventory.setItem(23, item(Material.ARMOR_STAND, title("Skin aussuchen"),
                line("Linksklick: Skin eines Spielers"), line("Rechtsklick: dein eigener Skin")));
        inventory.setItem(25, item(Material.ENDER_PEARL, title("Zufalls-Skin"), line("Klick für einen anderen Skin.")));

        boolean choose = plugin.getConfig().getBoolean("rang-im-menue-waehlbar", true);
        for (Rank r : Rank.values()) {
            ItemStack icon = item(r.icon, Component.text("Rang: " + r.label, r.color, TextDecoration.BOLD),
                    r.prefix.append(Component.text(name, r.color)),
                    Component.empty(),
                    r == rank ? Component.text("✔ Ausgewählt", NamedTextColor.GREEN)
                            : hint(choose ? "Klick zum Auswählen" : "Nicht wählbar"));
            if (r == rank) {
                ItemMeta m = icon.getItemMeta();
                m.setEnchantmentGlintOverride(true);
                icon.setItemMeta(m);
            }
            inventory.setItem(r.slot, icon);
        }

        inventory.setItem(40, item(Material.AMETHYST_SHARD, title("Alles zufällig"),
                line("Neuer Name, Skin" + (choose ? " und Rang." : "."))));
        inventory.setItem(47, item(Material.BARRIER, Component.text("Nick entfernen", NamedTextColor.RED, TextDecoration.BOLD),
                line("Alles wird wieder wie vorher."), line("Geht auch mit /unnick")));
        inventory.setItem(49, item(Material.LIME_CONCRETE, Component.text("✔ Aktivieren", NamedTextColor.GREEN, TextDecoration.BOLD),
                line("Nick jetzt benutzen.")));
        inventory.setItem(51, item(Material.BOOK, title("So geht's"),
                line("1. Name wählen"), line("2. Skin wählen"), line("3. Rang wählen"), line("4. Auf \"Aktivieren\" klicken"),
                Component.empty(), line("/nick  = alles zufällig"), line("/unnick = zurück zu dir")));
        inventory.setItem(53, item(Material.ARROW, title("Schließen")));
    }

    void click(int slot, boolean right) {
        boolean choose = plugin.getConfig().getBoolean("rang-im-menue-waehlbar", true);
        switch (slot) {
            case 19 -> plugin.ask(player, this, "Schreib deinen Nick-Namen in den Chat.", text -> {
                String problem = plugin.nicks.problem(player, text);
                if (problem != null) plugin.tell(player, problem, NamedTextColor.RED);
                else name = text;
                open();
            });
            case 21 -> name = plugin.nicks.randomName(player);
            case 23 -> {
                if (right) skin = null;
                else plugin.ask(player, this, "Von welchem Spieler soll der Skin sein? Schreib den Namen in den Chat.",
                        text -> plugin.loadSkin(player, text, found -> {
                            if (found != null) skin = found;
                            else plugin.tell(player, "Skin nicht gefunden.", NamedTextColor.RED);
                            open();
                        }));
            }
            case 25 -> plugin.loadSkin(player, plugin.randomSkinOwner(), found -> {
                if (found != null) skin = found;
                else plugin.tell(player, "Skin konnte nicht geladen werden.", NamedTextColor.RED);
                draw();
            });
            case 40 -> {
                name = plugin.nicks.randomName(player);
                if (choose) rank = plugin.randomRank();
                plugin.loadSkin(player, plugin.randomSkinOwner(), found -> {
                    if (found != null) skin = found;
                    draw();
                });
            }
            case 47 -> {
                player.closeInventory();
                plugin.unnick(player);
                return;
            }
            case 49 -> {
                player.closeInventory();
                String problem = plugin.nicks.problem(player, name);
                if (problem != null) {
                    plugin.tell(player, problem, NamedTextColor.RED);
                    return;
                }
                plugin.activate(player, name, rank, skin);
                return;
            }
            case 53 -> {
                player.closeInventory();
                return;
            }
            default -> {
                Rank picked = null;
                for (Rank r : Rank.values()) if (r.slot == slot) picked = r;
                if (picked == null || !choose) return;
                rank = picked;
            }
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        if (slot != 19 && slot != 23) draw();
        else if (slot == 23 && right) draw();
    }

    private static Component title(String text) {
        return Component.text(text, ICE, TextDecoration.BOLD);
    }

    private static Component line(String text) {
        return Component.text(text, NamedTextColor.GRAY);
    }

    private static Component hint(String text) {
        return Component.text(text, NamedTextColor.DARK_GRAY);
    }

    private static ItemStack item(Material material, Component name, Component... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        List<Component> lines = new ArrayList<>();
        for (Component c : lore) lines.add(c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        stack.setItemMeta(meta);
        return stack;
    }
}
