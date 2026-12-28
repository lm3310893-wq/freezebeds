package de.freezebeds;

import org.joml.Matrix4f;

import java.util.List;

/** Eigene End-Kristall-Designs. Maße in Pixeln (16 = 1 Block), Mittelpunkt bei 0. */
public record CrystalStyle(String id, String name, Frame frame, int edge, int core, int accent, int glass) {
    public enum Frame { WIRE, THICK, DOUBLE, CORNERS }

    private static CrystalStyle s(String id, String name, Frame f, int edge, int core, int accent, int glass) {
        return new CrystalStyle(id, name, f, 0xFF000000 | edge, core, accent, glass);
    }

    public static final List<CrystalStyle> ALL = List.of(
            s("frost", "Frost", Frame.DOUBLE, 0xE8F8FF, 0xFF9FE3FF, 0xFFFFFFFF, 0x309FE3FF),
            s("galaxy", "Galaxie", Frame.WIRE, 0x3B2F77, 0xFF4B2FD6, 0xFFB7A6FF, 0x302A1A66),
            s("candy", "Zuckerstange", Frame.THICK, 0xFFFFFF, 0xFFE0E0E0, 0xFFFF6A00, 0x00000000),
            s("snow", "Weißes Gitter", Frame.DOUBLE, 0xF2F2F2, 0x00000000, 0x00000000, 0x00000000),
            s("gold", "Gold", Frame.THICK, 0xFFD54F, 0xFFFFC107, 0xFFFFF3B0, 0x20FFD54F),
            s("toxic", "Neongrün", Frame.WIRE, 0x39FF14, 0x00000000, 0x00000000, 0x00000000),
            s("sunset", "Neongelb", Frame.DOUBLE, 0xFFE234, 0x80FF9F1C, 0xFFFFE234, 0x00000000),
            s("midnight", "Schwarz", Frame.THICK, 0x101014, 0xFF050507, 0xFF8A8A9A, 0x40000000),
            s("amethyst", "Amethyst", Frame.WIRE, 0xD9B8FF, 0xFF8A4FE0, 0xFFE9D5FF, 0x309A5CF0),
            s("rose", "Rosa", Frame.WIRE, 0xFFD6EC, 0xFFFF4FA8, 0xFFFFFFFF, 0x30FF8AC6),
            s("aqua", "Aqua", Frame.WIRE, 0xD8FBFF, 0xFF25C7D9, 0xFFEFFFFF, 0x3040E0F0),
            s("ocean", "Ozean", Frame.CORNERS, 0x5AB4FF, 0xFF1E5FD0, 0xFF9FD0FF, 0x302060C0),
            s("lava", "Lava", Frame.THICK, 0x2A0A05, 0xFFFF5A00, 0xFFFFD000, 0x20FF3000),
            s("blood", "Blutrot", Frame.WIRE, 0xFF4040, 0xFFB00020, 0xFFFF9090, 0x30FF0000),
            s("emerald", "Smaragd", Frame.CORNERS, 0x8CFFC4, 0xFF12A060, 0xFFD0FFE6, 0x3020C070),
            s("ghost", "Glas", Frame.WIRE, 0xEAF2FF, 0x60FFFFFF, 0x00000000, 0x28FFFFFF),
            s("void", "Leere", Frame.DOUBLE, 0xB14CFF, 0xFF14041F, 0xFFD58CFF, 0x00000000),
            s("sand", "Sandstein", Frame.THICK, 0x1A1408, 0xFFE8CF8E, 0xFF6B4F1D, 0x00000000),
            s("silver", "Silber", Frame.CORNERS, 0xD5DDE6, 0xFFB8C4D0, 0xFFFFFFFF, 0x20FFFFFF),
            s("lavender", "Lavendel", Frame.DOUBLE, 0xE6D9FF, 0x90B57BFF, 0xFFFFFFFF, 0x00000000));

    public static CrystalStyle byId(String id) {
        for (CrystalStyle c : ALL) {
            if (c.id.equals(id)) return c;
        }
        return null;
    }

    private static void box(Matrix4f m, CosmeticMath.Sink out, float x1, float y1, float z1, float x2, float y2,
                            float z2, int color) {
        CosmeticMath.part(m, new Cosmetic.Part(x1, y1, z1, x2, y2, z2, color, 0, 0, 0, 0, 0, 0), out);
    }

    private void frame(Matrix4f m, CosmeticMath.Sink out, float h, float t) {
        float reach = frame == Frame.CORNERS ? h * 0.55f : 0;
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                float u = a * h, v = b * h;
                if (frame == Frame.CORNERS) {
                    for (int end = -1; end <= 1; end += 2) {
                        float from = Math.min(end * h, end * (h - reach)), to = Math.max(end * h, end * (h - reach));
                        box(m, out, from, u - t, v - t, to, u + t, v + t, edge);
                        box(m, out, u - t, from, v - t, u + t, to, v + t, edge);
                        box(m, out, u - t, v - t, from, u + t, v + t, to, edge);
                    }
                } else {
                    box(m, out, -h, u - t, v - t, h, u + t, v + t, edge);
                    box(m, out, u - t, -h, v - t, u + t, h, v + t, edge);
                    box(m, out, u - t, v - t, -h, u + t, v + t, h, edge);
                }
            }
        }
    }

    /** base liegt im Mittelpunkt des Kristalls. Zeit in Ticks. */
    public void emit(Matrix4f base, float age, CosmeticMath.Sink out) {
        float turn = age * 3f * (float) Math.PI / 180f;
        Matrix4f outer = new Matrix4f(base).rotateY(turn).rotateX(0.62f).rotateZ(0.79f);
        frame(outer, out, 7.5f, frame == Frame.THICK ? 0.8f : 0.32f);
        if ((glass >>> 24) != 0) box(outer, out, -6.6f, -6.6f, -6.6f, 6.6f, 6.6f, 6.6f, glass);
        Matrix4f inner = new Matrix4f(outer).rotateY(turn).rotateX(0.62f).rotateZ(0.79f);
        if (frame == Frame.DOUBLE) frame(inner, out, 5.6f, 0.28f);
        if ((core >>> 24) != 0) {
            box(inner, out, -3.6f, -3.6f, -3.6f, 3.6f, 3.6f, 3.6f, core);
        }
        if ((accent >>> 24) != 0 && (core >>> 24) != 0) {
            // kleines Zeichen auf jeder Seite des Kerns
            box(inner, out, -1.4f, -1.4f, -3.9f, 1.4f, 1.4f, 3.9f, accent);
            box(inner, out, -3.9f, -1.4f, -1.4f, 3.9f, 1.4f, 1.4f, accent);
            box(inner, out, -1.4f, -3.9f, -1.4f, 1.4f, 3.9f, 1.4f, accent);
        }
    }
}
