package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Vorschaubilder für die Kristall- und Himmel-Karten. */
public final class Cards {
    private static final int TW = 96, TH = 72;
    private static final Map<String, Identifier> SKIES = new HashMap<>();

    private record Face(float depth, float[] p, int color) {}

    public static void crystal(DrawContext ctx, int x1, int y1, int x2, int y2, CrystalStyle style, float age) {
        ctx.fillGradient(x1, y1, x2, y2, 0xFF2A1A45, 0xFF0C0818);
        float scale = Math.min((x2 - x1) / 30f, (y2 - y1) / 34f);
        float cx = (x1 + x2) / 2f, cy = (y1 + y2) / 2f - 4 * scale;
        List<Face> faces = new ArrayList<>();
        // Obsidian-Sockel
        CosmeticMath.part(new Matrix4f().translate(0, 14 / 16f, 0).rotateY(0.78f),
                new Cosmetic.Part(-6, -4, -6, 6, 5, 6, 0xFF24163A, 0, 0, 0, 0, 0, 0), collect(faces, cx, cy, scale));
        if (style == null) {
            // Vanilla: angedeuteter Original-Kristall
            CrystalStyle plain = new CrystalStyle("", "", CrystalStyle.Frame.THICK, 0xFFD8D8E8, 0xFFE860D0, 0xFFFFD0F0,
                    0x20FFFFFF);
            plain.emit(new Matrix4f().translate(0, -1 / 16f, 0), age, collect(faces, cx, cy, scale));
        } else {
            style.emit(new Matrix4f().translate(0, -1 / 16f, 0), age, collect(faces, cx, cy, scale));
        }
        faces.sort(Comparator.comparingDouble((Face f) -> f.depth()).reversed());
        for (Face f : faces) quad(ctx, f);
    }

    private static CosmeticMath.Sink collect(List<Face> faces, float cx, float cy, float scale) {
        float[] p = new float[12];
        int[] n = {0};
        return (x, y, z, color) -> {
            int i = n[0]++ % 4;
            float px = x * 16, py = y * 16, pz = z * 16;
            // leicht von oben gesehen
            p[i * 3] = cx + px * scale;
            p[i * 3 + 1] = cy + (py - pz * 0.3f) * scale;
            p[i * 3 + 2] = pz + py * 0.3f;
            if (i == 3) {
                faces.add(new Face((p[2] + p[5] + p[8] + p[11]) / 4, p.clone(), color));
            }
        };
    }

    private static void quad(DrawContext ctx, Face f) {
        float[] p = f.p();
        float ax = (p[3] - p[0]) / 64, ay = (p[4] - p[1]) / 64;
        float bx = (p[9] - p[0]) / 64, by = (p[10] - p[1]) / 64;
        float det = ax * by - ay * bx;
        if (Math.abs(det) < 1e-5f) return;
        if (det < 0) {
            // Minecraft zeichnet gespiegelte Flächen nicht: Achsen tauschen
            float tx = ax, ty = ay;
            ax = bx;
            ay = by;
            bx = tx;
            by = ty;
        }
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().mul(new Matrix3x2f(ax, ay, bx, by, p[0], p[1]));
        ctx.fill(0, 0, 64, 64, f.color());
        ctx.getMatrices().popMatrix();
    }

    public static void sky(DrawContext ctx, int x1, int y1, int x2, int y2, SkyStyle style) {
        if (style == null) {
            ctx.fillGradient(x1, y1, x2, y2, 0xFF78A7FF, 0xFFC0D8FF);
            return;
        }
        Identifier id = SKIES.computeIfAbsent(style.id, k -> createTexture(style));
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x1, y1, 0, 0, x2 - x1, y2 - y1, x2 - x1, y2 - y1);
    }

    private static Identifier createTexture(SkyStyle style) {
        NativeImage image = new NativeImage(TW, TH, false);
        for (int py = 0; py < TH; py++) {
            double e = Math.toRadians(52 - 54.0 * py / TH);
            for (int px = 0; px < TW; px++) {
                double a = Math.toRadians(-38 + 76.0 * px / TW);
                float x = (float) (Math.sin(a) * Math.cos(e)), y = (float) Math.sin(e), z = (float) (Math.cos(a) * Math.cos(e));
                int color = style.color(x, y, z);
                if (style.hasDisc()) {
                    float[] d = style.discDirection();
                    double angle = Math.toDegrees(Math.acos(Math.min(1, x * d[0] + y * d[1] + z * d[2])));
                    boolean gap = style.discStriped() && y < d[1] && ((int) (y * 80)) % 3 == 0;
                    if (angle < style.discSize() && !gap) color = style.discColor();
                }
                image.setColorArgb(px, py, 0xFF000000 | color);
            }
        }
        // Sterne
        int shown = 0;
        for (float[] s : style.dots()) {
            double a = Math.toDegrees(Math.atan2(s[0], s[2])), e = Math.toDegrees(Math.asin(s[1]));
            if (Math.abs(a) >= 37 || e >= 51 || s[2] <= 0 || shown++ > 90) continue;
            image.setColorArgb((int) ((a + 38) / 76 * TW), (int) ((52 - e) / 54 * TH), 0xFFFFFFFF);
        }
        Identifier id = Identifier.of("freezebeds", "sky_" + style.id);
        MinecraftClient.getInstance().getTextureManager()
                .registerTexture(id, new NativeImageBackedTexture(() -> "freezetweaks sky " + style.id, image));
        return id;
    }
}
