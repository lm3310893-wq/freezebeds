package de.freezenick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

public enum Rank {
    DEFAULT(Material.LIGHT_GRAY_DYE, 29),
    FREEZEPLUS(Material.BLUE_ICE, 30),
    MEDIA(Material.MAGENTA_DYE, 31),
    FAMOUS(Material.GOLD_INGOT, 32),
    HELPER(Material.EMERALD, 33);

    final Material icon;
    final int slot;
    String label;
    Component prefix = Component.empty();
    NamedTextColor color = NamedTextColor.GRAY;

    Rank(Material icon, int slot) {
        this.icon = icon;
        this.slot = slot;
        this.label = name();
    }

    String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    static Rank of(String s) {
        for (Rank r : values()) if (r.key().equalsIgnoreCase(s)) return r;
        return DEFAULT;
    }
}
