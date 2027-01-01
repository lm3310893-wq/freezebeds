package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** Vorschaubilder für die Kristall- und Himmel-Karten. */
public final class Cards {
    private static final int TW = 96, TH = 72;
    private static final Map<String, Identifier> SKIES = new HashMap<>();

    /** Kristall-Vorschau als fertiges Bild; unter der Maus dreht sie sich. */
    public static void crystal(DrawContext ctx, int x1, int y1, int x2, int y2, CrystalStyle style, float age,
                               boolean hover) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 4 || h <= 4) return;
        ctx.fillGradient(x1, y1, x2, y2, 0xFF2A1A45, 0xFF0C0818);
        int s = Math.max(1, Math.min(3, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()));
        String name = style == null ? "vanilla" : style.id();
        String key = (hover ? "crystal-hover:" : "crystal:" + name + ":") + w * s + "x" + h * s;
        long version = hover ? (System.currentTimeMillis() % 3_600_000L) / 33 * 31 + name.hashCode() : 0;
        float time = hover ? age : 25f;
        Tex.draw(ctx, key, version, x1, y1, w, h, w * s, h * s, () -> picture(w * s, h * s, style, time).pixels);
    }

    static Raster picture(int w, int h, CrystalStyle style, float age) {
        Raster r = new Raster(w * 2, h * 2);
        float scale = Math.min(w * 2 / 34f, h * 2 / 40f);
        float cx = w, cy = h - 3 * scale;
        // Obsidian-Sockel
        CosmeticMath.part(new Matrix4f().translate(0, 14 / 16f, 0).rotateY(0.78f),
                new Cosmetic.Part(-6, -4, -6, 6, 5, 6, 0xFF2E2048, 0, 0, 0, 0, 0, 0), collect(r, cx, cy, scale));
        CrystalStyle shown = style != null ? style
                // Vanilla: angedeuteter Original-Kristall
                : new CrystalStyle("", "", CrystalStyle.Frame.THICK, 0xFFD8D8E8, 0xFFE860D0, 0xFFFFD0F0, 0x20FFFFFF);
        shown.emit(new Matrix4f().translate(0, -1 / 16f, 0), age, collect(r, cx, cy, scale));
        r.finish();
        r.outline(2);
        return r.half();
    }

    private static CosmeticMath.Sink collect(Raster r, float cx, float cy, float scale) {
        float[][] p = new float[4][];
        int[] n = {0};
        return (x, y, z, color) -> {
            int i = n[0]++ % 4;
            float px = x * 16, py = y * 16, pz = z * 16;
            // leicht von oben gesehen
            p[i] = new float[]{cx + px * scale, cy + (py - pz * 0.3f) * scale, (pz + py * 0.3f) * scale};
            if (i == 3) r.quad(p[0], p[1], p[3], color);
        };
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
