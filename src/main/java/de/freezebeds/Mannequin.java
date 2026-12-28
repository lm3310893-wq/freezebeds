package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Zeichnet Spieler und Cosmetics ohne Welt, direkt in die Oberfläche.
 * Jede Würfelseite ist in dieser Ansicht ein Parallelogramm.
 */
public final class Mannequin {
    private static Supplier<SkinTextures> skin;

    private record Face(float depth, Runnable paint) {}

    /** Figur mit allem, was gerade ausgewählt ist (ganzer Körper). */
    public static void draw(DrawContext ctx, int x1, int y1, int x2, int y2, float spin) {
        List<Cosmetic> worn = new ArrayList<>();
        for (String id : FreezeBeds.config.cosmetics.values()) {
            Cosmetic c = Cosmetic.byId(id);
            if (c != null) worn.add(c);
        }
        float scale = Math.min((y2 - y1) / 44f, (x2 - x1) / 34f);
        float age = (System.currentTimeMillis() % 3_600_000L) / 50f;
        render(ctx, (x1 + x2) / 2f, (y1 + y2) / 2f - 6 * scale, scale, spin, worn, age);
    }

    /** Bildkarte: Ausschnitt passend zur Kategorie, mit genau einem Teil (oder keinem). */
    public static void card(DrawContext ctx, int x1, int y1, int x2, int y2, Cosmetic.Slot slot, Cosmetic item,
                            float age) {
        // {Breite, Höhe, Mitte x, Mitte y} des Ausschnitts in Modellpixeln
        float[] view = switch (slot) {
            case HAT -> new float[]{20, 22, 0, -6};
            case FACE -> new float[]{15, 17, 0, -2};
            case NECK -> new float[]{22, 24, 0, 4};
            case CAPE -> new float[]{22, 28, 0, 6};
            case WINGS -> new float[]{40, 34, 0, 2};
            case AURA -> new float[]{32, 36, 0, 8};
            case PET -> new float[]{19, 19, -3, -3};
        };
        boolean back = slot == Cosmetic.Slot.CAPE || slot == Cosmetic.Slot.WINGS
                || (item != null && (item.id().equals("backpack") || item.id().equals("icesword")));
        // Flügel genau von hinten: dann sind beide Seiten gleich gut zu sehen
        float spin = slot == Cosmetic.Slot.WINGS ? 180 : back ? 200 : 25;
        float scale = Math.min((x2 - x1) / view[0], (y2 - y1) / view[1]);
        float shift = back ? -view[2] : view[2];
        ctx.enableScissor(x1, y1, x2, y2);
        render(ctx, (x1 + x2) / 2f - shift * scale, (y1 + y2) / 2f - view[3] * scale, scale, spin,
                item == null ? List.of() : List.of(item), age);
        ctx.disableScissor();
    }

    private static void render(DrawContext ctx, float cx, float cy, float scale, float spin, List<Cosmetic> worn,
                               float age) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (skin == null) skin = mc.getSkinProvider().supplySkinTextures(mc.getGameProfile(), false);
        Identifier texture = skin.get().body().texturePath();

        double a = Math.toRadians(spin);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        List<Face> faces = new ArrayList<>();
        // Modell (Pixel) -> {Bildschirm x, y, Tiefe}
        Projection project = (x, y, z) -> {
            float rx = x * cos + z * sin, rz = -x * sin + z * cos;
            return new float[]{cx + rx * scale, cy + (y - rz * 0.12f) * scale, rz + y * 0.12f};
        };

        box(ctx, faces, project, texture, -4, -8, -4, 8, 8, 8, 0, 0, 0);
        box(ctx, faces, project, texture, -4, -8, -4, 8, 8, 8, 32, 0, 0.5f);
        box(ctx, faces, project, texture, -4, 0, -2, 8, 12, 4, 16, 16, 0);
        box(ctx, faces, project, texture, -8, 0, -2, 4, 12, 4, 40, 16, 0);
        box(ctx, faces, project, texture, 4, 0, -2, 4, 12, 4, 32, 48, 0);
        box(ctx, faces, project, texture, -4, 12, -2, 4, 12, 4, 0, 16, 0);
        box(ctx, faces, project, texture, 0, 12, -2, 4, 12, 4, 16, 48, 0);

        for (Cosmetic c : worn) {
            List<float[]> quads = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            CosmeticMath.emit(c, new Matrix4f(), age, 0f, (x, y, z, color) -> {
                quads.add(project.apply(x * 16, y * 16, z * 16));
                if (quads.size() % 4 == 0) colors.add(color);
            });
            for (int i = 0; i < colors.size(); i++) {
                float[] p0 = quads.get(i * 4), p1 = quads.get(i * 4 + 1), p2 = quads.get(i * 4 + 2),
                        p3 = quads.get(i * 4 + 3);
                // Rückseiten weglassen. Der gespiegelte linke Flügel dreht den Umlaufsinn um.
                boolean mirrored = c.slot() == Cosmetic.Slot.WINGS && i >= colors.size() / 2;
                float turn = (p1[0] - p0[0]) * (p3[1] - p0[1]) - (p1[1] - p0[1]) * (p3[0] - p0[0]);
                if (mirrored ? turn <= 0 : turn >= 0) continue;
                int color = colors.get(i);
                faces.add(new Face((p0[2] + p1[2] + p2[2] + p3[2]) / 4,
                        () -> quad(ctx, p0, p1, p3, 64, 64, () -> ctx.fill(0, 0, 64, 64, color))));
            }
        }

        faces.sort(Comparator.comparingDouble((Face f) -> f.depth()).reversed());
        faces.forEach(f -> f.paint().run());
    }

    private interface Projection {
        float[] apply(float x, float y, float z);
    }

    /** Eine Quaderfläche mit dem passenden Ausschnitt aus dem Skin. */
    private static void box(DrawContext ctx, List<Face> faces, Projection p, Identifier texture,
                            float x, float y, float z, int w, int h, int d, int u, int v, float grow) {
        float ax = x - grow, ay = y - grow, az = z - grow;
        float bx = x + w + grow, by = y + h + grow, bz = z + d + grow;
        // vorne, hinten, rechts, links, oben: jeweils links oben, rechts oben, links unten
        face(ctx, faces, texture, p.apply(ax, ay, az), p.apply(bx, ay, az), p.apply(ax, by, az), u + d, v + d, w, h);
        face(ctx, faces, texture, p.apply(bx, ay, bz), p.apply(ax, ay, bz), p.apply(bx, by, bz), u + 2 * d + w, v + d, w, h);
        face(ctx, faces, texture, p.apply(ax, ay, bz), p.apply(ax, ay, az), p.apply(ax, by, bz), u, v + d, d, h);
        face(ctx, faces, texture, p.apply(bx, ay, az), p.apply(bx, ay, bz), p.apply(bx, by, az), u + d + w, v + d, d, h);
        face(ctx, faces, texture, p.apply(ax, ay, bz), p.apply(bx, ay, bz), p.apply(ax, ay, az), u + d, v, w, d);
    }

    private static void face(DrawContext ctx, List<Face> faces, Identifier texture,
                             float[] p0, float[] p1, float[] p3, int u, int v, int w, int h) {
        // Nur Seiten zeichnen, die zum Betrachter zeigen
        if ((p1[0] - p0[0]) * (p3[1] - p0[1]) - (p1[1] - p0[1]) * (p3[0] - p0[0]) <= 0) return;
        float depth = (p1[2] + p3[2]) / 2;
        faces.add(new Face(depth, () -> quad(ctx, p0, p1, p3, w, h, () ->
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, texture, 0, 0, u, v, w, h, 64, 64))));
    }

    private static void quad(DrawContext ctx, float[] p0, float[] p1, float[] p3, int w, int h, Runnable paint) {
        float ax = (p1[0] - p0[0]) / w, ay = (p1[1] - p0[1]) / w;
        float bx = (p3[0] - p0[0]) / h, by = (p3[1] - p0[1]) / h;
        if (Math.abs(ax * by - ay * bx) < 1e-5f) return; // genau von der Seite gesehen
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().mul(new Matrix3x2f(ax, ay, bx, by, p0[0], p0[1]));
        paint.run();
        ctx.getMatrices().popMatrix();
    }
}
