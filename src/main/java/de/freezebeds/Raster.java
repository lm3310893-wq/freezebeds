package de.freezebeds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Kleiner 3D-Zeichner mit Tiefenpuffer. Jede Würfelseite ist ein Parallelogramm aus den Ecken
 * p0 (Ursprung), p1 (unten) und p3 (rechts), jeweils {x, y, Tiefe}. Kleinere Tiefe = näher.
 */
public final class Raster {
    public final int w, h;
    public final int[] pixels;
    private final float[] depth;
    private final List<Runnable> glass = new ArrayList<>();
    private final List<Float> glassDepth = new ArrayList<>();

    public Raster(int w, int h) {
        this.w = w;
        this.h = h;
        pixels = new int[w * h];
        depth = new float[w * h];
        java.util.Arrays.fill(depth, Float.MAX_VALUE);
    }

    /** Licht von oben links vorne. */
    private static float light(float[] p0, float[] p1, float[] p3) {
        float ax = p3[0] - p0[0], ay = p3[1] - p0[1], az = p3[2] - p0[2];
        float bx = p1[0] - p0[0], by = p1[1] - p0[1], bz = p1[2] - p0[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-6f) return 1;
        // Normale immer zum Betrachter drehen
        if (nz > 0) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        float dot = (-0.45f * nx - 0.6f * ny - 0.66f * nz) / len;
        return 0.72f + 0.45f * Math.max(0, dot);
    }

    private static int lit(int argb, float f) {
        int r = Math.min(255, (int) (((argb >> 16) & 255) * f));
        int g = Math.min(255, (int) (((argb >> 8) & 255) * f));
        int b = Math.min(255, (int) ((argb & 255) * f));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public void quad(float[] p0, float[] p1, float[] p3, int color) {
        int shaded = lit(color, light(p0, p1, p3));
        if ((color >>> 24) == 255) {
            fill(p0, p1, p3, null, 0, 0, 0, 0, shaded);
        } else {
            glass.add(() -> fill(p0, p1, p3, null, 0, 0, 0, 0, shaded));
            glassDepth.add((p1[2] + p3[2]) / 2);
        }
    }

    /** Fläche mit dem Skin-Ausschnitt (u, v, tw, th) aus einem 64x64-Bild. */
    public void textured(float[] p0, float[] p1, float[] p3, int[] skin, int u, int v, int tw, int th) {
        fill(p0, p1, p3, skin, u, v, tw, th, 0);
    }

    private void fill(float[] p0, float[] p1, float[] p3, int[] skin, int u, int v, int tw, int th, int color) {
        float ax = p3[0] - p0[0], ay = p3[1] - p0[1];
        float bx = p1[0] - p0[0], by = p1[1] - p0[1];
        float det = ax * by - ay * bx;
        if (Math.abs(det) < 1e-4f) return;
        float light = skin == null ? 1 : light(p0, p1, p3);
        float p2x = p3[0] + bx, p2y = p3[1] + by;
        int x1 = Math.max(0, (int) Math.floor(Math.min(Math.min(p0[0], p1[0]), Math.min(p3[0], p2x))));
        int x2 = Math.min(w - 1, (int) Math.ceil(Math.max(Math.max(p0[0], p1[0]), Math.max(p3[0], p2x))));
        int y1 = Math.max(0, (int) Math.floor(Math.min(Math.min(p0[1], p1[1]), Math.min(p3[1], p2y))));
        int y2 = Math.min(h - 1, (int) Math.ceil(Math.max(Math.max(p0[1], p1[1]), Math.max(p3[1], p2y))));
        for (int y = y1; y <= y2; y++) {
            float dy = y + 0.5f - p0[1];
            for (int x = x1; x <= x2; x++) {
                float dx = x + 0.5f - p0[0];
                float s = (dx * by - dy * bx) / det, t = (ax * dy - ay * dx) / det;
                if (s < -0.002f || s > 1.002f || t < -0.002f || t > 1.002f) continue;
                float z = p0[2] + s * (p3[2] - p0[2]) + t * (p1[2] - p0[2]);
                int i = y * w + x;
                if (z >= depth[i]) continue;
                int c = color;
                if (skin != null) {
                    int tx = u + Math.max(0, Math.min(tw - 1, (int) (s * tw)));
                    int ty = v + Math.max(0, Math.min(th - 1, (int) (t * th)));
                    c = skin[ty * 64 + tx];
                    if ((c >>> 24) < 128) continue;
                    c = lit(c | 0xFF000000, light);
                }
                if ((c >>> 24) == 255) {
                    pixels[i] = c;
                    depth[i] = z;
                } else {
                    pixels[i] = over(c, pixels[i]);
                }
            }
        }
    }

    private static int over(int top, int bottom) {
        int a = top >>> 24, ba = bottom >>> 24;
        int out = a + ba * (255 - a) / 255;
        if (out == 0) return 0;
        int result = out << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            int c = (((top >> shift) & 255) * a + ((bottom >> shift) & 255) * ba * (255 - a) / 255) / out;
            result |= Math.min(255, c) << shift;
        }
        return result;
    }

    /** Durchsichtige Flächen von hinten nach vorne dazumischen. */
    public void finish() {
        Integer[] order = new Integer[glass.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, Comparator.comparing((Integer i) -> glassDepth.get(i)).reversed());
        for (int i : order) glass.get(i).run();
        glass.clear();
        glassDepth.clear();
    }

    /** Weicher Schatten auf dem Boden, hinter allem, was schon gezeichnet ist. */
    public void shadow(float cx, float cy, float rx, float ry) {
        for (int y = Math.max(0, (int) (cy - ry)); y < Math.min(h, cy + ry + 1); y++) {
            for (int x = Math.max(0, (int) (cx - rx)); x < Math.min(w, cx + rx + 1); x++) {
                float d = (x - cx) * (x - cx) / (rx * rx) + (y - cy) * (y - cy) / (ry * ry);
                if (d < 1) pixels[y * w + x] = over(pixels[y * w + x], ((int) (130 * (1 - d))) << 24);
            }
        }
    }

    /** Dunkler Umriss, damit sich das Teil vom Hintergrund abhebt. */
    public void outline(int thickness) {
        for (int n = 0; n < thickness; n++) {
            int[] src = pixels.clone();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    if ((src[i] >>> 24) > 40) continue;
                    if (x > 0 && (src[i - 1] >>> 24) > 180 || x < w - 1 && (src[i + 1] >>> 24) > 180
                            || y > 0 && (src[i - w] >>> 24) > 180 || y < h - 1 && (src[i + w] >>> 24) > 180) {
                        pixels[i] = 0xB0000000;
                    }
                }
            }
        }
    }

    /** Halbe Größe mit geglätteten Kanten. */
    public Raster half() {
        Raster out = new Raster(w / 2, h / 2);
        for (int y = 0; y < out.h; y++) {
            for (int x = 0; x < out.w; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int k = 0; k < 4; k++) {
                    int c = pixels[(y * 2 + k / 2) * w + x * 2 + k % 2];
                    int ca = c >>> 24;
                    a += ca;
                    r += ((c >> 16) & 255) * ca;
                    g += ((c >> 8) & 255) * ca;
                    b += (c & 255) * ca;
                }
                if (a > 0) out.pixels[y * out.w + x] = ((a / 4) << 24) | (r / a << 16) | (g / a << 8) | (b / a);
            }
        }
        return out;
    }
}
