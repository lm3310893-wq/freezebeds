package de.freezebeds;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Rechnet die Animationen aus. Zeit in Ticks. */
public final class CosmeticMath {
    public interface Sink {
        void vertex(float x, float y, float z, int color);
    }

    private static float rad(float deg) {
        return deg * (float) Math.PI / 180f;
    }

    private static void rotateAround(Matrix4f m, float x, float y, float z, float rx, float ry, float rz) {
        m.translate(x / 16f, y / 16f, z / 16f);
        m.rotateZ(rad(rz)).rotateY(rad(ry)).rotateX(rad(rx));
        m.translate(-x / 16f, -y / 16f, -z / 16f);
    }

    /** base = Matrix des Körperteils (Kopf oder Körper). speed = Laufgeschwindigkeit 0..1 */
    public static void emit(Cosmetic c, Matrix4f base, float age, float speed, Sink raw) {
        // Gold-Capes und Gold-Flügel: ein Glanz läuft darüber
        boolean shine = (c.slot() == Cosmetic.Slot.CAPE || c.slot() == Cosmetic.Slot.WINGS)
                && Rarity.of(c) == Rarity.GOLD;
        Sink out = !shine ? raw : (x, y, z, color) -> raw.vertex(x, y, z,
                lighten(color, (float) Math.pow(Math.max(0, Math.sin(age * 0.12f - y * 3 - x * 4)), 24) * 0.4f));
        switch (c.slot()) {
            case WINGS -> {
                float flap = 24 + (float) Math.sin(age * 0.14f) * (14 + speed * 10);
                float tip = (float) Math.sin(age * 0.14f - 0.9f) * 16;
                for (int side : new int[]{1, -1}) {
                    Matrix4f wing = new Matrix4f(base).translate(0, 2 / 16f, 2.4f / 16f).scale(side, 1, 1)
                            .rotateY(rad(-flap));
                    Matrix4f outer = new Matrix4f(wing);
                    rotateAround(outer, 7, 0, 0, 0, -tip, 0);
                    for (Cosmetic.Part p : c.parts()) {
                        // Alles, was außen liegt, klappt zusätzlich nach
                        boolean far = p.rz() == 0 ? (p.x1() + p.x2()) / 2 > 7 : p.px() >= 6.5f;
                        part(far ? outer : wing, p, out);
                    }
                }
            }
            case CAPE -> {
                CapeArt.Design design = CapeArt.ALL.get(c.id());
                if (design != null) {
                    cloth(design, base, age, speed, out);
                    break;
                }
                Matrix4f m = new Matrix4f(base);
                rotateAround(m, 0, 0, 2.3f, 5 + Math.min(speed, 1) * 48, 0, 0);
                for (Cosmetic.Part p : c.parts()) {
                    // Wellenbewegung, unten stärker
                    float wave = (float) Math.sin(age * 0.18f - p.y1() * 0.4f) * p.y1() / 16f * (0.7f + speed);
                    part(new Matrix4f(m).translate(0, 0, wave / 16f), p, out);
                }
            }
            case AURA -> {
                Matrix4f m = new Matrix4f(base).rotateY(age * 0.06f)
                        .translate(0, (float) Math.sin(age * 0.1f) / 16f, 0);
                for (Cosmetic.Part p : c.parts()) part(m, p, out);
            }
            case PET -> {
                Matrix4f m = new Matrix4f(base).translate(-1 / 16f, -Math.abs((float) Math.sin(age * 0.12f)) / 16f, 0);
                for (Cosmetic.Part p : c.parts()) part(m, p, out);
            }
            default -> {
                Matrix4f m = new Matrix4f(base);
                if (c.id().equals("float_crystal")) {
                    m.translate(0, (float) Math.sin(age * 0.1f) / 16f, 0).rotateY(age * 0.05f);
                }
                for (Cosmetic.Part p : c.parts()) part(m, p, out);
            }
        }
    }

    /** Glatter, wehender Stoff: außen das Bild, innen das Futter. */
    private static void cloth(CapeArt.Design d, Matrix4f base, float age, float speed, Sink out) {
        Matrix4f m = new Matrix4f(base);
        rotateAround(m, 0, 0, 2.3f, 5 + Math.min(speed, 1) * 48, 0, 0);
        float[] y = new float[CapeArt.ROWS + 1], z = new float[CapeArt.ROWS + 1];
        for (int row = 0; row <= CapeArt.ROWS; row++) {
            y[row] = row * 16f / CapeArt.ROWS;
            float down = y[row] / 16f;
            z[row] = (float) Math.sin(age * 0.18f - y[row] * 0.45f) * down * (0.75f + speed) + down * down * 0.9f;
        }
        for (int row = 0; row < CapeArt.ROWS; row++) {
            // Falten: Stoff, der nach außen kippt, ist heller
            float fold = 1 + Math.max(-0.22f, Math.min(0.18f, (z[row + 1] - z[row]) * 0.9f - 0.04f));
            float y1 = y[row], y2 = y[row + 1], outer1 = 3 + z[row], outer2 = 3 + z[row + 1];
            float inner1 = 2.4f + z[row], inner2 = 2.4f + z[row + 1];
            for (int col = 0; col < CapeArt.COLS; col++) {
                // Spalte 0 liegt von hinten gesehen links
                float x1 = 5 - col * 10f / CapeArt.COLS, x2 = 5 - (col + 1) * 10f / CapeArt.COLS;
                float ripple = fold * (1 + 0.06f * (float) Math.sin(col * 0.75f + 0.6f));
                strip(m, out, scaled(d.at(col, row), ripple), x1, y1, outer1, x2, y1, outer1, x2, y2, outer2, x1, y2, outer2);
            }
            strip(m, out, scaled(d.lining(), fold * 0.85f), 5, y1, inner1, -5, y1, inner1, -5, y2, inner2, 5, y2, inner2);
            // Seitenkanten
            strip(m, out, scaled(d.at(0, row), 0.7f), 5, y1, inner1, 5, y1, outer1, 5, y2, outer2, 5, y2, inner2);
            strip(m, out, scaled(d.at(CapeArt.COLS - 1, row), 0.7f), -5, y1, inner1, -5, y1, outer1, -5, y2, outer2,
                    -5, y2, inner2);
        }
        float end = z[CapeArt.ROWS];
        strip(m, out, scaled(d.lining(), 1.1f), 5, 0, 2.4f, -5, 0, 2.4f, -5, 0, 3, 5, 0, 3);
        strip(m, out, scaled(d.lining(), 0.7f), 5, 16, 2.4f + end, -5, 16, 2.4f + end, -5, 16, 3 + end, 5, 16, 3 + end);
    }

    private static void strip(Matrix4f m, Sink out, int color, float... p) {
        for (int i = 0; i < p.length; i++) p[i] /= 16f;
        quad(m, out, color, p);
    }

    private static int scaled(int argb, float f) {
        int r = Math.min(255, (int) (((argb >> 16) & 255) * f));
        int g = Math.min(255, (int) (((argb >> 8) & 255) * f));
        int b = Math.min(255, (int) ((argb & 255) * f));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** Tier läuft rechts neben dem Spieler auf dem Boden (y 24 = Füße). */
    public static void walkingPet(Cosmetic c, Matrix4f base, float age, float speed, float sink, Sink out) {
        float walk = Math.min(1, speed * 2);
        float step = Math.abs((float) Math.sin(age * 0.55f)) * walk * 2.2f;
        float breathe = (float) Math.sin(age * 0.12f) * 0.25f * (1 - walk);
        Matrix4f m = new Matrix4f(base).translate(-15 / 16f, (24 - sink - step) / 16f, 1 / 16f)
                .rotateZ(rad((float) Math.sin(age * 0.55f) * walk * 7))
                .scale(1.45f, 1.45f + breathe * 0.1f, 1.45f)
                .translate(6 / 16f, 0, 0);
        for (Cosmetic.Part p : c.parts()) part(m, p, out);
    }

    static void part(Matrix4f base, Cosmetic.Part p, Sink out) {
        Matrix4f m = base;
        if (p.rx() != 0 || p.ry() != 0 || p.rz() != 0) {
            m = new Matrix4f(base);
            rotateAround(m, p.px(), p.py(), p.pz(), p.rx(), p.ry(), p.rz());
        }
        float x1 = p.x1() / 16f, y1 = p.y1() / 16f, z1 = p.z1() / 16f;
        float x2 = p.x2() / 16f, y2 = p.y2() / 16f, z2 = p.z2() / 16f;
        int top = p.color(), side = shade(top, 0.72f), front = shade(top, 0.88f), bottom = shade(top, 0.55f);
        quad(m, out, top, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(m, out, bottom, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
        quad(m, out, front, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        quad(m, out, front, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2);
        quad(m, out, side, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1);
        quad(m, out, side, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
    }

    private static void quad(Matrix4f m, Sink out, int color, float... p) {
        Vector3f v = new Vector3f();
        for (int i = 0; i < 12; i += 3) {
            m.transformPosition(p[i], p[i + 1], p[i + 2], v);
            out.vertex(v.x, v.y, v.z, color);
        }
    }

    private static int lighten(int argb, float f) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        r += (int) ((255 - r) * f);
        g += (int) ((255 - g) * f);
        b += (int) ((255 - b) * f);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static int shade(int argb, float f) {
        int r = (int) (((argb >> 16) & 255) * f);
        int g = (int) (((argb >> 8) & 255) * f);
        int b = (int) ((argb & 255) * f);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
