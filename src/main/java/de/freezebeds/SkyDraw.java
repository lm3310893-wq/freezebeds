package de.freezebeds;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;

import java.util.List;

/** Zeichnet den gewählten Himmel als große Kuppel um die Kamera. */
public final class SkyDraw {
    private static final int COLS = 144, ROWS = 56;
    private static final float LOW = -20, HIGH = 90;
    private static SkyStyle cached;
    private static float[][] dir;
    private static int[] colors;
    private static List<float[]> dots;

    private static void prepare(SkyStyle style) {
        dir = new float[(COLS + 1) * (ROWS + 1)][];
        colors = new int[dir.length];
        for (int row = 0; row <= ROWS; row++) {
            double e = Math.toRadians(LOW + (HIGH - LOW) * row / ROWS);
            for (int col = 0; col <= COLS; col++) {
                double a = Math.PI * 2 * col / COLS;
                float x = (float) (Math.sin(a) * Math.cos(e)), y = (float) Math.sin(e), z = (float) (Math.cos(a) * Math.cos(e));
                int i = row * (COLS + 1) + col;
                dir[i] = new float[]{x, y, z};
                colors[i] = 0xFF000000 | style.color(x, y, z);
            }
        }
        dots = style.dots();
        cached = style;
    }

    public static void render() {
        SkyStyle style = SkyStyle.byId(FreezeBeds.config.sky);
        if (style == null) return;
        if (style != cached) prepare(style);
        // Weiter weg als jeder Block, aber noch vor der hinteren Sichtgrenze
        float r = Math.max(4, MinecraftClient.getInstance().options.getViewDistance().getValue()) * 16 * 2.5f;

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int i = row * (COLS + 1) + col;
                for (int k : new int[]{i, i + 1, i + COLS + 2, i + COLS + 1}) {
                    float[] d = dir[k];
                    buffer.vertex(d[0] * r, d[1] * r, d[2] * r).color(colors[k]);
                }
            }
        }
        float near = r * 0.98f;
        for (float[] s : dots) square(buffer, s[0], s[1], s[2], s[3], near, 0xFFFFFFFF);
        if (style.hasDisc()) disc(buffer, style, r * 0.97f);
        RenderLayers.debugQuads().draw(buffer.end());
    }

    /** Zwei Achsen quer zur Blickrichtung. */
    private static float[] axes(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + z * z);
        float ux = len < 1e-4f ? 1 : z / len, uz = len < 1e-4f ? 0 : -x / len;
        return new float[]{ux, 0, uz, y * uz, z * ux - x * uz, -y * ux};
    }

    private static void point(BufferBuilder b, float x, float y, float z, float[] a, float u, float v, float r, int color) {
        b.vertex((x + a[0] * u + a[3] * v) * r, (y + a[1] * u + a[4] * v) * r, (z + a[2] * u + a[5] * v) * r).color(color);
    }

    private static void square(BufferBuilder b, float x, float y, float z, float degrees, float r, int color) {
        float[] a = axes(x, y, z);
        float h = (float) Math.toRadians(degrees) / 2;
        point(b, x, y, z, a, -h, -h, r, color);
        point(b, x, y, z, a, h, -h, r, color);
        point(b, x, y, z, a, h, h, r, color);
        point(b, x, y, z, a, -h, h, r, color);
    }

    private static void disc(BufferBuilder b, SkyStyle style, float r) {
        float[] c = style.discDirection();
        float[] a = axes(c[0], c[1], c[2]);
        float radius = (float) Math.toRadians(style.discSize());
        int color = 0xFF000000 | style.discColor();
        int strips = 24;
        for (int i = 0; i < strips; i++) {
            if (style.discStriped() && i < strips / 2 && i % 3 == 0) continue;
            float v1 = -radius + 2 * radius * i / strips, v2 = -radius + 2 * radius * (i + 1) / strips;
            float w1 = (float) Math.sqrt(Math.max(0, radius * radius - v1 * v1));
            float w2 = (float) Math.sqrt(Math.max(0, radius * radius - v2 * v2));
            // Achse 2 zeigt je nach Richtung nach oben oder unten
            float s = a[4] >= 0 ? 1 : -1;
            point(b, c[0], c[1], c[2], a, -w1, v1 * s, r, color);
            point(b, c[0], c[1], c[2], a, w1, v1 * s, r, color);
            point(b, c[0], c[1], c[2], a, w2, v2 * s, r, color);
            point(b, c[0], c[1], c[2], a, -w2, v2 * s, r, color);
        }
    }
}
