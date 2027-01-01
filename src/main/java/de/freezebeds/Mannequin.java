package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Zeichnet Spieler und Cosmetics ohne Welt. Alles wird in ein Bild berechnet (mit echter Tiefe und Licht)
 * und dann nur noch angezeigt.
 */
public final class Mannequin {
    /** So viele neue Karten werden höchstens pro Bild berechnet, damit nichts hängt. */
    private static final int PER_FRAME = 4;
    private static long frameStart;
    private static int made;

    private interface Projection {
        float[] apply(float x, float y, float z);
    }

    private static int guiScale() {
        return Math.max(1, Math.min(3, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()));
    }

    /** Figur mit allem, was gerade ausgewählt ist (ganzer Körper). */
    public static void draw(DrawContext ctx, int x1, int y1, int x2, int y2, float spin) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 4 || h <= 4) return;
        int s = guiScale(), tw = w * s, th = h * s;
        // höchstens 30 Mal pro Sekunde neu berechnen
        long tick = (System.currentTimeMillis() % 3_600_000L) / 33;
        long version = tick * 1_000_003L + Math.round(spin) * 31L + FreezeBeds.config.cosmetics.hashCode()
                + SkinPixels.version() * 7L + (FreezeBeds.config.petWalks ? 1 : 0);
        Tex.draw(ctx, "figure:" + tw + "x" + th, version, x1, y1, w, h, tw, th,
                () -> figure(tw, th, spin, tick * 33 / 50f).pixels);
    }

    static Raster figure(int w, int h, float spin, float age) {
        Raster r = new Raster(w, h);
        float scale = Math.min(h / 43f, w / 40f);
        Projection p = projection(w / 2f, h / 2f - 6 * scale, scale, spin, 0.14f);
        int[] skin = SkinPixels.get();
        box(r, p, skin, -4, -8, -4, 8, 8, 8, 0, 0, 0);
        box(r, p, skin, -4, -8, -4, 8, 8, 8, 32, 0, 0.5f);
        box(r, p, skin, -4, 0, -2, 8, 12, 4, 16, 16, 0);
        box(r, p, skin, -8, 0, -2, 4, 12, 4, 40, 16, 0);
        box(r, p, skin, 4, 0, -2, 4, 12, 4, 32, 48, 0);
        box(r, p, skin, -4, 12, -2, 4, 12, 4, 0, 16, 0);
        box(r, p, skin, 0, 12, -2, 4, 12, 4, 16, 48, 0);
        for (String id : FreezeBeds.config.cosmetics.values()) {
            Cosmetic c = Cosmetic.byId(id);
            if (c == null) continue;
            boolean walking = c.slot() == Cosmetic.Slot.PET && FreezeBeds.config.petWalks;
            add(r, p, sink -> {
                if (walking) CosmeticMath.walkingPet(c, new Matrix4f(), age, 0f, 0f, sink);
                else CosmeticMath.emit(c, new Matrix4f(), age, 0f, sink);
            });
        }
        r.finish();
        r.outline(1);
        float[] feet = p.apply(0, 24, 0);
        r.shadow(feet[0], feet[1], 13 * scale, 3.2f * scale);
        return r;
    }

    /** Bildkarte: nur das Teil selbst. Unter der Maus dreht es sich hin und her. */
    public static void item(DrawContext ctx, int x1, int y1, int x2, int y2, Cosmetic item, boolean hover) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 4 || h <= 4) return;
        int s = guiScale(), tw = w * s, th = h * s;
        long now = System.currentTimeMillis();
        if (hover) {
            long tick = (now % 3_600_000L) / 33;
            float t = tick * 33 / 1000f;
            Tex.draw(ctx, "hover:" + tw + "x" + th, tick * 31 + item.id().hashCode(), x1, y1, w, h, tw, th,
                    () -> card(tw, th, item, (float) Math.sin(t * 2.2f) * 38, t * 20).pixels);
            return;
        }
        String key = "item:" + item.id() + ":" + tw + "x" + th;
        if (!Tex.has(key)) {
            if (now - frameStart > 12) {
                frameStart = now;
                made = 0;
            }
            if (made >= PER_FRAME) return; // kommt im nächsten Bild
            made++;
        }
        Tex.draw(ctx, key, 0, x1, y1, w, h, tw, th, () -> card(tw, th, item, 0, 8f).pixels);
    }

    static Raster card(int w, int h, Cosmetic item, float turn, float age) {
        boolean back = item.id().equals("backpack") || item.id().equals("icesword");
        float spin = switch (item.slot()) {
            case CAPE -> 140;
            case WINGS -> 164;
            case BOOTS -> 40;
            default -> back ? 212 : 32;
        };
        float tilt = item.slot() == Cosmetic.Slot.AURA ? 0.45f : item.slot() == Cosmetic.Slot.CAPE ? 0.42f : 0.3f;
        // Mitte des Teils suchen: darum dreht es sich, sonst wandert es beim Drehen zur Seite
        float[] min = {1e9f, 1e9f, 1e9f}, max = {-1e9f, -1e9f, -1e9f};
        emitCard(item, 8f, (x, y, z, color) -> {
            float[] v = {x * 16, y * 16, z * 16};
            for (int i = 0; i < 3; i++) {
                min[i] = Math.min(min[i], v[i]);
                max[i] = Math.max(max[i], v[i]);
            }
        });
        float mx = (min[0] + max[0]) / 2, my = (min[1] + max[1]) / 2, mz = (min[2] + max[2]) / 2;
        Projection flat = projection(0, 0, 1, spin, tilt);
        // Größe in Ruhe messen, damit die Karte beim Drehen nicht wackelt
        float[] box = {1e9f, 1e9f, -1e9f, -1e9f};
        emitCard(item, 8f, (x, y, z, color) -> {
            float[] p = flat.apply(x * 16 - mx, y * 16 - my, z * 16 - mz);
            box[0] = Math.min(box[0], p[0]);
            box[1] = Math.min(box[1], p[1]);
            box[2] = Math.max(box[2], p[0]);
            box[3] = Math.max(box[3], p[1]);
        });
        // doppelt so groß zeichnen und verkleinern = glatte Kanten
        Raster r = new Raster(w * 2, h * 2);
        float scale = 0.86f * Math.min(w * 2 / Math.max(5, box[2] - box[0]), h * 2 / Math.max(5, box[3] - box[1]));
        float cx = w - (box[0] + box[2]) / 2 * scale;
        float cy = h * 0.95f - (box[1] + box[3]) / 2 * scale;
        Projection turned = projection(cx, cy, scale, spin + turn, tilt);
        add(r, (x, y, z) -> turned.apply(x - mx, y - my, z - mz), sink -> emitCard(item, age, sink));
        r.finish();
        r.outline(2);
        r.shadow(w, Math.min(h * 2 - h * 0.09f, cy + box[3] * scale + h * 0.1f), w * 0.55f, h * 0.08f);
        return r.half();
    }

    private static void emitCard(Cosmetic item, float age, CosmeticMath.Sink sink) {
        if (item.slot() == Cosmetic.Slot.BOOTS) CosmeticMath.boots(item, new Matrix4f(), 3.6f, sink);
        // Capes auf der Karte dicker, damit man die Seite sieht
        else if (item.slot() == Cosmetic.Slot.CAPE) {
            CosmeticMath.emit(item, new Matrix4f().scale(1, 1, 3.5f), age, 0f, sink);
        } else CosmeticMath.emit(item, new Matrix4f(), age, 0f, sink);
    }

    private static Projection projection(float cx, float cy, float scale, float spin, float tilt) {
        double a = Math.toRadians(spin);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        // Modell (Pixel) -> {Bild x, y, Tiefe}
        return (x, y, z) -> {
            float rx = x * cos + z * sin, rz = -x * sin + z * cos;
            return new float[]{cx + rx * scale, cy + (y - rz * tilt) * scale, (rz + y * tilt) * scale};
        };
    }

    private static void add(Raster r, Projection project, Consumer<CosmeticMath.Sink> shape) {
        List<float[]> quad = new ArrayList<>(4);
        shape.accept((x, y, z, color) -> {
            quad.add(project.apply(x * 16, y * 16, z * 16));
            if (quad.size() == 4) {
                r.quad(quad.get(0), quad.get(1), quad.get(3), color);
                quad.clear();
            }
        });
    }

    /** Ein Quader mit den passenden Ausschnitten aus dem Skin. */
    private static void box(Raster r, Projection p, int[] skin, float x, float y, float z, int w, int h, int d,
                            int u, int v, float grow) {
        float ax = x - grow, ay = y - grow, az = z - grow;
        float bx = x + w + grow, by = y + h + grow, bz = z + d + grow;
        // vorne, hinten, rechts, links, oben: jeweils links oben, links unten, rechts oben
        r.textured(p.apply(ax, ay, az), p.apply(ax, by, az), p.apply(bx, ay, az), skin, u + d, v + d, w, h);
        r.textured(p.apply(bx, ay, bz), p.apply(bx, by, bz), p.apply(ax, ay, bz), skin, u + 2 * d + w, v + d, w, h);
        r.textured(p.apply(ax, ay, bz), p.apply(ax, by, bz), p.apply(ax, ay, az), skin, u, v + d, d, h);
        r.textured(p.apply(bx, ay, az), p.apply(bx, by, az), p.apply(bx, ay, bz), skin, u + d + w, v + d, d, h);
        r.textured(p.apply(ax, ay, bz), p.apply(ax, ay, az), p.apply(bx, ay, bz), skin, u + d, v, w, d);
    }
}
