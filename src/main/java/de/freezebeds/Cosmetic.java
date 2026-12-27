package de.freezebeds;

import java.util.ArrayList;
import java.util.List;

/**
 * Alle Cosmetics. Jedes besteht aus Quadern in Pixeln des Spielermodells
 * (y zeigt nach unten; Kopf: y -8..0, Körper: y 0..12, Rücken bei z = +2).
 * Neues Cosmetic = einfach eine neue Zeile.
 */
public record Cosmetic(String id, String name, Slot slot, List<Box> boxes) {
    public enum Slot {
        HAT("Hut"), FACE("Gesicht"), NECK("Hals"), CAPE("Umhang"), WINGS("Flügel");

        public final String label;

        Slot(String label) {
            this.label = label;
        }
    }

    public record Box(float x1, float y1, float z1, float x2, float y2, float z2, int color) {}

    private static Box b(float x1, float y1, float z1, float x2, float y2, float z2, int rgb) {
        return new Box(x1, y1, z1, x2, y2, z2, 0xFF000000 | rgb);
    }

    public static final List<Cosmetic> ALL = new ArrayList<>();

    private static void add(String id, String name, Slot slot, Box... boxes) {
        ALL.add(new Cosmetic(id, name, slot, List.of(boxes)));
    }

    static {
        add("santa", "Weihnachtsmütze", Slot.HAT,
                b(-4.6f, -9.5f, -4.6f, 4.6f, -8, 4.6f, 0xFFFFFF),
                b(-3.5f, -11.5f, -3.5f, 3.5f, -9.5f, 3.5f, 0xD32F2F),
                b(-1.5f, -13.5f, -1, 3, -11.5f, 3, 0xD32F2F),
                b(2, -14, 1, 4.5f, -11.5f, 3.5f, 0xFFFFFF));
        add("crown", "Eiskrone", Slot.HAT,
                b(-4.4f, -10, -4.4f, 4.4f, -8.5f, 4.4f, 0x7FD4FF),
                b(-4.4f, -12.5f, -4.4f, -2.8f, -10, -2.8f, 0xC8EFFF),
                b(2.8f, -12.5f, -4.4f, 4.4f, -10, -2.8f, 0xC8EFFF),
                b(-4.4f, -12.5f, 2.8f, -2.8f, -10, 4.4f, 0xC8EFFF),
                b(2.8f, -12.5f, 2.8f, 4.4f, -10, 4.4f, 0xC8EFFF),
                b(-0.8f, -13.5f, -4.4f, 0.8f, -10, -2.8f, 0xFFFFFF));
        add("tophat", "Zylinder", Slot.HAT,
                b(-5.5f, -9, -5.5f, 5.5f, -8, 5.5f, 0x20242B),
                b(-3.5f, -15, -3.5f, 3.5f, -9, 3.5f, 0x20242B),
                b(-3.6f, -11, -3.6f, 3.6f, -9.8f, 3.6f, 0x4FA8E0));
        add("halo", "Heiligenschein", Slot.HAT,
                b(-4, -12, -4, 4, -11.2f, -2.8f, 0xFFE066),
                b(-4, -12, 2.8f, 4, -11.2f, 4, 0xFFE066),
                b(-4, -12, -2.8f, -2.8f, -11.2f, 2.8f, 0xFFE066),
                b(2.8f, -12, -2.8f, 4, -11.2f, 2.8f, 0xFFE066));
        add("cat", "Katzenohren", Slot.HAT,
                b(-4.5f, -11, -1, -1.5f, -8, 0.5f, 0x333333),
                b(1.5f, -11, -1, 4.5f, -8, 0.5f, 0x333333));
        add("horns", "Rentiergeweih", Slot.HAT,
                b(-3.5f, -12, -0.5f, -2.5f, -8, 0.5f, 0x8B5A2B),
                b(2.5f, -12, -0.5f, 3.5f, -8, 0.5f, 0x8B5A2B),
                b(-6, -11, -0.5f, -3.5f, -10, 0.5f, 0x8B5A2B),
                b(3.5f, -11, -0.5f, 6, -10, 0.5f, 0x8B5A2B));

        add("shades", "Sonnenbrille", Slot.FACE,
                b(-4.2f, -4.6f, -4.7f, -0.7f, -2.8f, -4.3f, 0x101010),
                b(0.7f, -4.6f, -4.7f, 4.2f, -2.8f, -4.3f, 0x101010),
                b(-0.7f, -4.3f, -4.7f, 0.7f, -3.7f, -4.3f, 0x101010));
        add("goggles", "Skibrille", Slot.FACE,
                b(-4.6f, -5.2f, -4.8f, 4.6f, -2.6f, -4.3f, 0xFF8C1A),
                b(-4.7f, -4.4f, -4.3f, -4.2f, -3.4f, 4.6f, 0x222222),
                b(4.2f, -4.4f, -4.3f, 4.7f, -3.4f, 4.6f, 0x222222),
                b(-4.2f, -4.4f, 4.2f, 4.2f, -3.4f, 4.7f, 0x222222));

        add("scarf_red", "Roter Schal", Slot.NECK,
                b(-4.5f, -0.3f, -2.8f, 4.5f, 2, 2.8f, 0xC62828),
                b(1, 2, -3, 3.2f, 8, -2.4f, 0xC62828));
        add("scarf_ice", "Eisschal", Slot.NECK,
                b(-4.5f, -0.3f, -2.8f, 4.5f, 2, 2.8f, 0x64C8F0),
                b(1, 2, -3, 3.2f, 8, -2.4f, 0xE8F8FF));

        add("cape_ice", "Frost-Umhang", Slot.CAPE,
                b(-5, 0, 2.3f, 5, 16, 3, 0x2E86C1),
                b(-1, 4, 3, 1, 12, 3.2f, 0xFFFFFF),
                b(-4, 7, 3, 4, 9, 3.2f, 0xFFFFFF));
        add("cape_night", "Nacht-Umhang", Slot.CAPE,
                b(-5, 0, 2.3f, 5, 16, 3, 0x10182F),
                b(-5, 14, 3, 5, 16, 3.2f, 0x6C5CE7));
        add("cape_red", "Roter Umhang", Slot.CAPE,
                b(-5, 0, 2.3f, 5, 16, 3, 0xB71C1C),
                b(-5, 14, 3, 5, 16, 3.2f, 0xFFD54F));

        // Flügel: nur die rechte Seite, die linke wird gespiegelt
        add("wings_ice", "Eisflügel", Slot.WINGS,
                b(1, 0, 0, 7, 3, 0.6f, 0xD6F4FF),
                b(5, -2, 0, 12, 1, 0.6f, 0xA8E4FF),
                b(3, 3, 0, 9, 6, 0.6f, 0x8FD8FF),
                b(2, 6, 0, 6, 9, 0.6f, 0x6FC4F0));
        add("wings_dark", "Schattenflügel", Slot.WINGS,
                b(1, 0, 0, 7, 3, 0.6f, 0x2A2236),
                b(5, -2, 0, 12, 1, 0.6f, 0x3B2F52),
                b(3, 3, 0, 9, 6, 0.6f, 0x221B2E),
                b(2, 6, 0, 6, 9, 0.6f, 0x17121F));
    }

    public static Cosmetic byId(String id) {
        for (Cosmetic c : ALL) {
            if (c.id().equals(id)) return c;
        }
        return null;
    }
}
