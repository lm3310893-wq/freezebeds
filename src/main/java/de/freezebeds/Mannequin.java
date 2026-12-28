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
import java.util.function.Consumer;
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
        float scale = Math.min((y2 - y1) / 44f, (x2 - x1) / 40f);
        float age = (System.currentTimeMillis() % 3_600_000L) / 50f;
        render(ctx, (x1 + x2) / 2f, (y1 + y2) / 2f - 6 * scale, scale, spin, worn, age);
    }

    /** Bildkarte: nur das Teil selbst, passend eingepasst. */
    public static void item(DrawContext ctx, int x1, int y1, int x2, int y2, Cosmetic item, float age) {
        boolean back = item.slot() == Cosmetic.Slot.CAPE || item.slot() == Cosmetic.Slot.WINGS
                || item.id().equals("backpack") || item.id().equals("icesword");
        float spin = item.slot() == Cosmetic.Slot.WINGS || item.slot() == Cosmetic.Slot.CAPE ? 180 : back ? 200 : 28;
        // Stiefel auf der Karte mit etwas Abstand, sonst sehen sie wie ein Klotz aus
        boolean shoes = item.slot() == Cosmetic.Slot.BOOTS;
        if (shoes) spin = 40;
        Projection flat = projection(0, 0, 1, spin, item.slot() == Cosmetic.Slot.AURA ? 0.3f : 0.2f);
        // Größe einmal in Ruhe messen, damit die Karte bei Bewegung nicht wackelt
        float[] box = {1e9f, 1e9f, -1e9f, -1e9f};
        emitCard(item, 8f, (x, y, z, color) -> {
            float[] p = flat.apply(x * 16, y * 16, z * 16);
            box[0] = Math.min(box[0], p[0]);
            box[1] = Math.min(box[1], p[1]);
            box[2] = Math.max(box[2], p[0]);
            box[3] = Math.max(box[3], p[1]);
        });
        float scale = Math.min((x2 - x1) / Math.max(5, box[2] - box[0]), (y2 - y1) / Math.max(5, box[3] - box[1]));
        float cx = (x1 + x2) / 2f - (box[0] + box[2]) / 2 * scale;
        float cy = (y1 + y2) / 2f - (box[1] + box[3]) / 2 * scale;
        List<Face> faces = new ArrayList<>();
        Projection project = projection(cx, cy, scale, spin, item.slot() == Cosmetic.Slot.AURA ? 0.3f : 0.2f);
        addFaces(ctx, faces, project, shoes, sink -> emitCard(item, age, sink));
        paint(faces);
    }

    private static void emitCard(Cosmetic item, float age, CosmeticMath.Sink sink) {
        if (item.slot() == Cosmetic.Slot.BOOTS) CosmeticMath.boots(item, new Matrix4f(), 3.6f, sink);
        else CosmeticMath.emit(item, new Matrix4f(), age, 0f, sink);
    }

    private static Projection projection(float cx, float cy, float scale, float spin, float tilt) {
        double a = Math.toRadians(spin);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        // Modell (Pixel) -> {Bildschirm x, y, Tiefe}
        return (x, y, z) -> {
            float rx = x * cos + z * sin, rz = -x * sin + z * cos;
            return new float[]{cx + rx * scale, cy + (y - rz * tilt) * scale, rz + y * tilt};
        };
    }

    private static void addCosmetic(DrawContext ctx, List<Face> faces, Projection project, Cosmetic c, float age,
                                    boolean walking) {
        boolean twoSides = c.slot() == Cosmetic.Slot.WINGS || c.slot() == Cosmetic.Slot.BOOTS;
        addFaces(ctx, faces, project, twoSides, sink -> {
            if (walking) CosmeticMath.walkingPet(c, new Matrix4f(), age, 0f, 0f, sink);
            else CosmeticMath.emit(c, new Matrix4f(), age, 0f, sink);
        });
    }

    private static void addFaces(DrawContext ctx, List<Face> faces, Projection project, boolean twoSides,
                                 Consumer<CosmeticMath.Sink> shape) {
        List<float[]> quads = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        CosmeticMath.Sink sink = (x, y, z, color) -> {
            quads.add(project.apply(x * 16, y * 16, z * 16));
            if (quads.size() % 4 == 0) colors.add(color);
        };
        shape.accept(sink);
        for (int i = 0; i < colors.size(); i++) {
            float[] p0 = quads.get(i * 4), p1 = quads.get(i * 4 + 1), p2 = quads.get(i * 4 + 2),
                    p3 = quads.get(i * 4 + 3);
            // Rückseiten weglassen. Die gespiegelte linke Hälfte dreht den Umlaufsinn um.
            boolean mirrored = twoSides && i >= colors.size() / 2;
            float turn = (p1[0] - p0[0]) * (p3[1] - p0[1]) - (p1[1] - p0[1]) * (p3[0] - p0[0]);
            if (mirrored ? turn <= 0 : turn >= 0) continue;
            int color = colors.get(i);
            faces.add(new Face((p0[2] + p1[2] + p2[2] + p3[2]) / 4,
                    () -> quad(ctx, p0, p1, p3, 64, 64, () -> ctx.fill(0, 0, 64, 64, color))));
        }
    }

    private static void paint(List<Face> faces) {
        faces.sort(Comparator.comparingDouble((Face f) -> f.depth()).reversed());
        faces.forEach(f -> f.paint().run());
    }

    private static void render(DrawContext ctx, float cx, float cy, float scale, float spin, List<Cosmetic> worn,
                               float age) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (skin == null) skin = mc.getSkinProvider().supplySkinTextures(mc.getGameProfile(), false);
        Identifier texture = skin.get().body().texturePath();

        List<Face> faces = new ArrayList<>();
        Projection project = projection(cx, cy, scale, spin, 0.12f);

        box(ctx, faces, project, texture, -4, -8, -4, 8, 8, 8, 0, 0, 0);
        box(ctx, faces, project, texture, -4, -8, -4, 8, 8, 8, 32, 0, 0.5f);
        box(ctx, faces, project, texture, -4, 0, -2, 8, 12, 4, 16, 16, 0);
        box(ctx, faces, project, texture, -8, 0, -2, 4, 12, 4, 40, 16, 0);
        box(ctx, faces, project, texture, 4, 0, -2, 4, 12, 4, 32, 48, 0);
        box(ctx, faces, project, texture, -4, 12, -2, 4, 12, 4, 0, 16, 0);
        box(ctx, faces, project, texture, 0, 12, -2, 4, 12, 4, 16, 48, 0);

        for (Cosmetic c : worn) {
            addCosmetic(ctx, faces, project, c, age,
                    c.slot() == Cosmetic.Slot.PET && FreezeBeds.config.petWalks);
        }
        paint(faces);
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
        float det = ax * by - ay * bx;
        if (Math.abs(det) < 1e-5f) return; // genau von der Seite gesehen
        if (det < 0) {
            // Minecraft zeichnet gespiegelte Flächen nicht: Achsen tauschen (nur bei einfarbigen Quadraten)
            float tx = ax, ty = ay;
            ax = bx;
            ay = by;
            bx = tx;
            by = ty;
        }
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().mul(new Matrix3x2f(ax, ay, bx, by, p0[0], p0[1]));
        paint.run();
        ctx.getMatrices().popMatrix();
    }
}
