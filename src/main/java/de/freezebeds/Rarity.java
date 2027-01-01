package de.freezebeds;

import java.util.Set;

/** Seltenheit = Rahmenfarbe im Menü. Die Reihenfolge hier ist die Reihenfolge der Karten. */
public enum Rarity {
    GOLD("Gold", 0xFFFFC52E, 0xFF6E4E0C),
    PURPLE("Lila", 0xFFB266FF, 0xFF43206E),
    BLUE("Blau", 0xFF3FA0FF, 0xFF123E72),
    GREEN("Grün", 0xFF45D070, 0xFF125330);

    public final String label;
    public final int border, glow;

    Rarity(String label, int border, int glow) {
        this.label = label;
        this.border = border;
        this.glow = glow;
    }

    private static final Set<String> LEGENDS = Set.of(
            "wings_angel", "wings_phoenix", "wings_gold", "wings_galaxy", "wings_dragon",
            "v_angel_blackgold", "v_angel_gold", "v_dragon_gold", "v_crystal_gold",
            "pet_dragon", "v_pdragon_gold", "v_pfox_gold", "v_pcube_gold",
            "crown", "crown_gold", "halo", "v_tophat_blackgold", "aura_magic", "icesword");

    public static Rarity of(Cosmetic c) {
        String id = c.id();
        if (id.startsWith("cape_g_") || LEGENDS.contains(id)) return GOLD;
        if (id.startsWith("cape_p_")) return PURPLE;
        if (id.startsWith("cape_b_")) return BLUE;
        if (id.startsWith("cape_n_")) return GREEN;
        if (id.startsWith("v_")) {
            if (id.startsWith("v_angel_") || id.startsWith("v_dragon_") || id.startsWith("v_pdragon_")) return PURPLE;
            if (id.startsWith("v_crystal_") || id.startsWith("v_moth_") || id.startsWith("v_wizard_")
                    || id.startsWith("v_pfox_")) return BLUE;
            return GREEN;
        }
        // selbst gezeichnete Teile
        return switch (c.slot()) {
            case WINGS, CAPE -> PURPLE;
            case PET, AURA, HAT -> BLUE;
            case FACE, NECK -> GREEN;
        };
    }
}
