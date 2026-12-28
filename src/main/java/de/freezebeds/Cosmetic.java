package de.freezebeds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Alle Cosmetics als 3D-Quader in Pixeln des Spielermodells
 * (y zeigt nach unten; Kopf: y -8..0, Körper: y 0..12, Rücken bei z = +2).
 * Diese Datei hängt bewusst nicht von Minecraft ab.
 */
public record Cosmetic(String id, String name, Slot slot, List<Part> parts) {
    public enum Slot {
        HAT("Hüte"), FACE("Gesicht"), NECK("Körper"), CAPE("Capes"), WINGS("Flügel"), AURA("Auren"), PET("Tiere"), BOOTS("Boots");

        public final String label;

        Slot(String label) {
            this.label = label;
        }
    }

    /** Quader, optional gedreht (Grad) um den Punkt px/py/pz. */
    public record Part(float x1, float y1, float z1, float x2, float y2, float z2, int color,
                       float rx, float ry, float rz, float px, float py, float pz) {}

    public static final List<Cosmetic> ALL = new ArrayList<>();

    public static Cosmetic byId(String id) {
        for (Cosmetic c : ALL) {
            if (c.id().equals(id)) return c;
        }
        return null;
    }

    private static final class B {
        final List<Part> parts = new ArrayList<>();

        static int argb(int c) {
            return (c >>> 24) == 0 ? 0xFF000000 | c : c;
        }

        B box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
            parts.add(new Part(x1, y1, z1, x2, y2, z2, argb(c), 0, 0, 0, 0, 0, 0));
            return this;
        }

        /** Quader um seine eigene Mitte gedreht. */
        B turned(float cx, float cy, float cz, float w, float h, float d, int c, float rx, float ry, float rz) {
            parts.add(new Part(cx - w / 2, cy - h / 2, cz - d / 2, cx + w / 2, cy + h / 2, cz + d / 2, argb(c),
                    rx, ry, rz, cx, cy, cz));
            return this;
        }

        /** Stab, der bei (x,y) beginnt und im Winkel (0 = rechts, 90 = unten) verläuft. */
        B beam(float x, float y, float z, float length, float thick, float depth, float angle, int c) {
            parts.add(new Part(x, y - thick / 2, z - depth / 2, x + length, y + thick / 2, z + depth / 2, argb(c),
                    0, 0, angle, x, y, z));
            return this;
        }

        /** Kleine dreidimensionale Schneeflocke / Stern. */
        B flake(float x, float y, float z, float r, int c) {
            float t = r * 0.28f;
            box(x - r, y - t / 2, z - t / 2, x + r, y + t / 2, z + t / 2, c);
            box(x - t / 2, y - r, z - t / 2, x + t / 2, y + r, z + t / 2, c);
            box(x - t / 2, y - t / 2, z - r, x + t / 2, y + t / 2, z + r, c);
            return turned(x, y, z, r * 1.3f, t, t, c, 0, 0, 45).turned(x, y, z, r * 1.3f, t, t, c, 0, 0, -45);
        }
    }

    private static void add(String id, String name, Slot slot, B b) {
        ALL.add(new Cosmetic(id, name, slot, List.copyOf(b.parts)));
    }

    // ---------------------------------------------------------------- Flügel (rechte Seite, links wird gespiegelt)

    private static B feathers(int inner, int middle, int outer, int bone) {
        B b = new B();
        b.beam(0.5f, 1, 0, 7, 1.4f, 1.4f, -28, bone).beam(6.6f, -2.3f, 0, 9, 1.1f, 1.1f, -4, bone);
        for (int i = 0; i < 11; i++) {
            float x = 1.5f + i * 1.35f;
            float y = i < 5 ? 0.6f - i * 0.65f : -2.3f - (i - 5) * 0.1f;
            float angle = 100 - i * 5.5f;
            b.beam(x, y, 0.2f, 6 + i * 0.85f, 1.5f, 0.35f, angle, outer);
            b.beam(x, y, 0.6f, 4 + i * 0.55f, 1.6f, 0.35f, angle - 3, middle);
            b.beam(x, y, 1.0f, 2.4f + i * 0.2f, 1.7f, 0.35f, angle - 6, inner);
        }
        return b;
    }

    private static B bat(int bone, int skin, int claw) {
        B b = new B();
        b.beam(0.5f, 1, 0, 8, 1.3f, 1.3f, -35, bone);
        float ex = 7, ey = -3.6f;
        b.turned(ex, ey - 1.2f, 0, 0.8f, 2.2f, 0.8f, claw, 0, 0, 20);
        float[] angles = {-8, 28, 62, 98};
        float[] lengths = {12, 11.5f, 10, 8.5f};
        for (int i = 0; i < 4; i++) {
            b.beam(ex, ey, 0, lengths[i], 0.8f, 0.8f, angles[i], bone);
        }
        for (float a = -4; a < 100; a += 7) {
            float near = Math.abs(((a + 8) % 35) / 35f - 0.5f) * 2; // eingebuchteter Rand
            b.beam(ex, ey, 0.1f, 6.5f + near * 3.5f - a * 0.02f, 1.3f, 0.2f, a, skin);
        }
        for (int i = 0; i < 6; i++) {
            b.box(1 + i, -0.5f - i * 0.55f, -0.1f, 2 + i, 6.5f - i * 0.6f, 0.15f, skin);
        }
        return b;
    }

    private static B crystal(int a, int c, int core) {
        B b = new B();
        float[] angle = {-62, -40, -20, 0, 22, 46, 70};
        float[] length = {9, 13, 15, 14, 11.5f, 9, 6.5f};
        for (int i = 0; i < angle.length; i++) {
            double r = Math.toRadians(angle[i]);
            float x = 2.2f + (float) Math.cos(r) * 2, y = 2 + (float) Math.sin(r) * 2;
            int col = i % 2 == 0 ? a : c;
            b.beam(x, y, 0.3f, length[i] * 0.75f, 1.8f, 1.1f, angle[i], col);
            b.beam(x, y, 0.3f, length[i], 0.8f, 0.5f, angle[i], col);
            b.beam(x, y, 0.9f, length[i] * 0.45f, 0.6f, 0.4f, angle[i], core);
        }
        return b;
    }

    private static B butterfly(int rim, int fill, int dot) {
        B b = new B();
        float[] upper = {4, 7.5f, 10, 11.5f, 12, 11, 9, 6};
        for (int i = 0; i < upper.length; i++) {
            float y = -8 + i * 1.3f;
            b.box(1, y, 0, 1 + upper[i], y + 1.3f, 0.5f, rim);
            if (i > 0 && i < upper.length - 1) b.box(2, y, -0.5f, upper[i] - 0.5f, y + 1.3f, 1.0f, fill);
        }
        float[] lower = {7, 8.5f, 8, 6.5f, 4};
        for (int i = 0; i < lower.length; i++) {
            float y = 2.6f + i * 1.3f;
            b.box(1, y, 0, 1 + lower[i], y + 1.3f, 0.5f, rim);
            if (i < lower.length - 1) b.box(2, y, -0.5f, lower[i] - 0.4f, y + 1.3f, 1.0f, fill);
        }
        b.box(8, -5, -0.8f, 10, -3, 1.3f, dot).box(5, 4.5f, -0.8f, 6.5f, 6, 1.3f, dot);
        return b;
    }

    private static B mech(int metal, int dark, int light) {
        B b = new B();
        b.beam(0.5f, 1, 0.3f, 8, 1.6f, 1.6f, -30, dark).turned(7.5f, -3, 0.3f, 2.4f, 2.4f, 2, light, 0, 0, 45);
        for (int i = 0; i < 6; i++) {
            float angle = -5 + i * 21;
            b.beam(7.5f, -3, 0.3f + i * 0.15f, 11 - i * 0.8f, 1.6f, 0.4f, angle, metal);
            b.beam(7.5f, -3, 0.65f + i * 0.15f, 8 - i * 0.7f, 0.4f, 0.2f, angle, light);
        }
        return b;
    }

    private static B flakeWings(int main, int tip) {
        B b = new B();
        float cx = 9, cy = -1;
        b.beam(0.5f, 2, 0, 9, 1, 1, -18, main);
        for (int i = 0; i < 6; i++) {
            float a = i * 60 - 30;
            b.beam(cx, cy, 0, 8, 0.9f, 0.6f, a, main);
            double r = Math.toRadians(a);
            float mx = cx + (float) Math.cos(r) * 4.5f, my = cy + (float) Math.sin(r) * 4.5f;
            b.beam(mx, my, 0, 3, 0.6f, 0.5f, a - 45, tip).beam(mx, my, 0, 3, 0.6f, 0.5f, a + 45, tip);
        }
        return b.flake(cx, cy, 0.6f, 2, tip);
    }

    // ---------------------------------------------------------------- Umhänge (Pixelbilder, 10 x 16)

    private static void cape(String id, String name, int base, int c1, int c2, String... art) {
        B b = new B();
        for (int row = 0; row < 16; row++) {
            String line = row < art.length && !art[row].isEmpty() ? art[row] : "..........";
            int start = 0;
            for (int col = 1; col <= 10; col++) {
                if (col == 10 || line.charAt(col) != line.charAt(start)) {
                    char ch = line.charAt(start);
                    int color = ch == '#' ? c1 : ch == '+' ? c2 : base;
                    b.box(-5 + start, row, 2.3f, -5 + col, row + 1, 3.0f, color);
                    start = col;
                }
            }
        }
        add(id, name, Slot.CAPE, b);
    }

    private static final String[] SNOWFLAKE = {"", "", "....##....", ".#..##..#.", "..#.##.#..", "...####...",
            "##########", "##########", "...####...", "..#.##.#..", ".#..##..#.", "....##....", "", "++++++++++"};
    private static final String[] PEAKS = {"", "..++......", "..++......", "", "......#...", ".....###..",
            "..#..###..", ".###.#+#+.", ".###+++++.", "#+++++++++", "++++++++++", "++++++++++"};
    private static final String[] AURORA = {"", "#.........", "##...+....", ".##..++...", "..##..++..",
            "...##..++.", "....##..++", "#....##..+", "##....##..", ".##....##.", "..##....##", "...##....#"};
    private static final String[] FLAME = {"", "", "", "", "....#.....", "....##....", "...###..#.", ".#.####.#.",
            ".####+###.", "###+++###.", "##++++++##", "##++++++##", "###++++###", ".########."};
    private static final String[] HEART = {"", "", "", ".##....##.", "####..####", "##########", "##++######",
            ".########.", "..######..", "...####...", "....##...."};
    private static final String[] BOLT = {"", "......###.", ".....###..", "....###...", "...###....",
            "..#######.", ".....###..", "....###...", "...##.....", "..##......", "..#......."};
    private static final String[] MOON = {"", "...###....", "..##...+..", ".##.......", ".##.....+.",
            ".##.......", ".###......", "..####.##.", "...#####..", "", ".+.....+..", "", "....+....."};
    private static final String[] STRIPES = {"##########", "##########", "", "", "++++++++++", "++++++++++", "", "",
            "##########", "##########", "", "", "++++++++++", "++++++++++"};
    private static final String[] GEM = {"", "", "....##....", "...#++#...", "..#++++#..", ".#++##++#.",
            ".#+####+#.", "..#+##+#..", "...#++#...", "....##...."};

    private record Hue(String id, String prefix, int light, int mid, int dark) {}

    private static final Hue[] HUES = {
            new Hue("shadow", "Schatten", 0xB57BFF, 0x6A35C0, 0x23103F),
            new Hue("blood", "Blut", 0xFF5A5A, 0xC01822, 0x4A060C),
            new Hue("blackgold", "Schwarzgold", 0xFFD54F, 0x4A3B14, 0x15120A),
            new Hue("neon", "Neon", 0x6FFFF0, 0x10B8C8, 0x07363F),
            new Hue("star", "Sternen", 0xF0B0FF, 0x9A3CE0, 0x2E0E55),
            new Hue("ember", "Glut", 0xFFD070, 0xFF6A10, 0x7A2400),
            new Hue("ice", "Eis", 0xFFFFFF, 0xA8E4FF, 0x3F8FD0),
            new Hue("toxic", "Gift", 0xC6FF6A, 0x3CC81E, 0x10480C),
            new Hue("thunder", "Donner", 0x8AB8FF, 0x2458D8, 0x0A1A55),
            new Hue("obsidian", "Obsidian", 0x8A6CC8, 0x3A2A5E, 0x0E0818),
            new Hue("gold", "Gold", 0xFFF3B0, 0xFFC93C, 0x9A6A08),
            new Hue("ghost", "Geister", 0xE0FFFF, 0x5FE0E0, 0x1C7A80),
            new Hue("rose", "Rosen", 0xFFD6EC, 0xFF5AA8, 0x8A1E52),
            new Hue("snow", "Schnee", 0xFFFFFF, 0xE4ECF6, 0x9AA8BC),
    };

    // ---------------------------------------------------------------- alle Einträge

    static {
        hats();
        faces();
        bodies();
        capes();
        wings();
        auras();
        pets();
        boots();
        variants();
        legends();
        petVariants();
    }

    // ---------------------------------------------------------------- Gold-Capes (# = Motiv, + = Rand)

    private static void legend(String id, String name, int base, int motif, String... middle) {
        String[] art = new String[16];
        art[0] = "++++++++++";
        art[15] = "++++++++++";
        for (int i = 0; i < 14; i++) {
            String line = i < middle.length && !middle[i].isEmpty() ? middle[i] : "........";
            art[i + 1] = "+" + line + "+";
        }
        cape("leg_" + id, name, base, motif, 0xFFFFC52E, art);
    }

    private static void legends() {
        legend("dragon", "Drachenkönig", 0xFF1A0A0A, 0xFFFF4A2A,
                "", "#......#", "##....##", ".##..##.", ".######.", "##.##.##", "########", ".######.",
                "..####..", "..#..#..", "...##...");
        legend("phoenix", "Phönixkönig", 0xFF2A0C04, 0xFFFF9A1A,
                "", "#......#", "#......#", "##.##.##", "########", ".######.", "..####..", "...##...",
                "..####..", ".#.##.#.", "#..##..#", "...##...");
        legend("crown", "Königscape", 0xFF3A0F5C, 0xFFFFE066,
                "", "", "", "#..##..#", "##.##.##", "########", "########", "", "########", "",
                "...##...", "..####..", "...##...");
        legend("wolf", "Frostwolf", 0xFF0A1A38, 0xFFE8F6FF,
                "", "#......#", "##....##", "###..###", "########", "#..##..#", "########", "###..###",
                ".##..##.", "..####..", "...##...");
        legend("galaxy", "Sternenherrscher", 0xFF0C0626, 0xFFB9A6FF,
                "...#....", ".......#", "..##....", ".####...", "######..", ".####...", "..##..#.", "......##",
                ".#.....#", "....##..", "...####.", "....##..", ".#......");
        legend("skull", "Schattenschädel", 0xFF101014, 0xFFF2F2F2,
                "", "", "..####..", ".######.", "########", "#..##..#", "#..##..#", "########", ".##..##.",
                "..####..", "..#.#.#.");
        legend("sword", "Goldklinge", 0xFF0E2A44, 0xFF9FEAFF,
                "...##...", "...##...", "...##...", "...##...", "...##...", "...##...", "...##...", "...##...",
                "########", "...##...", "...##...", "..####..");
        legend("freeze", "Freeze Legende", 0xFF0B3A66, 0xFFFFFFFF,
                "", "...##...", ".#.##.#.", "..####..", "########", "..####..", ".#.##.#.", "...##...", "",
                ".######.", ".....##.", "..#####.", ".....##.", ".....##.");
    }

    private static void petVariants() {
        for (Hue h : HUES) {
            int light = 0xFF000000 | h.light, mid = 0xFF000000 | h.mid, dark = 0xFF000000 | h.dark;
            recolor("pet_dragon", "v_pdragon_" + h.id, h.prefix + "-Baby",
                    Map.of(0xFF4FB8F0, mid, 0xFF6FCBFF, light, 0xC0BDEBFF, 0xC0000000 | h.light, 0xFF0B1F3A, dark));
            recolor("pet_fox", "v_pfox_" + h.id, h.prefix + "fuchs",
                    Map.of(0xFFF4F8FF, mid, 0xFFFFFFFF, light, 0xFFE6EEF8, light, 0xFFD8E6F5, dark, 0xFF2E86C1, dark));
            recolor("pet_slime", "v_pcube_" + h.id, h.prefix + "würfel",
                    Map.of(0x808FE3FF, 0x80000000 | h.mid, 0xE0E8FBFF, 0xE0000000 | h.light, 0xFF10324E, dark));
        }
    }

    private static void recolor(String source, String id, String name, Map<Integer, Integer> colors) {
        Cosmetic c = byId(source);
        B b = new B();
        for (Part p : c.parts()) {
            b.parts.add(new Part(p.x1(), p.y1(), p.z1(), p.x2(), p.y2(), p.z2(),
                    colors.getOrDefault(p.color(), p.color()), p.rx(), p.ry(), p.rz(), p.px(), p.py(), p.pz()));
        }
        add(id, name, c.slot(), b);
    }

    // ---------------------------------------------------------------- Boots (rechtes Bein, links wird gespiegelt)
    // Bein-Koordinaten: x -2..2 (außen = -x), y 0..12 (12 = Sohle), vorne = -z

    private static B sneaker(int main, int sole, int accent) {
        return new B().box(-2.4f, 9, -2.4f, 2.4f, 11.6f, 2.4f, main).box(-2.4f, 10.4f, -3.6f, 2.4f, 11.6f, -2.4f, main)
                .box(-2.6f, 11.4f, -3.8f, 2.6f, 12.4f, 2.6f, sole).box(-2.6f, 9.8f, -1.4f, -2.4f, 10.6f, 1.8f, accent)
                .box(-1.2f, 9.2f, -2.7f, 1.2f, 9.6f, -2.4f, accent).box(-1.2f, 10, -2.7f, 1.2f, 10.4f, -2.4f, accent);
    }

    private static B knight(int metal, int trim, int gem) {
        return new B().box(-2.5f, 6.5f, -2.5f, 2.5f, 12.4f, 2.5f, metal).box(-2.7f, 6, -2.7f, 2.7f, 7.2f, 2.7f, trim)
                .box(-2.5f, 10.8f, -3.8f, 2.5f, 12.4f, -2.5f, metal).box(-2.7f, 11.8f, -4, 2.7f, 12.5f, 2.7f, trim)
                .turned(0, 8.4f, -2.7f, 1.4f, 1.4f, 0.4f, gem, 0, 0, 45);
    }

    private static B winged(int main, int trim, int wing) {
        B b = new B().box(-2.4f, 8, -2.4f, 2.4f, 12.3f, 2.4f, main).box(-2.4f, 10.8f, -3.5f, 2.4f, 12.3f, -2.4f, main)
                .box(-2.6f, 7.6f, -2.6f, 2.6f, 8.6f, 2.6f, trim);
        for (int i = 0; i < 4; i++) {
            b.beam(-2.6f, 10.2f - i * 0.7f, 0.6f + i * 0.2f, 3 + i * 0.9f, 0.8f, 0.3f, 195 + i * 12, wing);
        }
        return b;
    }

    private static B skate(int main, int lace, int blade) {
        return new B().box(-2.4f, 7.5f, -2.4f, 2.4f, 11.2f, 2.4f, main).box(-2.4f, 9.6f, -3.4f, 2.4f, 11.2f, -2.4f, main)
                .box(-0.9f, 8, -2.7f, 0.9f, 9.4f, -2.4f, lace).box(-0.4f, 11.2f, -2.6f, 0.4f, 12, -1.6f, blade)
                .box(-0.4f, 11.2f, 1, 0.4f, 12, 2, blade).box(-0.3f, 12, -4, 0.3f, 12.6f, 3, blade)
                .turned(0, 11.6f, -4, 0.6f, 1.4f, 0.6f, blade, 30, 0, 0);
    }

    private static B rocket(int main, int trim, int flame) {
        return new B().box(-2.5f, 8, -2.5f, 2.5f, 12.4f, 2.5f, main).box(-2.5f, 10.8f, -3.6f, 2.5f, 12.4f, -2.5f, trim)
                .box(-2.7f, 9, -0.8f, -2.5f, 11, 0.8f, trim).box(-1.8f, 8.5f, 2.5f, 1.8f, 11, 3.8f, trim)
                .box(-1.2f, 11, 2.7f, 1.2f, 12.4f, 3.6f, flame).box(-0.7f, 12.4f, 2.9f, 0.7f, 13.6f, 3.4f, 0xFFFFF3B0);
    }

    private static B fluffy(int main, int inner, int eye) {
        return new B().box(-2.6f, 9.4f, -2.6f, 2.6f, 12.4f, 2.6f, main).box(-2.4f, 10, -4.4f, 2.4f, 12.4f, -2.6f, main)
                .turned(-1.2f, 9.2f, -3.2f, 0.9f, 2.6f, 0.6f, main, -15, 0, -12).turned(1.2f, 9.2f, -3.2f, 0.9f, 2.6f, 0.6f, main, -15, 0, 12)
                .box(-1.4f, 10.6f, -4.6f, -0.6f, 11.4f, -4.4f, eye).box(0.6f, 10.6f, -4.6f, 1.4f, 11.4f, -4.4f, eye)
                .box(-0.4f, 11.4f, -4.7f, 0.4f, 11.9f, -4.4f, inner);
    }

    private static void boots() {
        add("boots_sneaker", "Sneaker", Slot.BOOTS, sneaker(0xF4F6FA, 0xC9D2DE, 0x35B6FF));
        add("boots_knight", "Ritterstiefel", Slot.BOOTS, knight(0x9AA5B1, 0x5A6572, 0xE53935));
        add("boots_wing", "Götterboten", Slot.BOOTS, winged(0xC89B1E, 0xFFD54F, 0xFFFFFF));
        add("boots_skate", "Schlittschuhe", Slot.BOOTS, skate(0xF2F6FF, 0x2E86C1, 0xB8C4D0));
        add("boots_rocket", "Raketenstiefel", Slot.BOOTS, rocket(0x3B4652, 0xC62828, 0xFF8C1A));
        add("boots_bunny", "Hasenpantoffeln", Slot.BOOTS, fluffy(0xFFFFFF, 0xFF9EBB, 0x222222));
    }

    // ---------------------------------------------------------------- Farbvarianten

    private static void variants() {
        String[][] capeArt = {SNOWFLAKE, PEAKS, AURORA, FLAME, HEART, BOLT, MOON, GEM, STRIPES};
        String[] capeNames = {"flocke", "berge", "licht", "flamme", "herz", "blitz", "mond", "juwel", "streifen"};
        for (Hue h : HUES) {
            int light = 0xFF000000 | h.light, mid = 0xFF000000 | h.mid, dark = 0xFF000000 | h.dark;
            add("v_angel_" + h.id, h.prefix + "engel", Slot.WINGS, feathers(light, mid, dark, dark));
            add("v_dragon_" + h.id, h.prefix + "drache", Slot.WINGS, bat(dark, 0xD9000000 | h.mid, light));
            add("v_crystal_" + h.id, h.prefix + "kristall", Slot.WINGS, crystal(0xD9000000 | h.light, 0xD9000000 | h.mid, 0xFFFFFF));
            add("v_moth_" + h.id, h.prefix + "falter", Slot.WINGS, butterfly(dark, mid, light));
            for (int i = 0; i < capeArt.length; i++) {
                String n = capeNames[i];
                cape("v_c" + i + "_" + h.id, h.prefix + n, dark, light, mid, capeArt[i]);
            }
            add("v_sneak_" + h.id, h.prefix + "sneaker", Slot.BOOTS, sneaker(mid, light, dark));
            add("v_knight_" + h.id, h.prefix + "stiefel", Slot.BOOTS, knight(mid, dark, light));
            add("v_hermes_" + h.id, h.prefix + "boten", Slot.BOOTS, winged(dark, mid, light));
            add("v_skate_" + h.id, h.prefix + "kufen", Slot.BOOTS, skate(mid, light, dark));
            add("v_beanie_" + h.id, h.prefix + "mütze", Slot.HAT, new B().box(-4.6f, -9.4f, -4.6f, 4.6f, -6.8f, 4.6f, dark)
                    .box(-4, -11, -4, 4, -9.4f, 4, mid).box(-4.65f, -8.4f, -4.65f, 4.65f, -7.8f, 4.65f, light)
                    .box(-1.6f, -13.6f, -1.6f, 1.6f, -11, 1.6f, light));
            add("v_tophat_" + h.id, h.prefix + "zylinder", Slot.HAT, new B().box(-5.5f, -9, -5.5f, 5.5f, -8.2f, 5.5f, dark)
                    .box(-3.5f, -15, -3.5f, 3.5f, -9, 3.5f, dark).box(-3.6f, -11, -3.6f, 3.6f, -9.6f, 3.6f, light));
            add("v_wizard_" + h.id, h.prefix + "zauberhut", Slot.HAT, new B().box(-6, -8.8f, -6, 6, -8, 6, dark)
                    .box(-4, -11.5f, -4, 4, -8.8f, 4, mid).box(-3, -14, -3, 3, -11.5f, 3, dark)
                    .turned(0.6f, -15.6f, 0.6f, 4, 3, 4, mid, 8, 0, 10).turned(1.8f, -17.6f, 1.6f, 2, 2.6f, 2, dark, 18, 0, 28)
                    .box(-4.1f, -9.9f, -4.1f, 4.1f, -8.9f, 4.1f, light).flake(0, -12.6f, -3.4f, 1, light));
            add("v_phones_" + h.id, h.prefix + "hörer", Slot.HAT, new B().box(-5, -9.4f, -1, 5, -8.4f, 1, dark)
                    .box(-5.2f, -8.4f, -1, -4.3f, -5, 1, dark).box(4.3f, -8.4f, -1, 5.2f, -5, 1, dark)
                    .box(-6, -6, -2, -4.3f, -2, 2, mid).box(4.3f, -6, -2, 6, -2, 2, mid)
                    .box(-6.2f, -4.8f, -0.8f, -6, -3.2f, 0.8f, light).box(6, -4.8f, -0.8f, 6.2f, -3.2f, 0.8f, light));
        }
    }

    private static void wings() {
        add("wings_angel", "Engelsflügel", Slot.WINGS, feathers(0xFFFFFF, 0xEAF2FF, 0xCBD9F0, 0xD8E2F2));
        add("wings_ice", "Eisfedern", Slot.WINGS, feathers(0xE8FBFF, 0x9FE3FF, 0x4FB8F0, 0xC8EFFF));
        add("wings_dark", "Schattenfedern", Slot.WINGS, feathers(0x4A3B66, 0x2C2340, 0x17121F, 0x221B2E));
        add("wings_phoenix", "Phönix", Slot.WINGS, feathers(0xFFF176, 0xFF9800, 0xE53935, 0xB71C1C));
        add("wings_gold", "Goldschwingen", Slot.WINGS, feathers(0xFFF3B0, 0xFFD54F, 0xC89B1E, 0xA97C10));
        add("wings_sakura", "Kirschblüte", Slot.WINGS, feathers(0xFFFFFF, 0xFFC1DA, 0xF06FA6, 0xC2557F));
        add("wings_galaxy", "Galaxie", Slot.WINGS, feathers(0x8EF0FF, 0x7C5CFF, 0x221A5E, 0x3A2A8A));
        add("wings_dragon", "Drachenflügel", Slot.WINGS, bat(0x7A1F1F, 0xD9B33939, 0xEEE0C0));
        add("wings_frostdragon", "Frostdrache", Slot.WINGS, bat(0x2B5F8A, 0xC97FD4FF, 0xFFFFFF));
        add("wings_bat", "Fledermaus", Slot.WINGS, bat(0x14141C, 0xE62A2438, 0x8A8A9A));
        add("wings_ender", "Leerenflügel", Slot.WINGS, bat(0x14081F, 0xC0A142F5, 0xE6B3FF));
        add("wings_crystal", "Eiskristall", Slot.WINGS, crystal(0xD98FE3FF, 0xD95AB4F0, 0xFFFFFF));
        add("wings_amethyst", "Amethyst", Slot.WINGS, crystal(0xD9B57BFF, 0xD97A45D6, 0xF3E5FF));
        add("wings_emerald", "Smaragd", Slot.WINGS, crystal(0xD94CE0A0, 0xD91F9D6B, 0xE0FFF0));
        add("wings_butterfly", "Blauer Falter", Slot.WINGS, butterfly(0x10243E, 0x35B6FF, 0xFFFFFF));
        add("wings_monarch", "Monarchfalter", Slot.WINGS, butterfly(0x2A1608, 0xFF8F1F, 0xFFF0C0));
        add("wings_fairy", "Feenflügel", Slot.WINGS, butterfly(0xB0FFB3F0, 0x60B3F6FF, 0xE0FFFFFF));
        add("wings_mech", "Mech-Flügel", Slot.WINGS, mech(0xB8C4D0, 0x3B4652, 0x3FE0FF));
        add("wings_neon", "Neon-Klingen", Slot.WINGS, mech(0x1A1A2E, 0x0F0F1A, 0xFF2FD0));
        add("wings_flake", "Schneeflocken-Flügel", Slot.WINGS, flakeWings(0xBFE9FF, 0xFFFFFF));
    }

    private static void capes() {
        cape("cape_ice", "Schneeflocke", 0x2E86C1, 0xFFFFFF, 0xBDE6FF, SNOWFLAKE);
        cape("cape_peaks", "Eisberge", 0x0E2A52, 0xFFFFFF, 0x7FC4EA, PEAKS);
        cape("cape_aurora", "Polarlicht", 0x081028, 0x3CF2A0, 0x8A6CFF, AURORA);
        cape("cape_night", "Mondnacht", 0x10182F, 0xFFE9A8, 0xFFFFFF, MOON);
        cape("cape_red", "Flamme", 0x3B0A0A, 0xFF6D00, 0xFFEB3B, FLAME);
        cape("cape_heart", "Herz", 0x2A0F20, 0xFF4F81, 0xFFC1D5, HEART);
        cape("cape_bolt", "Blitz", 0x15151F, 0xFFE234, 0xFFFFFF, BOLT);
        cape("cape_gem", "Frostjuwel", 0x0B1F3A, 0x9FEAFF, 0x35A7E0, GEM);
        cape("cape_candy", "Zuckerstange", 0xFFFFFF, 0xD32F2F, 0x2E7D32, STRIPES);
        cape("cape_gold", "Goldjuwel", 0x20160A, 0xFFD54F, 0xFF9F1C, GEM);
        cape("cape_void", "Leere", 0x0A0612, 0xB14CFF, 0x4A1A7A, AURORA);
        cape("cape_emerald", "Waldberge", 0x0C2A1C, 0xE8FFF2, 0x35B37E, PEAKS);
    }

    private static void hats() {
        add("santa", "Weihnachtsmütze", Slot.HAT, new B()
                .box(-4.6f, -9.5f, -4.6f, 4.6f, -8, 4.6f, 0xFFFFFF).box(-3.8f, -11.3f, -3.8f, 3.8f, -9.5f, 3.8f, 0xD32F2F)
                .turned(0.6f, -12.2f, 0.4f, 5.4f, 2.4f, 5.4f, 0xC62828, 0, 0, 18)
                .turned(3, -13.2f, 0.8f, 3.6f, 1.8f, 3.4f, 0xD32F2F, 0, 0, 48).box(3.5f, -13.6f, -0.4f, 6, -11.2f, 2.1f, 0xFFFFFF));
        B crown = new B().box(-4.5f, -9.8f, -4.5f, 4.5f, -8.3f, -3.6f, 0x7FD4FF).box(-4.5f, -9.8f, 3.6f, 4.5f, -8.3f, 4.5f, 0x7FD4FF)
                .box(-4.5f, -9.8f, -3.6f, -3.6f, -8.3f, 3.6f, 0x7FD4FF).box(3.6f, -9.8f, -3.6f, 4.5f, -8.3f, 3.6f, 0x7FD4FF);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            float h = i % 2 == 0 ? 4 : 2.6f;
            crown.turned((float) Math.sin(a) * 4, -9.8f - h / 2, (float) -Math.cos(a) * 4, 1.3f, h, 1.3f, 0xD8F6FF, 0, 45, 0);
        }
        add("crown", "Eiskrone", Slot.HAT, crown);
        add("crown_gold", "Königskrone", Slot.HAT, new B().box(-4.4f, -10, -4.4f, 4.4f, -8.4f, 4.4f, 0xFFC107)
                .box(-4.4f, -12, -4.4f, -2.8f, -10, -2.8f, 0xFFD54F).box(2.8f, -12, -4.4f, 4.4f, -10, -2.8f, 0xFFD54F)
                .box(-4.4f, -12, 2.8f, -2.8f, -10, 4.4f, 0xFFD54F).box(2.8f, -12, 2.8f, 4.4f, -10, 4.4f, 0xFFD54F)
                .box(-0.9f, -12.8f, -4.5f, 0.9f, -10, -3, 0xFFE082).turned(0, -9.2f, -4.6f, 1.3f, 1.3f, 0.5f, 0xE53935, 0, 0, 45));
        add("tophat", "Zylinder", Slot.HAT, new B().box(-5.5f, -9, -5.5f, 5.5f, -8.2f, 5.5f, 0x20242B)
                .box(-3.5f, -15, -3.5f, 3.5f, -9, 3.5f, 0x20242B).box(-3.6f, -11, -3.6f, 3.6f, -9.6f, 3.6f, 0x4FA8E0));
        B halo = new B();
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            halo.turned((float) Math.sin(a) * 4, -12, (float) Math.cos(a) * 4, 2.2f, 0.8f, 1, 0xFFE066, 0, (float) Math.toDegrees(a), 0);
        }
        add("halo", "Heiligenschein", Slot.HAT, halo);
        add("cat", "Katzenohren", Slot.HAT, new B().turned(-2.8f, -9.2f, -0.5f, 2.6f, 2.6f, 1.2f, 0x2F2F35, 0, 0, 45)
                .turned(2.8f, -9.2f, -0.5f, 2.6f, 2.6f, 1.2f, 0x2F2F35, 0, 0, 45)
                .turned(-2.8f, -9.1f, -1.2f, 1.3f, 1.3f, 0.3f, 0xFF9EBB, 0, 0, 45)
                .turned(2.8f, -9.1f, -1.2f, 1.3f, 1.3f, 0.3f, 0xFF9EBB, 0, 0, 45));
        add("bunny", "Hasenohren", Slot.HAT, new B().turned(-2.2f, -11.5f, 0, 2, 7, 1, 0xFFFFFF, 0, 0, -8)
                .turned(2.2f, -11.5f, 0, 2, 7, 1, 0xFFFFFF, 0, 0, 14).turned(-2.2f, -11.5f, -0.6f, 0.9f, 5.4f, 0.3f, 0xFFB3C7, 0, 0, -8)
                .turned(2.2f, -11.5f, -0.6f, 0.9f, 5.4f, 0.3f, 0xFFB3C7, 0, 0, 14));
        B antlers = new B();
        for (int s : new int[]{-1, 1}) {
            antlers.turned(s * 3.2f, -10.5f, 0, 1, 5.5f, 1, 0x8B5A2B, 0, 0, s * 20)
                    .turned(s * 5, -11, 0, 3.6f, 0.9f, 0.9f, 0x9C6B3A, 0, 0, s * -25)
                    .turned(s * 5.4f, -13.4f, 0, 0.9f, 3, 0.9f, 0xA87B4A, 0, 0, s * 35);
        }
        add("horns", "Rentiergeweih", Slot.HAT, antlers);
        B ice = new B();
        for (int s : new int[]{-1, 1}) {
            ice.turned(s * 3.4f, -9.2f, -1, 2, 3, 2, 0x5AB4F0, 0, 45, s * 30)
                    .turned(s * 4.6f, -11.4f, -1, 1.4f, 3, 1.4f, 0x9FE3FF, 0, 45, s * 18)
                    .turned(s * 4.9f, -13.6f, -1, 0.8f, 2.6f, 0.8f, 0xFFFFFF, 0, 45, s * 2);
        }
        add("horns_ice", "Eishörner", Slot.HAT, ice);
        add("wizard", "Zauberhut", Slot.HAT, new B().box(-6, -8.8f, -6, 6, -8, 6, 0x2B2F77).box(-4, -11.5f, -4, 4, -8.8f, 4, 0x343A96)
                .box(-3, -14, -3, 3, -11.5f, 3, 0x2B2F77).turned(0.6f, -15.6f, 0.6f, 4, 3, 4, 0x343A96, 8, 0, 10)
                .turned(1.8f, -17.6f, 1.6f, 2, 2.6f, 2, 0x2B2F77, 18, 0, 28).box(-4.1f, -9.9f, -4.1f, 4.1f, -8.9f, 4.1f, 0xFFD54F)
                .flake(0, -12.6f, -3.4f, 1, 0xFFE066));
        add("beanie", "Bommelmütze", Slot.HAT, new B().box(-4.6f, -9.4f, -4.6f, 4.6f, -6.8f, 4.6f, 0x1E5F99)
                .box(-4, -11, -4, 4, -9.4f, 4, 0x2E86C1).box(-4.65f, -8.4f, -4.65f, 4.65f, -7.8f, 4.65f, 0xFFFFFF)
                .box(-1.6f, -13.6f, -1.6f, 1.6f, -11, 1.6f, 0xFFFFFF).turned(0, -12.3f, 0, 3.2f, 2.6f, 3.2f, 0xEAF6FF, 0, 45, 0));
        add("phones", "Kopfhörer", Slot.HAT, new B().box(-5, -9.4f, -1, 5, -8.4f, 1, 0x22252C)
                .box(-5.2f, -8.4f, -1, -4.3f, -5, 1, 0x22252C).box(4.3f, -8.4f, -1, 5.2f, -5, 1, 0x22252C)
                .box(-6, -6, -2, -4.3f, -2, 2, 0x35B6FF).box(4.3f, -6, -2, 6, -2, 2, 0x35B6FF));
        add("viking", "Wikingerhelm", Slot.HAT, new B().box(-4.6f, -10.2f, -4.6f, 4.6f, -7.2f, 4.6f, 0x8A94A0)
                .box(-3.4f, -11.6f, -3.4f, 3.4f, -10.2f, 3.4f, 0x9AA5B1).box(-4.8f, -8, -4.8f, 4.8f, -7, 4.8f, 0x6B4A2B)
                .turned(-6, -9.6f, 0, 3.4f, 1.6f, 1.6f, 0xEFE6D0, 0, 0, 20).turned(6, -9.6f, 0, 3.4f, 1.6f, 1.6f, 0xEFE6D0, 0, 0, -20)
                .turned(-7.6f, -11.6f, 0, 1.2f, 3, 1.2f, 0xFFF8E6, 0, 0, -12).turned(7.6f, -11.6f, 0, 1.2f, 3, 1.2f, 0xFFF8E6, 0, 0, 12));
        B flowers = new B();
        int[] colors = {0xFF6F91, 0xFFD54F, 0x8EC5FF, 0xFFFFFF};
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            float x = (float) Math.sin(a) * 4.5f, z = (float) Math.cos(a) * 4.5f;
            flowers.turned(x, -8.3f, z, 3, 0.7f, 1, 0x3E8E41, 0, (float) Math.toDegrees(a), 0).flake(x, -8.9f, z, 1, colors[i % 4]);
        }
        add("flowers", "Blumenkranz", Slot.HAT, flowers);
        add("float_crystal", "Schwebekristall", Slot.HAT, new B().turned(0, -14, 0, 2.6f, 2.6f, 2.6f, 0xD96FD0FF, 45, 0, 45)
                .turned(0, -14, 0, 1.4f, 4.6f, 1.4f, 0xD9BDEBFF, 0, 45, 0).turned(0, -14, 0, 1, 1, 1, 0xFFFFFF, 45, 45, 0));
    }

    private static void faces() {
        add("shades", "Sonnenbrille", Slot.FACE, new B().box(-4.2f, -4.6f, -4.8f, -0.7f, -2.8f, -4.3f, 0x101010)
                .box(0.7f, -4.6f, -4.8f, 4.2f, -2.8f, -4.3f, 0x101010).box(-0.7f, -4.3f, -4.8f, 0.7f, -3.7f, -4.3f, 0x101010));
        add("goggles", "Skibrille", Slot.FACE, new B().box(-4.6f, -5.2f, -5, 4.6f, -2.6f, -4.3f, 0xFF8C1A)
                .box(-4.7f, -4.4f, -4.3f, -4.2f, -3.4f, 4.6f, 0x222222).box(4.2f, -4.4f, -4.3f, 4.7f, -3.4f, 4.6f, 0x222222)
                .box(-4.2f, -4.4f, 4.2f, 4.2f, -3.4f, 4.7f, 0x222222));
        add("visor", "Neon-Visier", Slot.FACE, new B().box(-4.6f, -5, -5, 4.6f, -3, -4.4f, 0xC000F0FF)
                .box(-4.8f, -5.4f, -4.9f, 4.8f, -5, -4.3f, 0xFF2FD0).box(-4.8f, -3, -4.9f, 4.8f, -2.6f, -4.3f, 0xFF2FD0));
        add("mask", "Frostmaske", Slot.FACE, new B().box(-4.3f, -3, -4.7f, 4.3f, 0, -4.2f, 0x2E6F9E)
                .box(-2.5f, -2.3f, -5.1f, 2.5f, -0.5f, -4.7f, 0x9FE3FF).box(-4.5f, -2, -4.2f, -4.1f, -1, 4.3f, 0x1C3D58)
                .box(4.1f, -2, -4.2f, 4.5f, -1, 4.3f, 0x1C3D58));
        add("carrot", "Karottennase", Slot.FACE, new B().box(-1, -3.5f, -6, 1, -1.5f, -4, 0xFF8C1A)
                .box(-0.7f, -3.1f, -7.8f, 0.7f, -1.9f, -6, 0xF57C00).box(-0.4f, -2.8f, -9.2f, 0.4f, -2.2f, -7.8f, 0xEF6C00));
        add("beard", "Weihnachtsbart", Slot.FACE, new B().box(-4, -2.2f, -5, 4, 1.5f, -4.1f, 0xF4F8FF)
                .box(-3, 1.5f, -4.9f, 3, 3.5f, -4.1f, 0xFFFFFF).box(-1.5f, 3.5f, -4.8f, 1.5f, 5, -4.1f, 0xF4F8FF)
                .turned(-1.6f, -2.3f, -5.1f, 3.2f, 1, 0.6f, 0xFFFFFF, 0, 0, -15).turned(1.6f, -2.3f, -5.1f, 3.2f, 1, 0.6f, 0xFFFFFF, 0, 0, 15));
    }

    private static void scarf(String id, String name, int main, int stripe) {
        add(id, name, Slot.NECK, new B().box(-4.6f, -0.4f, -2.9f, 4.6f, 2, 2.9f, main).box(-4.7f, 0.5f, -3, 4.7f, 1.1f, 3, stripe)
                .turned(2.2f, 5, -3, 2.4f, 7, 0.6f, main, -4, 0, -5).turned(2.5f, 7.4f, -3.3f, 2.5f, 0.8f, 0.6f, stripe, -4, 0, -5));
    }

    private static void bodies() {
        scarf("scarf_red", "Roter Schal", 0xC62828, 0xFFFFFF);
        scarf("scarf_ice", "Eisschal", 0x64C8F0, 0xFFFFFF);
        scarf("scarf_night", "Nachtschal", 0x26245C, 0xFFD54F);
        add("backpack", "Rucksack", Slot.NECK, new B().box(-3.5f, 2, 2, 3.5f, 10.5f, 5.5f, 0x2E7D6B)
                .box(-2.5f, 6, 5.5f, 2.5f, 9.5f, 6.6f, 0x3E9C86).box(-3.6f, 1.6f, 1.9f, 3.6f, 4, 5.8f, 0x1F5A4C)
                .box(-0.6f, 3.2f, 5.8f, 0.6f, 4.8f, 6.2f, 0xFFD54F));
        add("icesword", "Eisschwert", Slot.NECK, new B().turned(0, 5, 3.3f, 2, 15, 0.7f, 0x9FE3FF, 0, 0, 40)
                .turned(0, 5, 3.4f, 0.6f, 15, 0.8f, 0xFFFFFF, 0, 0, 40).turned(4.9f, -0.8f, 3.3f, 5, 1.2f, 1.4f, 0x2E6F9E, 0, 0, 40)
                .turned(6.3f, -2.5f, 3.3f, 1.2f, 3.6f, 1.2f, 0x6B4A2B, 0, 0, 40));
        add("bowtie", "Fliege", Slot.NECK, new B().turned(-1.4f, 1, -2.6f, 2.4f, 1.8f, 0.8f, 0xD32F2F, 0, 0, 14)
                .turned(1.4f, 1, -2.6f, 2.4f, 1.8f, 0.8f, 0xD32F2F, 0, 0, -14).box(-0.6f, 0.4f, -3.2f, 0.6f, 1.6f, -2.2f, 0x8E1C1C));
    }

    private static void ring(String id, String name, float y, float radius, int count, float size, int c1, int c2) {
        B b = new B();
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            float h = y + (float) Math.sin(a * 3) * 2.5f;
            b.flake((float) Math.sin(a) * radius, h, (float) Math.cos(a) * radius, i % 2 == 0 ? size : size * 0.65f,
                    i % 2 == 0 ? c1 : c2);
        }
        add(id, name, Slot.AURA, b);
    }

    private static void auras() {
        ring("aura_snow", "Schneewirbel", 6, 13, 10, 1.6f, 0xFFFFFF, 0xBDE6FF);
        ring("aura_stars", "Sternenkreis", -3, 11, 8, 1.4f, 0xFFE066, 0xFFF6C0);
        ring("aura_fire", "Funken", 10, 11, 14, 0.9f, 0xFF7A00, 0xFFD54F);
        ring("aura_magic", "Magie", 4, 12, 12, 1.1f, 0xC77DFF, 0x6FF2FF);
        B shards = new B();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float x = (float) Math.sin(a) * 13, z = (float) Math.cos(a) * 13;
            shards.turned(x, 8, z, 1.8f, 6, 1.8f, 0xC07FD4FF, 0, 45, 0).turned(x, 8, z, 2.4f, 2.4f, 2.4f, 0xE0BDEBFF, 45, 0, 45);
        }
        add("aura_crystals", "Eiskristalle", Slot.AURA, shards);
        B rings = new B();
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            rings.turned((float) Math.sin(a) * 9, 23, (float) Math.cos(a) * 9, 2.4f, 0.5f, 1,
                    i % 2 == 0 ? 0xC09FEAFF : 0xC0FFFFFF, 0, (float) Math.toDegrees(a), 0);
        }
        add("aura_ring", "Frostring", Slot.AURA, rings);
    }

    /** Haustiere sitzen auf der rechten Schulter (x ≈ -6). */
    private static void pets() {
        add("pet_snowman", "Mini-Schneemann", Slot.PET, new B().box(-8, -3.6f, -2, -4, 0, 2, 0xFFFFFF)
                .box(-7.4f, -6.4f, -1.4f, -4.6f, -3.6f, 1.4f, 0xF4FAFF).box(-6.9f, -5.7f, -1.6f, -6.4f, -5.2f, -1.3f, 0x111111)
                .box(-5.6f, -5.7f, -1.6f, -5.1f, -5.2f, -1.3f, 0x111111).box(-6.3f, -5, -2.8f, -5.7f, -4.5f, -1.4f, 0xFF8C1A)
                .box(-7.6f, -7, -1.6f, -4.4f, -6.4f, 1.6f, 0x20242B).box(-7, -8.8f, -1, -5, -7, 1, 0x20242B)
                .box(-7.5f, -3.9f, -1.5f, -4.5f, -3.3f, 1.5f, 0xD32F2F));
        add("pet_penguin", "Pinguin", Slot.PET, new B().box(-7.8f, -5.5f, -1.6f, -4.2f, -0.6f, 1.6f, 0x1B2330)
                .box(-7.2f, -4.4f, -1.9f, -4.8f, -0.9f, -1.5f, 0xFFFFFF).box(-6.6f, -4.8f, -2.6f, -5.4f, -4.2f, -1.6f, 0xFFA000)
                .box(-7.1f, -5.4f, -1.9f, -6.4f, -4.9f, -1.6f, 0xFFFFFF).box(-5.6f, -5.4f, -1.9f, -4.9f, -4.9f, -1.6f, 0xFFFFFF)
                .turned(-8.2f, -3, 0, 0.6f, 3.4f, 1.6f, 0x1B2330, 0, 0, 18).turned(-3.8f, -3, 0, 0.6f, 3.4f, 1.6f, 0x1B2330, 0, 0, -18)
                .box(-7.5f, -0.6f, -2.4f, -6.2f, 0, 0, 0xFFA000).box(-5.8f, -0.6f, -2.4f, -4.5f, 0, 0, 0xFFA000));
        add("pet_fox", "Polarfuchs", Slot.PET, new B().box(-7.8f, -3, -1.5f, -4.2f, 0, 3, 0xF4F8FF)
                .box(-7.9f, -6, -3, -4.1f, -2.8f, 0.2f, 0xFFFFFF).box(-6.7f, -4.2f, -4.4f, -5.3f, -3, -3, 0xE6EEF8)
                .box(-6.3f, -4.3f, -4.7f, -5.7f, -3.8f, -4.3f, 0x222222).box(-7.2f, -5, -3.2f, -6.6f, -4.4f, -2.9f, 0x2E86C1)
                .box(-5.4f, -5, -3.2f, -4.8f, -4.4f, -2.9f, 0x2E86C1).turned(-7.2f, -6.5f, -1.4f, 1.3f, 1.3f, 0.8f, 0xD8E6F5, 0, 0, 45)
                .turned(-4.8f, -6.5f, -1.4f, 1.3f, 1.3f, 0.8f, 0xD8E6F5, 0, 0, 45).turned(-6, -2.8f, 4.2f, 2.2f, 2.2f, 4, 0xFFFFFF, 30, 0, 0));
        add("pet_owl", "Schnee-Eule", Slot.PET, new B().box(-8, -5.6f, -1.8f, -4, -0.6f, 1.8f, 0xF2F4F8)
                .box(-7.4f, -4.8f, -2.2f, -6.2f, -3.6f, -1.8f, 0xFFC107).box(-5.8f, -4.8f, -2.2f, -4.6f, -3.6f, -1.8f, 0xFFC107)
                .box(-7.1f, -4.5f, -2.4f, -6.5f, -3.9f, -2.2f, 0x111111).box(-5.5f, -4.5f, -2.4f, -4.9f, -3.9f, -2.2f, 0x111111)
                .box(-6.3f, -3.6f, -2.6f, -5.7f, -2.8f, -1.8f, 0x555555).box(-8.5f, -4, -1.4f, -8, -1, 1.4f, 0xC9D2DE)
                .box(-4, -4, -1.4f, -3.5f, -1, 1.4f, 0xC9D2DE).box(-7.2f, -0.6f, -1.6f, -4.8f, 0, 0.6f, 0x8A6A3A));
        add("pet_slime", "Eiswürfel", Slot.PET, new B().box(-8, -4.4f, -2, -4, -0.2f, 2, 0x808FE3FF)
                .box(-7, -3.4f, -1, -5, -1.4f, 1, 0xE0E8FBFF).box(-7.2f, -3.4f, -2.2f, -6.4f, -2.6f, -2, 0x10324E)
                .box(-5.6f, -3.4f, -2.2f, -4.8f, -2.6f, -2, 0x10324E));
        add("pet_dragon", "Babydrache", Slot.PET, new B().box(-7.5f, -3.4f, -1.5f, -4.5f, -0.4f, 2.5f, 0x4FB8F0)
                .box(-7.6f, -6, -3, -4.4f, -3.2f, 0, 0x6FCBFF).box(-6.8f, -4.6f, -4.4f, -5.2f, -3.4f, -3, 0x6FCBFF)
                .box(-7.1f, -5.3f, -3.2f, -6.5f, -4.7f, -2.9f, 0x0B1F3A).box(-5.5f, -5.3f, -3.2f, -4.9f, -4.7f, -2.9f, 0x0B1F3A)
                .box(-7.2f, -7.2f, -1, -6.6f, -6, -0.2f, 0xFFFFFF).box(-5.4f, -7.2f, -1, -4.8f, -6, -0.2f, 0xFFFFFF)
                .turned(-9, -4, 1, 3.6f, 2.6f, 0.3f, 0xC0BDEBFF, 0, 0, 25).turned(-3, -4, 1, 3.6f, 2.6f, 0.3f, 0xC0BDEBFF, 0, 0, -25)
                .turned(-6, -1, 4, 1.2f, 1.2f, 3.6f, 0x4FB8F0, -20, 0, 0));
    }
}
